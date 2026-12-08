package com.hotel.controller;

import com.hotel.dto.Dtos.*;
import com.hotel.entity.*;
import com.hotel.service.RoomService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Room inventory endpoints for admin and reception; room changes stay admin-only. */
@RestController
@RequestMapping("/api/rooms")
@RequiredArgsConstructor
public class RoomController {
    private final RoomService rooms;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    public List<Room> list(@RequestParam(required = false) RoomType type,
                           @RequestParam(required = false) BigDecimal minPrice,
                           @RequestParam(required = false) BigDecimal maxPrice,
                           @RequestParam(required = false) Integer guests,
                           @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate checkIn,
                           @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate checkOut) {
        return rooms.search(type, minPrice, maxPrice, guests, checkIn, checkOut, true);
    }

    /** Rooms free between two dates (ACTIVE and not booked). */
    @GetMapping("/available")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    public List<Room> available(@RequestParam @DateTimeFormat(iso = ISO.DATE) LocalDate checkIn,
                                @RequestParam @DateTimeFormat(iso = ISO.DATE) LocalDate checkOut,
                                @RequestParam(required = false) Integer guests,
                                @RequestParam(required = false) RoomType type) {
        return rooms.search(type, null, null, guests, checkIn, checkOut, false);
    }

    /** Staff dashboard: which rooms are empty / occupied, who is inside, check-in and check-out dates. */
    @GetMapping("/overview")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    public List<RoomOverview> overview() {
        return rooms.overview();
    }

    @GetMapping("/{id}") @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    public Room get(@PathVariable Long id) { return rooms.get(id); }

    @PostMapping @ResponseStatus(HttpStatus.CREATED) @PreAuthorize("hasRole('ADMIN')")
    public Room create(@Valid @RequestBody RoomRequest r) { return rooms.create(r); }

    @PutMapping("/{id}") @PreAuthorize("hasRole('ADMIN')")
    public Room update(@PathVariable Long id, @Valid @RequestBody RoomRequest r) { return rooms.update(id, r); }

    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) @PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable Long id) { rooms.delete(id); }
}
