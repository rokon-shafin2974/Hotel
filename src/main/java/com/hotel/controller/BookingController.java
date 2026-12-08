package com.hotel.controller;

import com.hotel.dto.Dtos.BookingRequest;
import com.hotel.dto.Dtos.CheckOutRequest;
import com.hotel.entity.Booking;
import com.hotel.entity.BookingStatus;
import com.hotel.service.BookingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
public class BookingController {
    private final BookingService bookings;

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public Booking create(@Valid @RequestBody BookingRequest r) { return bookings.create(r); }

    /** GET /api/bookings?status=CONFIRMED */
    @GetMapping
    public List<Booking> list(@RequestParam(required = false) BookingStatus status) { return bookings.list(status); }

    @GetMapping("/{id}")
    public Booking get(@PathVariable Long id) { return bookings.get(id); }

    @GetMapping("/guest/{guestId}")
    public List<Booking> history(@PathVariable Long guestId) { return bookings.historyForGuest(guestId); }

    @PostMapping("/{id}/check-in")
    public Booking checkIn(@PathVariable Long id) { return bookings.checkIn(id); }

    @PostMapping("/{id}/no-show")
    public Booking noShow(@PathVariable Long id) { return bookings.noShow(id); }

    @PostMapping("/{id}/check-out")
    public Booking checkOut(@PathVariable Long id, @Valid @RequestBody CheckOutRequest request) {
        return bookings.checkOut(id, request.paymentMethod());
    }

    @PostMapping("/{id}/cancel")
    public Booking cancel(@PathVariable Long id) { return bookings.cancel(id); }

    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) @PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable Long id) { bookings.delete(id); }
}
