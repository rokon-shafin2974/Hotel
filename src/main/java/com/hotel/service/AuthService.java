package com.hotel.service;

import com.hotel.config.JwtService;
import com.hotel.dto.Dtos.*;
import com.hotel.entity.User;
import com.hotel.exception.ApiException;
import com.hotel.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.hotel.entity.Role;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final AuthenticationManager authManager;
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    @Transactional
    public LoginResponse login(LoginRequest req) {
        User found = users.findByUsername(req.username())
                .or(() -> users.findByEmailIgnoreCase(req.username().trim()))
                .orElseThrow(() -> new org.springframework.security.authentication.BadCredentialsException("Invalid credentials"));
        authManager.authenticate(new UsernamePasswordAuthenticationToken(found.getUsername(), req.password()));
        User u = found;
        return new LoginResponse(jwt.generate(u.getUsername(), u.getRole(), u.getTokenVersion()), "Bearer",
                u.getUsername(), u.getRole(), jwt.getExpirationMs());
    }

    @Transactional
    public LoginResponse registerCustomer(CustomerRegistrationRequest req) {
        String email = req.email().trim().toLowerCase();
        if (users.existsByUsername(email) || users.existsByEmailIgnoreCase(email))
            throw ApiException.conflict("ACCOUNT_EXISTS", "An account already exists for this email");
        User u = new User();
        u.setUsername(email);
        u.setEmail(email);
        u.setFullName(req.fullName().trim());
        u.setPhone(req.phone().trim());
        u.setIdNumber(req.idNumber().trim());
        u.setAddress(req.address() == null ? null : req.address().trim());
        u.setPassword(encoder.encode(req.password()));
        u.setRole(Role.CUSTOMER);
        u = users.save(u);
        return new LoginResponse(jwt.generate(u.getUsername(), u.getRole(), u.getTokenVersion()), "Bearer",
                u.getUsername(), u.getRole(), jwt.getExpirationMs());
    }

    @Transactional(readOnly = true)
    public CustomerProfileResponse customerProfile() {
        User u = currentUser();
        return new CustomerProfileResponse(u.getId(), u.getFullName(), u.getEmail(), u.getPhone(), u.getIdNumber(), u.getAddress());
    }

    @Transactional
    public CustomerProfileResponse updateCustomerProfile(CustomerProfileRequest req) {
        User u = currentUser();
        String email = req.email().trim().toLowerCase();
        if (!email.equalsIgnoreCase(u.getEmail()) && (users.existsByUsername(email) || users.existsByEmailIgnoreCase(email)))
            throw ApiException.conflict("ACCOUNT_EXISTS", "An account already exists for this email");
        u.setEmail(email);
        u.setFullName(req.fullName().trim());
        u.setPhone(req.phone().trim());
        u.setIdNumber(req.idNumber().trim());
        u.setAddress(req.address() == null ? null : req.address().trim());
        return new CustomerProfileResponse(u.getId(), u.getFullName(), u.getEmail(), u.getPhone(), u.getIdNumber(), u.getAddress());
    }

    @Transactional(readOnly = true)
    public User currentCustomer() { return currentUser(); }

    @Transactional(readOnly = true)
    public Role currentRole() {
        return users.findByUsername(currentUsername()).map(User::getRole)
                .orElseThrow(() -> ApiException.notFound("User", currentUsername()));
    }

    private User currentUser() {
        User u = users.findByUsername(currentUsername())
                .orElseThrow(() -> ApiException.notFound("User", currentUsername()));
        if (u.getRole() != Role.CUSTOMER)
            throw new ApiException(org.springframework.http.HttpStatus.FORBIDDEN, "CUSTOMER_ACCOUNT_REQUIRED", "Customer account required");
        return u;
    }

    @Transactional
    public void changePassword(ChangePasswordRequest req) {
        User u = users.findByUsername(currentUsername())
                .orElseThrow(() -> ApiException.badRequest("USER_NOT_FOUND", "Current user not found"));
        if (!encoder.matches(req.oldPassword(), u.getPassword()))
            throw ApiException.badRequest("WRONG_PASSWORD", "Old password is incorrect");
        if (encoder.matches(req.newPassword(), u.getPassword()))
            throw ApiException.badRequest("SAME_PASSWORD", "New password must be different from the old one");
        u.setPassword(encoder.encode(req.newPassword()));
        u.setTokenVersion(u.getTokenVersion() + 1);
    }

    private String currentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }
}
