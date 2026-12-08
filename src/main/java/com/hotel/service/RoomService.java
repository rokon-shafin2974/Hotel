package com.hotel.service;

import com.hotel.dto.Dtos.*;
import com.hotel.entity.*;
import com.hotel.exception.ApiException;
import com.hotel.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class RoomService {
    private final RoomRepository rooms;
    private final BookingRepository bookings;

    /**
     * Filter rooms. If checkIn/checkOut are supplied only rooms that are ACTIVE and free for
     * the whole stay are returned. Otherwise maintenance rooms are included only if requested (staff view).
     */
    @Transactional(readOnly = true)
    public List<Room> search(RoomType type, BigDecimal minPrice, BigDecimal maxPrice, Integer guests,
                             LocalDate checkIn, LocalDate checkOut, boolean includeMaintenance) {
        if ((checkIn == null) != (checkOut == null))
            throw ApiException.badRequest("INVALID_DATES", "Provide both checkIn and checkOut");
        Set<Long> busy = new HashSet<>();
        boolean byDates = checkIn != null;
        if (byDates) {
            BookingRules.validateStay(checkIn, checkOut);
            busy.addAll(bookings.findBookedRoomIds(BookingRules.ACTIVE, checkIn, checkOut));
        }
        return rooms.findAll(Sort.by("roomNumber")).stream()
                .filter(r -> type == null || r.getType() == type)
                .filter(r -> minPrice == null || r.getPricePerNight().compareTo(minPrice) >= 0)
                .filter(r -> maxPrice == null || r.getPricePerNight().compareTo(maxPrice) <= 0)
                .filter(r -> guests == null || r.getCapacity() >= guests)
                .filter(r -> byDates ? (r.getStatus() == RoomStatus.ACTIVE && !busy.contains(r.getId()))
                                     : (includeMaintenance || r.getStatus() == RoomStatus.ACTIVE))
                .toList();
    }

    @Transactional(readOnly = true)
    public Room get(Long id) {
        return rooms.findById(id).orElseThrow(() -> ApiException.notFound("Room", id));
    }

    public Room create(RoomRequest r) {
        if (rooms.existsByRoomNumber(r.roomNumber().trim()))
            throw ApiException.conflict("DUPLICATE_ROOM_NUMBER", "Room number " + r.roomNumber() + " already exists");
        Room room = new Room();
        apply(room, r);
        room = rooms.save(room);
        return room;
    }

    public Room update(Long id, RoomRequest r) {
        Room room = rooms.findByIdForUpdate(id).orElseThrow(() -> ApiException.notFound("Room", id));
        rooms.findByRoomNumber(r.roomNumber().trim()).ifPresent(other -> {
            if (!other.getId().equals(id))
                throw ApiException.conflict("DUPLICATE_ROOM_NUMBER", "Room number " + r.roomNumber() + " already exists");
        });
        if (r.status() == RoomStatus.MAINTENANCE && (bookings.existsByRoomIdAndStatus(id, BookingStatus.CHECKED_IN)
                || bookings.existsByRoomIdAndStatus(id, BookingStatus.CONFIRMED)))
            throw ApiException.conflict("ROOM_HAS_RESERVATIONS", "Cannot put a room with active reservations under maintenance");
        if (bookings.existsOverCapacityReservation(id, BookingRules.ACTIVE, r.capacity()))
            throw ApiException.conflict("ROOM_CAPACITY_IN_USE", "Room capacity cannot be lowered below the guest count of an active reservation");
        apply(room, r);
        return room;
    }

    public void delete(Long id) {
        Room room = get(id);
        if (bookings.existsByRoomId(id))
            throw ApiException.conflict("ROOM_IN_USE", "Room has booking history and cannot be deleted; set it to MAINTENANCE instead");
        rooms.delete(room);
    }

    /** Staff view: every room with its state today, current occupant or next arrival, and check-in/out dates. */
    @Transactional(readOnly = true)
    public List<RoomOverview> overview() {
        Map<Long, List<Booking>> byRoom = bookings
                .findByStatusIn(BookingRules.ACTIVE).stream()
                .collect(Collectors.groupingBy(b -> b.getRoom().getId()));
        List<RoomOverview> out = new ArrayList<>();
        for (Room r : rooms.findAll(Sort.by("roomNumber"))) {
            List<Booking> list = byRoom.getOrDefault(r.getId(), List.of());
            Booking current = list.stream().filter(b -> b.getStatus() == BookingStatus.CHECKED_IN).findFirst().orElse(null);
            Booking next = list.stream().filter(b -> b.getStatus() == BookingStatus.CONFIRMED)
                    .min(Comparator.comparing(Booking::getCheckIn)).orElse(null);
            Booking shown = current != null ? current : next;
            String state = current != null ? "OCCUPIED" : (r.getStatus() == RoomStatus.MAINTENANCE ? "MAINTENANCE" : (shown != null ? "BOOKED" : "VACANT"));
            out.add(new RoomOverview(r.getId(), r.getRoomNumber(), r.getType(), r.getCapacity(), r.getPricePerNight(),
                    r.getStatus(), state, r.getCleaningStatus(),
                    shown == null ? null : shown.getId(), shown == null ? null : shown.getStatus(),
                    shown == null ? null : shown.getGuest().getName(), shown == null ? null : shown.getGuest().getPhone(),
                    shown == null ? null : shown.getCheckIn(), shown == null ? null : shown.getCheckOut()));
        }
        return out;
    }

    @Transactional(readOnly = true)
    public List<HousekeepingRoom> housekeepingRooms() {
        return overview().stream().map(r -> new HousekeepingRoom(r.roomId(), r.roomNumber(), r.occupancy(),
                r.cleaningStatus(), r.roomStatus())).toList();
    }

    public HousekeepingRoom updateCleaningStatus(Long id, String status) {
        String value = status == null ? "" : status.trim().toUpperCase();
        if (!List.of("READY", "NEEDS_CLEANING").contains(value))
            throw ApiException.badRequest("INVALID_CLEANING_STATUS", "Cleaning status must be READY or NEEDS_CLEANING");
        Room room = rooms.findByIdForUpdate(id).orElseThrow(() -> ApiException.notFound("Room", id));
        room.setCleaningStatus(value);
        return new HousekeepingRoom(room.getId(), room.getRoomNumber(), "", room.getCleaningStatus(), room.getStatus());
    }

    private void apply(Room room, RoomRequest r) {
        if (r.cleaningStatus() != null && !List.of("READY", "NEEDS_CLEANING").contains(r.cleaningStatus().trim().toUpperCase()))
            throw ApiException.badRequest("INVALID_CLEANING_STATUS", "Cleaning status must be READY or NEEDS_CLEANING");
        room.setRoomNumber(r.roomNumber().trim());
        room.setType(r.type());
        room.setPricePerNight(r.pricePerNight());
        room.setCapacity(r.capacity());
        room.setStatus(r.status() == null ? RoomStatus.ACTIVE : r.status());
        room.setDescription(r.description());
        room.setAmenities(r.amenities() == null ? null : r.amenities().trim());
        if (r.cleaningStatus() != null) room.setCleaningStatus(r.cleaningStatus().trim().toUpperCase());
    }
}
