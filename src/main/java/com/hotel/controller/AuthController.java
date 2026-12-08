package com.hotel.controller;

import com.hotel.dto.Dtos.*;
import com.hotel.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService auth;

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest req) { return auth.login(req); }

    @PostMapping("/register")
    @org.springframework.web.bind.annotation.ResponseStatus(HttpStatus.CREATED)
    public LoginResponse register(@Valid @RequestBody CustomerRegistrationRequest req) { return auth.registerCustomer(req); }

    @GetMapping("/me")
    @PreAuthorize("hasRole('CUSTOMER')")
    public CustomerProfileResponse profile() { return auth.customerProfile(); }

    @PutMapping("/me")
    @PreAuthorize("hasRole('CUSTOMER')")
    public CustomerProfileResponse updateProfile(@Valid @RequestBody CustomerProfileRequest req) {
        return auth.updateCustomerProfile(req);
    }

    /** Any authenticated user can change their own password. */
    @PostMapping("/change-password")
    public Map<String, String> changePassword(@Valid @RequestBody ChangePasswordRequest req) {
        auth.changePassword(req);
        return Map.of("message", "Password changed successfully");
    }
}
