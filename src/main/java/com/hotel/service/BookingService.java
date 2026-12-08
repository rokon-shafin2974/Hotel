package com.hotel.service;

import com.hotel.dto.Dtos.*;
import com.hotel.entity.*;
import com.hotel.exception.ApiException;
import com.hotel.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class BookingService {
    private final BookingRepository bookings;
    private final GuestRepository guests;
    private final RoomRepository rooms;
    private final GuestService guestService;

    public Booking create(BookingRequest r) {
        return create(r.guestId(), r.roomId(), r.checkIn(), r.checkOut(), r.guests());
    }

    public Booking create(Long guestId, Long roomId, LocalDate checkIn, LocalDate checkOut, int numGuests) {
        return create(guestId, roomId, checkIn, checkOut, numGuests, null);
    }

    public Booking createForCustomer(User customer, CustomerBookingRequest request) {
        if (customer.getFullName() == null || customer.getPhone() == null || customer.getIdNumber() == null)
            throw ApiException.badRequest("PROFILE_INCOMPLETE", "Complete your name, phone, and identification number before booking");
        Guest guest = guestService.findOrCreate(new GuestRequest(customer.getFullName(), customer.getEmail(),
                customer.getPhone(), customer.getAddress(), customer.getIdNumber()));
        return create(guest.getId(), request.roomId(), request.checkIn(), request.checkOut(), request.guests(), customer);
    }

    private Booking create(Long guestId, Long roomId, LocalDate checkIn, LocalDate checkOut, int numGuests, User customer) {
        BookingRules.validateStay(checkIn, checkOut);
        Guest guest = guests.findById(guestId).orElseThrow(() -> ApiException.notFound("Guest", guestId));
        // pessimistic lock on the room row -> two simultaneous requests cannot both pass the overlap check
        Room room = rooms.findByIdForUpdate(roomId).orElseThrow(() -> ApiException.notFound("Room", roomId));

        if (room.getStatus() != RoomStatus.ACTIVE)
            throw ApiException.conflict("ROOM_UNAVAILABLE", "Room " + room.getRoomNumber() + " is under maintenance and cannot be booked");
        if (numGuests > room.getCapacity())
            throw ApiException.badRequest("CAPACITY_EXCEEDED",
                    "Room " + room.getRoomNumber() + " holds at most " + room.getCapacity() + " guest(s)");
        if (bookings.countOverlap(roomId, BookingRules.ACTIVE, checkIn, checkOut) > 0)
            throw ApiException.conflict("DOUBLE_BOOKING", "Room " + room.getRoomNumber() + " is already booked for the selected dates");

        long nights = ChronoUnit.DAYS.between(checkIn, checkOut);
        Booking b = new Booking();
        b.setGuest(guest);
        b.setRoom(room);
        b.setCustomer(customer);
        b.setCheckIn(checkIn);
        b.setCheckOut(checkOut);
        b.setNumberOfGuests(numGuests);
        b.setTotalPrice(room.getPricePerNight().multiply(BigDecimal.valueOf(nights)));
        b.setStatus(BookingStatus.CONFIRMED);
        b.setCreatedAt(LocalDateTime.now());
        b = bookings.save(b);
        return b;
    }

    public Booking checkIn(Long id) {
        Booking b = bookings.findByIdForUpdate(id).orElseThrow(() -> ApiException.notFound("Booking", id));
        if (b.getStatus() != BookingStatus.CONFIRMED)
            throw ApiException.conflict("INVALID_STATUS_TRANSITION", "Only confirmed bookings can be checked in");
        if (!"READY".equalsIgnoreCase(b.getRoom().getCleaningStatus()))
            throw ApiException.conflict("ROOM_NOT_READY", "The room must be marked ready before check-in");
        b.setStatus(BookingStatus.CHECKED_IN);
        return b;
    }

    public Booking checkOut(Long id, String paymentMethod) {
        String method = paymentMethod == null ? "" : paymentMethod.trim().toUpperCase();
        if (!List.of("CASH", "CARD", "MOBILE_BANKING").contains(method))
            throw ApiException.badRequest("INVALID_PAYMENT_METHOD", "Choose cash, card, or mobile banking");
        Booking b = transition(id, BookingStatus.CHECKED_IN, BookingStatus.CHECKED_OUT, "check out");
        b.setPaymentMethod(method);
        b.setPaymentStatus("PAID");
        b.getRoom().setCleaningStatus("NEEDS_CLEANING");
        return b;
    }

    public Booking noShow(Long id) {
        Booking b = bookings.findByIdForUpdate(id).orElseThrow(() -> ApiException.notFound("Booking", id));
        if (b.getStatus() != BookingStatus.CONFIRMED)
            throw ApiException.conflict("INVALID_STATUS_TRANSITION", "Only confirmed bookings can be marked as no-show");
        if (!b.getCheckIn().isBefore(LocalDate.now()))
            throw ApiException.conflict("NO_SHOW_TOO_EARLY", "A booking can be marked as no-show after its check-in date has passed");
        b.setStatus(BookingStatus.NO_SHOW);
        return b;
    }

    public Booking cancel(Long id) {
        Booking b = transition(id, BookingStatus.CONFIRMED, BookingStatus.CANCELLED, "cancel");
        return b;
    }

    public Booking cancelForCustomer(Long id, Long customerId) {
        Booking b = bookings.findByIdForUpdate(id).orElseThrow(() -> ApiException.notFound("Booking", id));
        if (b.getCustomer() == null || !b.getCustomer().getId().equals(customerId))
            throw ApiException.notFound("Booking", id);
        if (b.getStatus() != BookingStatus.CONFIRMED || !b.getCheckIn().isAfter(LocalDate.now()))
            throw ApiException.conflict("CANCELLATION_NOT_ALLOWED", "Only confirmed future reservations can be cancelled online");
        b.setStatus(BookingStatus.CANCELLED);
        return b;
    }

    public Booking changeDatesForRequest(Long id, LocalDate checkIn, LocalDate checkOut) {
        Booking b = bookings.findByIdForUpdate(id).orElseThrow(() -> ApiException.notFound("Booking", id));
        if (b.getStatus() != BookingStatus.CONFIRMED || !b.getCheckIn().isAfter(LocalDate.now()))
            throw ApiException.conflict("BOOKING_CHANGE_NOT_ALLOWED", "Only future confirmed bookings can have dates changed");
        BookingRules.validateStay(checkIn, checkOut);
        Room room = rooms.findByIdForUpdate(b.getRoom().getId()).orElseThrow(() -> ApiException.notFound("Room", b.getRoom().getId()));
        if (room.getStatus() != RoomStatus.ACTIVE)
            throw ApiException.conflict("ROOM_UNAVAILABLE", "The reserved room is not active");
        if (bookings.countOverlapExcludingBooking(room.getId(), b.getId(), BookingRules.ACTIVE, checkIn, checkOut) > 0)
            throw ApiException.conflict("DOUBLE_BOOKING", "The room is already booked for the requested dates");
        long nights = ChronoUnit.DAYS.between(checkIn, checkOut);
        b.setCheckIn(checkIn);
        b.setCheckOut(checkOut);
        b.setTotalPrice(room.getPricePerNight().multiply(BigDecimal.valueOf(nights)));
        return b;
    }

    @Transactional(readOnly = true)
    public List<Booking> historyForCustomer(Long customerId) {
        return bookings.findByCustomerIdOrderByCreatedAtDesc(customerId);
    }

    @Transactional(readOnly = true)
    public Booking get(Long id) {
        return bookings.findById(id).orElseThrow(() -> ApiException.notFound("Booking", id));
    }

    @Transactional(readOnly = true)
    public List<Booking> list(BookingStatus status) {
        return status == null ? bookings.findAll() : bookings.findByStatus(status);
    }

    @Transactional(readOnly = true)
    public List<Booking> historyForGuest(Long guestId) {
        guests.findById(guestId).orElseThrow(() -> ApiException.notFound("Guest", guestId));
        return bookings.findByGuestIdOrderByCheckInDesc(guestId);
    }

    public void delete(Long id) {
        Booking b = get(id);
        if (b.getStatus() == BookingStatus.CHECKED_IN)
            throw ApiException.conflict("BOOKING_ACTIVE", "A checked-in booking cannot be deleted");
        bookings.delete(b);
    }

    private Booking transition(Long id, BookingStatus required, BookingStatus next, String action) {
        Booking b = bookings.findByIdForUpdate(id).orElseThrow(() -> ApiException.notFound("Booking", id));
        if (b.getStatus() != required)
            throw ApiException.conflict("INVALID_STATUS_TRANSITION",
                    "Cannot " + action + " a booking that is " + b.getStatus() + " (only " + required + " bookings can be)");
        b.setStatus(next);
        return b;
    }
}
