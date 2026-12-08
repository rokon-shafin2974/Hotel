package com.hotel.repository;

import com.hotel.entity.Guest;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface GuestRepository extends JpaRepository<Guest, Long> {

    Optional<Guest> findByEmailIgnoreCase(String email);
    List<Guest> findByNameContainingIgnoreCase(String name);
}
