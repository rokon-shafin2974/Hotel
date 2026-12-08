package com.hotel.controller;

import com.hotel.dto.Dtos.CleaningStatusRequest;
import com.hotel.dto.Dtos.HousekeepingRoom;
import com.hotel.service.RoomService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/housekeeping")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','HOUSEKEEPER')")
public class HousekeepingController {
    private final RoomService rooms;

    @GetMapping("/rooms")
    public List<HousekeepingRoom> rooms() { return rooms.housekeepingRooms(); }

    @PutMapping("/rooms/{id}/cleaning-status")
    public HousekeepingRoom updateRoom(@PathVariable Long id, @Valid @RequestBody CleaningStatusRequest request) {
        return rooms.updateCleaningStatus(id, request.status());
    }
}
