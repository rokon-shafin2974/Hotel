package com.hotel.controller;

import com.hotel.dto.Dtos.CustomerBookingRequest;
import com.hotel.entity.Booking;
import com.hotel.dto.Dtos.CustomerBookingResponse;
import com.hotel.service.AuthService;
import com.hotel.service.BookingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/account/bookings")
@RequiredArgsConstructor
@PreAuthorize("hasRole('CUSTOMER')")
public class CustomerAccountController {
    private final AuthService auth;
    private final BookingService bookings;

    @GetMapping
    public List<CustomerBookingResponse> history() {
        return bookings.historyForCustomer(auth.currentCustomer().getId()).stream().map(this::response).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CustomerBookingResponse create(@Valid @RequestBody CustomerBookingRequest request) {
        return response(bookings.createForCustomer(auth.currentCustomer(), request));
    }

    private CustomerBookingResponse response(Booking b) {
        return new CustomerBookingResponse(b.getId(), b.getRoom().getId(), b.getRoom().getRoomNumber(), b.getRoom().getType(),
                b.getCheckIn(), b.getCheckOut(), b.getNumberOfGuests(), b.getTotalPrice(), b.getStatus(),
                b.getPaymentMethod(), b.getPaymentStatus(), b.getCreatedAt());
    }
}
