package com.hotel.dto;

import com.hotel.entity.*;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** All request / response shapes in one place. */
public final class Dtos {
    private Dtos() {}

    // ---- auth & users ----
    public record LoginRequest(@NotBlank String username, @NotBlank String password) {}
    public record LoginResponse(String token, String tokenType, String username, Role role, long expiresInMs) {}
    public record CustomerRegistrationRequest(@NotBlank @Size(min = 2, max = 100) String fullName,
                                              @NotBlank @Email @Size(max = 50) String email,
                                              @NotBlank @Size(max = 30) String phone,
                                              @NotBlank @Size(max = 50) String idNumber,
                                              @Size(max = 200) String address,
                                              @NotBlank @Size(min = 8, max = 100) String password) {}
    public record CustomerProfileRequest(@NotBlank @Size(min = 2, max = 100) String fullName,
                                         @NotBlank @Email @Size(max = 50) String email,
                                         @NotBlank @Size(max = 30) String phone,
                                         @NotBlank @Size(max = 50) String idNumber,
                                         @Size(max = 200) String address) {}
    public record CustomerProfileResponse(Long id, String fullName, String email, String phone,
                                          String idNumber, String address) {}
    public record CustomerBookingRequest(@NotNull Long roomId, @NotNull LocalDate checkIn,
                                         @NotNull LocalDate checkOut, @NotNull @Min(1) Integer guests) {}
    public record CustomerBookingResponse(Long id, Long roomId, String roomNumber, RoomType roomType,
                                          LocalDate checkIn, LocalDate checkOut, int guests,
                                          BigDecimal totalPrice, BookingStatus status, String paymentMethod,
                                          String paymentStatus, LocalDateTime createdAt) {}
    public record CheckOutRequest(@NotBlank String paymentMethod) {}
    public record ChangePasswordRequest(@NotBlank String oldPassword,
                                        @NotBlank @Size(min = 8, max = 100, message = "must be 8-100 characters") String newPassword) {}
    // ---- rooms ----
    public record RoomRequest(@NotBlank String roomNumber, @NotNull RoomType type,
                              @NotNull @DecimalMin(value = "0.01", message = "must be greater than 0") BigDecimal pricePerNight,
                              @NotNull @Min(1) Integer capacity, RoomStatus status, @Size(max = 500) String description,
                              String cleaningStatus, @Size(max = 500) String amenities) {}

    public record RoomOverview(Long roomId, String roomNumber, RoomType type, int capacity, BigDecimal pricePerNight,
                               RoomStatus roomStatus,
                               String occupancy,            // OCCUPIED | BOOKED | VACANT | MAINTENANCE
                               String cleaningStatus,
                               Long bookingId, BookingStatus bookingStatus, // current occupant, or next arrival if vacant
                               String guestName, String guestPhone, LocalDate checkIn, LocalDate checkOut) {}

    // ---- guests ----
    public record GuestRequest(@NotBlank String name, @NotBlank @Email String email, @NotBlank String phone,
                               String address, @NotBlank String idNumber) {}

    // ---- bookings ----
    public record BookingRequest(@NotNull Long guestId, @NotNull Long roomId, @NotNull LocalDate checkIn,
                                 @NotNull LocalDate checkOut, @NotNull @Min(1) Integer guests) {}
    // ---- staff ----
    public record StaffRequest(@NotBlank String name, @NotBlank String position,
                               @NotNull @DecimalMin("0.00") BigDecimal salary, @NotNull LocalDate hireDate,
                               Boolean active, @NotBlank @Size(max = 50) String username,
                               String temporaryPassword, @NotNull Role accessRole) {}

    public record StaffResponse(Long id, String name, String position, BigDecimal salary, LocalDate hireDate,
                                boolean active, String username, Role accessRole) {}

    public record GuestActionRequest(@NotNull Long bookingId, @NotBlank String type,
                                     @Size(max = 500) String details, LocalDate requestedCheckIn,
                                     LocalDate requestedCheckOut) {}

    public record GuestActionResponse(Long id, Long bookingId, String roomNumber, String guestName, String type, String details,
                                      LocalDate requestedCheckIn, LocalDate requestedCheckOut, String status,
                                      String response, LocalDateTime createdAt, LocalDateTime updatedAt) {}

    public record BookingRequestDecision(@NotNull Boolean approved, @Size(max = 500) String response) {}
    public record ServiceRequestUpdate(@NotBlank String status, @Size(max = 500) String response) {}
    public record CleaningStatusRequest(@NotBlank String status) {}
    public record HousekeepingRoom(Long roomId, String roomNumber, String occupancy, String cleaningStatus,
                                   RoomStatus inventoryStatus) {}
}
