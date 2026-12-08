package com.hotel.service;

import com.hotel.dto.Dtos.GuestActionRequest;
import com.hotel.dto.Dtos.GuestActionResponse;
import com.hotel.entity.*;
import com.hotel.exception.ApiException;
import com.hotel.repository.BookingRepository;
import com.hotel.repository.GuestServiceRequestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class GuestActionService {
    private static final List<String> BOOKING_ACTIONS = List.of("CANCEL_BOOKING", "CHANGE_DATES");
    private static final List<String> SERVICE_ACTIONS = List.of("ROOM_CLEANING", "EXTRA_TOWELS", "MAINTENANCE", "OTHER");
    private static final List<String> OPEN = List.of("NEW", "IN_PROGRESS");

    private final GuestServiceRequestRepository requests;
    private final BookingRepository bookings;
    private final BookingService bookingService;
    private final AuthService auth;

    public GuestActionResponse create(GuestActionRequest input) {
        User customer = auth.currentCustomer();
        String type = input.type().trim().toUpperCase();
        if (!BOOKING_ACTIONS.contains(type) && !SERVICE_ACTIONS.contains(type))
            throw ApiException.badRequest("INVALID_REQUEST_TYPE", "Choose a supported booking or stay service request");
        Booking booking = bookings.findByIdForUpdate(input.bookingId())
                .orElseThrow(() -> ApiException.notFound("Booking", input.bookingId()));
        if (booking.getCustomer() == null || !booking.getCustomer().getId().equals(customer.getId()))
            throw ApiException.notFound("Booking", input.bookingId());
        boolean bookingAction = BOOKING_ACTIONS.contains(type);
        if (bookingAction) {
            if (booking.getStatus() != BookingStatus.CONFIRMED || !booking.getCheckIn().isAfter(LocalDate.now()))
                throw ApiException.conflict("REQUEST_NOT_ALLOWED", "Booking changes can only be requested for future confirmed reservations");
            if (requests.existsByBookingIdAndTypeInAndStatusIn(booking.getId(), BOOKING_ACTIONS, OPEN))
                throw ApiException.conflict("REQUEST_ALREADY_OPEN", "This reservation already has a booking request awaiting review");
            if ("CHANGE_DATES".equals(type)) {
                BookingRules.validateStay(input.requestedCheckIn(), input.requestedCheckOut());
            }
        } else if (booking.getStatus() != BookingStatus.CHECKED_IN) {
            throw ApiException.conflict("SERVICE_REQUEST_REQUIRES_CHECKIN", "Stay service requests are only available while checked in");
        }

        GuestServiceRequest request = new GuestServiceRequest();
        request.setBooking(booking);
        request.setCustomer(customer);
        request.setType(type);
        request.setDetails(input.details() == null ? null : input.details().trim());
        request.setRequestedCheckIn(input.requestedCheckIn());
        request.setRequestedCheckOut(input.requestedCheckOut());
        request.setStatus("NEW");
        request.setCreatedAt(LocalDateTime.now());
        return response(requests.save(request));
    }

    @Transactional(readOnly = true)
    public List<GuestActionResponse> mine() {
        return requests.findByCustomerIdOrderByCreatedAtDesc(auth.currentCustomer().getId()).stream().map(this::response).toList();
    }

    @Transactional(readOnly = true)
    public List<GuestActionResponse> staffList(String category, Role role) {
        boolean filterService = role == Role.HOUSEKEEPER || "SERVICE".equalsIgnoreCase(category);
        boolean filterBooking = "BOOKING".equalsIgnoreCase(category);
        if (category != null && !category.isBlank() && !filterService && !filterBooking)
            throw ApiException.badRequest("INVALID_REQUEST_CATEGORY", "Category must be SERVICE or BOOKING");
        return requests.findAllByOrderByCreatedAtDesc().stream()
                .filter(r -> !filterService || SERVICE_ACTIONS.contains(r.getType()))
                .filter(r -> !filterBooking || BOOKING_ACTIONS.contains(r.getType()))
                .map(r -> response(r, role != Role.HOUSEKEEPER)).toList();
    }

    public GuestActionResponse decideBookingRequest(Long id, boolean approved, String response) {
        GuestServiceRequest request = requests.findByIdForUpdate(id).orElseThrow(() -> ApiException.notFound("Request", id));
        if (!BOOKING_ACTIONS.contains(request.getType()))
            throw ApiException.badRequest("NOT_A_BOOKING_REQUEST", "This action is only for booking change or cancellation requests");
        if (!"NEW".equals(request.getStatus()))
            throw ApiException.conflict("REQUEST_ALREADY_REVIEWED", "This request has already been reviewed");
        if (approved) {
            if ("CANCEL_BOOKING".equals(request.getType())) {
                bookingService.cancelForCustomer(request.getBooking().getId(), request.getCustomer().getId());
            } else {
                bookingService.changeDatesForRequest(request.getBooking().getId(), request.getRequestedCheckIn(), request.getRequestedCheckOut());
            }
            request.setStatus("APPROVED");
        } else {
            request.setStatus("REJECTED");
        }
        request.setResponse(response == null ? null : response.trim());
        request.setUpdatedAt(LocalDateTime.now());
        return response(request);
    }

    public GuestActionResponse updateServiceStatus(Long id, String status, String response) {
        GuestServiceRequest request = requests.findByIdForUpdate(id).orElseThrow(() -> ApiException.notFound("Request", id));
        if (!SERVICE_ACTIONS.contains(request.getType()))
            throw ApiException.badRequest("NOT_A_SERVICE_REQUEST", "Housekeeping can only update stay service requests");
        String next = status == null ? "" : status.trim().toUpperCase();
        if (!List.of("IN_PROGRESS", "COMPLETED", "DECLINED").contains(next))
            throw ApiException.badRequest("INVALID_REQUEST_STATUS", "Choose In progress, Completed, or Declined");
        if (List.of("COMPLETED", "DECLINED").contains(request.getStatus()))
            throw ApiException.conflict("REQUEST_CLOSED", "A completed or declined request cannot be changed");
        request.setStatus(next);
        request.setResponse(response == null ? null : response.trim());
        request.setUpdatedAt(LocalDateTime.now());
        if ("ROOM_CLEANING".equals(request.getType()) && "COMPLETED".equals(next))
            request.getBooking().getRoom().setCleaningStatus("READY");
        return response(request);
    }

    private GuestActionResponse response(GuestServiceRequest r) {
        return response(r, true);
    }

    private GuestActionResponse response(GuestServiceRequest r, boolean includeGuestName) {
        return new GuestActionResponse(r.getId(), r.getBooking().getId(), r.getBooking().getRoom().getRoomNumber(),
                includeGuestName ? r.getBooking().getGuest().getName() : null,
                r.getType(), r.getDetails(), r.getRequestedCheckIn(), r.getRequestedCheckOut(), r.getStatus(),
                r.getResponse(), r.getCreatedAt(), r.getUpdatedAt());
    }
}
