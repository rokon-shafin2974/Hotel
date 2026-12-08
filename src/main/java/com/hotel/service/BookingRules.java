package com.hotel.service;

import com.hotel.entity.BookingStatus;
import com.hotel.exception.ApiException;

import java.time.LocalDate;
import java.util.List;

public final class BookingRules {
    private BookingRules() {}

    /** Statuses that block a room for other guests. */
    public static final List<BookingStatus> ACTIVE = List.of(BookingStatus.CONFIRMED, BookingStatus.CHECKED_IN);

    public static void validateStay(LocalDate checkIn, LocalDate checkOut) {
        if (checkIn == null || checkOut == null)
            throw ApiException.badRequest("INVALID_DATES", "Check-in and check-out dates are required");
        if (!checkOut.isAfter(checkIn))
            throw ApiException.badRequest("INVALID_DATES", "Check-out date must be after check-in date");
        if (checkIn.isBefore(LocalDate.now()))
            throw ApiException.badRequest("INVALID_DATES", "Check-in date cannot be in the past");
    }
}
