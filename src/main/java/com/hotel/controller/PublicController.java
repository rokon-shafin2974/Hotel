package com.hotel.controller;

import com.hotel.entity.Room;
import com.hotel.entity.RoomStatus;
import com.hotel.entity.RoomType;
import com.hotel.exception.ApiException;
import com.hotel.service.RoomService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Public read-only room discovery; reservations require a customer account. */
@RestController
@RequestMapping("/api/public")
@RequiredArgsConstructor
public class PublicController {
    private final RoomService rooms;

    @GetMapping("/rooms")
    public List<Room> rooms(@RequestParam(required = false) RoomType type,
                            @RequestParam(required = false) BigDecimal minPrice,
                            @RequestParam(required = false) BigDecimal maxPrice,
                            @RequestParam(required = false) Integer guests,
                            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate checkIn,
                            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate checkOut) {
        return rooms.search(type, minPrice, maxPrice, guests, checkIn, checkOut, false);
    }

    @GetMapping("/rooms/{id}")
    public Room room(@PathVariable Long id) {
        Room room = rooms.get(id);
        if (room.getStatus() != RoomStatus.ACTIVE) throw ApiException.notFound("Room", id);
        return room;
    }
}
