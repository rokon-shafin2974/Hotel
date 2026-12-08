package com.hotel.controller;

import com.hotel.dto.Dtos.GuestRequest;
import com.hotel.entity.Guest;
import com.hotel.service.GuestService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/guests")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
public class GuestController {
    private final GuestService guests;

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public Guest create(@Valid @RequestBody GuestRequest r) { return guests.create(r); }

    /** GET /api/guests?name=john  (search by name; no param = all) */
    @GetMapping
    public List<Guest> list(@RequestParam(required = false) String name) { return guests.list(name); }

    @GetMapping("/{id}")
    public Guest get(@PathVariable Long id) { return guests.get(id); }

    @PutMapping("/{id}")
    public Guest update(@PathVariable Long id, @Valid @RequestBody GuestRequest r) { return guests.update(id, r); }

    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) @PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable Long id) { guests.delete(id); }
}
