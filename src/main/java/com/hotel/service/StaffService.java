package com.hotel.service;

import com.hotel.dto.Dtos.StaffRequest;
import com.hotel.dto.Dtos.StaffResponse;
import com.hotel.entity.Role;
import com.hotel.entity.Staff;
import com.hotel.entity.User;
import com.hotel.exception.ApiException;
import com.hotel.repository.StaffRepository;
import com.hotel.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class StaffService {
    private final StaffRepository staff;
    private final UserRepository users;
    private final PasswordEncoder encoder;

    public StaffResponse create(StaffRequest r) {
        validateAccessRole(r.accessRole());
        String username = r.username().trim();
        if (users.existsByUsername(username)) throw ApiException.conflict("USERNAME_EXISTS", "That login username is already in use");
        if (r.temporaryPassword() == null || r.temporaryPassword().length() < 8)
            throw ApiException.badRequest("PASSWORD_REQUIRED", "A staff login password of at least 8 characters is required");
        User account = new User();
        account.setUsername(username);
        account.setFullName(r.name().trim());
        account.setPassword(encoder.encode(r.temporaryPassword()));
        account.setRole(r.accessRole());
        account.setEnabled(r.active() == null || r.active());
        account = users.save(account);
        Staff s = new Staff();
        apply(s, r);
        s.setAccount(account);
        s = staff.save(s);
        return response(s);
    }

    @Transactional(readOnly = true)
    public List<StaffResponse> list() { return staff.findAll().stream().map(this::response).toList(); }

    @Transactional(readOnly = true)
    public StaffResponse get(Long id) {
        return response(staff.findById(id).orElseThrow(() -> ApiException.notFound("Staff member", id)));
    }

    public StaffResponse update(Long id, StaffRequest r) {
        Staff s = staff.findById(id).orElseThrow(() -> ApiException.notFound("Staff member", id));
        validateAccessRole(r.accessRole());
        User account = s.getAccount();
        String username = r.username().trim();
        users.findByUsername(username).ifPresent(other -> {
            if (!other.getId().equals(account.getId())) throw ApiException.conflict("USERNAME_EXISTS", "That login username is already in use");
        });
        account.setUsername(username);
        account.setFullName(r.name().trim());
        account.setRole(r.accessRole());
        if (r.temporaryPassword() != null && !r.temporaryPassword().isBlank()) {
            if (r.temporaryPassword().length() < 8) throw ApiException.badRequest("INVALID_PASSWORD", "Staff password must contain at least 8 characters");
            account.setPassword(encoder.encode(r.temporaryPassword()));
            account.setTokenVersion(account.getTokenVersion() + 1);
        }
        apply(s, r);
        account.setEnabled(s.isActive());
        if (!s.isActive()) account.setTokenVersion(account.getTokenVersion() + 1);
        return response(s);
    }

    public void delete(Long id) {
        Staff s = staff.findById(id).orElseThrow(() -> ApiException.notFound("Staff member", id));
        User account = s.getAccount();
        staff.delete(s);
        users.delete(account);
    }

    private void apply(Staff s, StaffRequest r) {
        s.setName(r.name().trim());
        s.setPosition(r.position().trim());
        s.setSalary(r.salary());
        s.setHireDate(r.hireDate());
        s.setActive(r.active() == null || r.active());
    }

    private void validateAccessRole(Role role) {
        if (role != Role.RECEPTIONIST && role != Role.HOUSEKEEPER)
            throw ApiException.badRequest("INVALID_STAFF_ROLE", "Staff accounts must use RECEPTIONIST or HOUSEKEEPER role");
    }

    private StaffResponse response(Staff s) {
        return new StaffResponse(s.getId(), s.getName(), s.getPosition(), s.getSalary(), s.getHireDate(),
                s.isActive(), s.getAccount().getUsername(), s.getAccount().getRole());
    }
}
