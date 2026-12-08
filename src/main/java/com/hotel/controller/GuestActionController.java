package com.hotel.controller;

import com.hotel.dto.Dtos.*;
import com.hotel.entity.Role;
import com.hotel.service.AuthService;
import com.hotel.service.GuestActionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class GuestActionController {
    private final GuestActionService actions;
    private final AuthService auth;

    @GetMapping("/api/account/requests")
    @PreAuthorize("hasRole('CUSTOMER')")
    public List<GuestActionResponse> mine() { return actions.mine(); }

    @PostMapping("/api/account/requests")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CUSTOMER')")
    public GuestActionResponse create(@Valid @RequestBody GuestActionRequest request) { return actions.create(request); }

    @GetMapping("/api/requests")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST','HOUSEKEEPER')")
    public List<GuestActionResponse> staffList(@RequestParam(required = false) String category) {
        return actions.staffList(category, auth.currentRole());
    }

    @PostMapping("/api/requests/{id}/booking-decision")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    public GuestActionResponse decide(@PathVariable Long id, @Valid @RequestBody BookingRequestDecision request) {
        return actions.decideBookingRequest(id, request.approved(), request.response());
    }

    @PutMapping("/api/requests/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN','HOUSEKEEPER')")
    public GuestActionResponse updateStatus(@PathVariable Long id, @Valid @RequestBody ServiceRequestUpdate request) {
        return actions.updateServiceStatus(id, request.status(), request.response());
    }
}
