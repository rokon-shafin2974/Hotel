package com.hotel.service;

import com.hotel.dto.Dtos.GuestRequest;
import com.hotel.entity.Guest;
import com.hotel.exception.ApiException;
import com.hotel.repository.BookingRepository;
import com.hotel.repository.GuestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class GuestService {
    private final GuestRepository guests;
    private final BookingRepository bookings;

    public Guest create(GuestRequest r) {
        String email = r.email().trim().toLowerCase();
        if (guests.findByEmailIgnoreCase(email).isPresent())
            throw ApiException.conflict("DUPLICATE_EMAIL", "A guest with this email already exists");
        Guest g = new Guest();
        apply(g, r);
        g = guests.save(g);
        return g;
    }

    /** Used by the public booking form: reuse the guest with that email or register a new one. */
    public Guest findOrCreate(GuestRequest r) {
        return guests.findByEmailIgnoreCase(r.email().trim()).orElseGet(() -> create(r));
    }

    @Transactional(readOnly = true)
    public List<Guest> list(String name) {
        return (name == null || name.isBlank()) ? guests.findAll() : guests.findByNameContainingIgnoreCase(name.trim());
    }

    @Transactional(readOnly = true)
    public Guest get(Long id) {
        return guests.findById(id).orElseThrow(() -> ApiException.notFound("Guest", id));
    }

    public Guest update(Long id, GuestRequest r) {
        Guest g = get(id);
        guests.findByEmailIgnoreCase(r.email().trim()).ifPresent(other -> {
            if (!other.getId().equals(id))
                throw ApiException.conflict("DUPLICATE_EMAIL", "A guest with this email already exists");
        });
        apply(g, r);
        return g;
    }

    public void delete(Long id) {
        Guest g = get(id);
        if (bookings.existsByGuestId(id))
            throw ApiException.conflict("GUEST_IN_USE", "Guest has bookings and cannot be deleted");
        guests.delete(g);
    }

    private void apply(Guest g, GuestRequest r) {
        g.setName(r.name().trim());
        g.setEmail(r.email().trim().toLowerCase());
        g.setPhone(r.phone().trim());
        g.setAddress(r.address());
        g.setIdNumber(r.idNumber().trim());
    }
}
