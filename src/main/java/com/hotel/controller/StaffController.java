package com.hotel.controller;

import com.hotel.dto.Dtos.StaffRequest;
import com.hotel.dto.Dtos.StaffResponse;
import com.hotel.service.StaffService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Staff records (position, salary, hire date, active). Admin only. */
@RestController
@RequestMapping("/api/staff")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class StaffController {
    private final StaffService staff;

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public StaffResponse create(@Valid @RequestBody StaffRequest r) { return staff.create(r); }

    @GetMapping
    public List<StaffResponse> list() { return staff.list(); }

    @GetMapping("/{id}")
    public StaffResponse get(@PathVariable Long id) { return staff.get(id); }

    @PutMapping("/{id}")
    public StaffResponse update(@PathVariable Long id, @Valid @RequestBody StaffRequest r) { return staff.update(id, r); }

    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) { staff.delete(id); }
}
