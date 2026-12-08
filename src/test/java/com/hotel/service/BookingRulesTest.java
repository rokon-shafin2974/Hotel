package com.hotel.service;

import com.hotel.exception.ApiException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BookingRulesTest {
    @Test
    void acceptsHalfOpenStayWithCheckoutOnArrivalDate() {
        LocalDate arrival = LocalDate.now().plusDays(1);
        assertDoesNotThrow(() -> BookingRules.validateStay(arrival, arrival.plusDays(2)));
    }

    @Test
    void rejectsSameDayOrReverseStay() {
        LocalDate arrival = LocalDate.now().plusDays(1);
        assertThrows(ApiException.class, () -> BookingRules.validateStay(arrival, arrival));
        assertThrows(ApiException.class, () -> BookingRules.validateStay(arrival.plusDays(1), arrival));
    }

    @Test
    void rejectsPastArrival() {
        LocalDate yesterday = LocalDate.now().minusDays(1);
        assertThrows(ApiException.class, () -> BookingRules.validateStay(yesterday, LocalDate.now()));
    }
}
