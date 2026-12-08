package com.hotel;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;

import java.time.LocalDate;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:roles-flow;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "app.admin.username=admin",
        "app.admin.password=AdminPass123",
        "app.jwt.secret=role-flow-test-secret-that-is-long-enough-123456"
})
class RoleAndGuestRequestFlowTest {
    @Autowired TestRestTemplate http;
    @Autowired ObjectMapper mapper;

    @Test
    void rolesAndGuestRequestsWorkAcrossTheHotelFlow() throws Exception {
        String admin = login("admin", "AdminPass123");
        JsonNode receptionist = post("/api/staff", admin, Map.of(
                "name", "Ria Reception", "position", "Reception", "salary", 25000,
                "hireDate", LocalDate.now().toString(), "active", true, "username", "ria.reception",
                "temporaryPassword", "Reception123", "accessRole", "RECEPTIONIST"), HttpStatus.CREATED);
        JsonNode housekeeper = post("/api/staff", admin, Map.of(
                "name", "Hadi Housekeeping", "position", "Cleaner", "salary", 18000,
                "hireDate", LocalDate.now().toString(), "active", true, "username", "hadi.housekeeping",
                "temporaryPassword", "Housekeep123", "accessRole", "HOUSEKEEPER"), HttpStatus.CREATED);
        assertEquals("RECEPTIONIST", receptionist.get("accessRole").asText());
        assertEquals("HOUSEKEEPER", housekeeper.get("accessRole").asText());

        String reception = login("ria.reception", "Reception123");
        String cleaner = login("hadi.housekeeping", "Housekeep123");
        assertStatus(HttpMethod.GET, "/api/staff", reception, null, HttpStatus.FORBIDDEN);
        assertStatus(HttpMethod.GET, "/api/bookings", cleaner, null, HttpStatus.FORBIDDEN);
        assertStatus(HttpMethod.GET, "/api/housekeeping/rooms", reception, null, HttpStatus.FORBIDDEN);
        assertStatus(HttpMethod.GET, "/api/housekeeping/rooms", cleaner, null, HttpStatus.OK);

        JsonNode room = post("/api/rooms", admin, Map.of(
                "roomNumber", "901", "type", "DOUBLE", "pricePerNight", 120,
                "capacity", 2, "status", "ACTIVE", "description", "Bright test room",
                "amenities", "Wi-Fi, Air conditioning, Smart TV", "cleaningStatus", "READY"), HttpStatus.CREATED);
        long roomId = room.get("id").asLong();
        JsonNode publicRoom = get("/api/public/rooms/" + roomId, null, HttpStatus.OK);
        assertTrue(publicRoom.get("amenities").asText().contains("Wi-Fi"));

        JsonNode customerLogin = post("/api/auth/register", null, Map.of(
                "fullName", "Test Guest", "email", "request-flow@example.test", "phone", "01700000000",
                "idNumber", "TEST-9001", "address", "Dhaka", "password", "GuestPass123"), HttpStatus.CREATED);
        String customer = customerLogin.get("token").asText();
        LocalDate checkIn = LocalDate.now().plusDays(2);
        JsonNode booking = post("/api/account/bookings", customer, Map.of("roomId", roomId,
                "checkIn", checkIn.toString(), "checkOut", checkIn.plusDays(2).toString(), "guests", 2), HttpStatus.CREATED);
        long bookingId = booking.get("id").asLong();
        post("/api/bookings/" + bookingId + "/check-in", reception, Map.of(), HttpStatus.OK);

        JsonNode serviceRequest = post("/api/account/requests", customer, Map.of(
                "bookingId", bookingId, "type", "ROOM_CLEANING", "details", "Please refresh the room"), HttpStatus.CREATED);
        long serviceRequestId = serviceRequest.get("id").asLong();
        JsonNode visibleToHousekeeping = get("/api/requests?category=SERVICE", cleaner, HttpStatus.OK);
        assertTrue(visibleToHousekeeping.toString().contains("ROOM_CLEANING"));
        put("/api/requests/" + serviceRequestId + "/status", cleaner,
                Map.of("status", "IN_PROGRESS", "response", "Housekeeping started"), HttpStatus.OK);
        put("/api/requests/" + serviceRequestId + "/status", cleaner,
                Map.of("status", "COMPLETED", "response", "Room refreshed"), HttpStatus.OK);
        JsonNode customerRequests = get("/api/account/requests", customer, HttpStatus.OK);
        assertTrue(customerRequests.toString().contains("COMPLETED"));
        assertFalse(get("/api/housekeeping/rooms", cleaner, HttpStatus.OK).toString().contains("01700000000"));

        post("/api/bookings/" + bookingId + "/check-out", reception,
                Map.of("paymentMethod", "CASH"), HttpStatus.OK);
        assertEquals("NEEDS_CLEANING", get("/api/public/rooms/" + roomId, null, HttpStatus.OK).get("cleaningStatus").asText());

        LocalDate otherArrival = LocalDate.now().plusDays(5);
        JsonNode dateBooking = post("/api/account/bookings", customer, Map.of("roomId", roomId,
                "checkIn", otherArrival.toString(), "checkOut", otherArrival.plusDays(2).toString(), "guests", 2), HttpStatus.CREATED);
        JsonNode dateChange = post("/api/account/requests", customer, Map.of("bookingId", dateBooking.get("id").asLong(),
                "type", "CHANGE_DATES", "requestedCheckIn", otherArrival.plusDays(4).toString(),
                "requestedCheckOut", otherArrival.plusDays(6).toString(), "details", "Change travel plan"), HttpStatus.CREATED);
        post("/api/requests/" + dateChange.get("id").asLong() + "/booking-decision", reception,
                Map.of("approved", true, "response", "Dates updated"), HttpStatus.OK);
        JsonNode bookings = get("/api/account/bookings", customer, HttpStatus.OK);
        assertTrue(bookings.toString().contains(otherArrival.plusDays(4).toString()));

        JsonNode cancellationBooking = post("/api/account/bookings", customer, Map.of("roomId", roomId,
                "checkIn", LocalDate.now().plusDays(12).toString(), "checkOut", LocalDate.now().plusDays(13).toString(), "guests", 2), HttpStatus.CREATED);
        JsonNode cancellation = post("/api/account/requests", customer, Map.of("bookingId", cancellationBooking.get("id").asLong(),
                "type", "CANCEL_BOOKING", "details", "Plans changed"), HttpStatus.CREATED);
        post("/api/requests/" + cancellation.get("id").asLong() + "/booking-decision", reception,
                Map.of("approved", true, "response", "Reservation cancelled"), HttpStatus.OK);
        assertTrue(get("/api/account/bookings", customer, HttpStatus.OK).toString().contains("CANCELLED"));
        assertStatus(HttpMethod.GET, "/api/requests", customer, null, HttpStatus.FORBIDDEN);
    }

    private String login(String username, String password) throws Exception {
        return post("/api/auth/login", null, Map.of("username", username, "password", password), HttpStatus.OK)
                .get("token").asText();
    }

    private JsonNode get(String path, String token, HttpStatus expected) throws Exception {
        return request(HttpMethod.GET, path, token, null, expected);
    }

    private JsonNode post(String path, String token, Object body, HttpStatus expected) throws Exception {
        return request(HttpMethod.POST, path, token, body, expected);
    }

    private JsonNode put(String path, String token, Object body, HttpStatus expected) throws Exception {
        return request(HttpMethod.PUT, path, token, body, expected);
    }

    private void assertStatus(HttpMethod method, String path, String token, Object body, HttpStatus expected) throws Exception {
        request(method, path, token, body, expected);
    }

    private JsonNode request(HttpMethod method, String path, String token, Object body, HttpStatus expected) throws Exception {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (token != null) headers.setBearerAuth(token);
        String json = body == null ? null : mapper.writeValueAsString(body);
        ResponseEntity<String> response = http.exchange(path, method, new HttpEntity<>(json, headers), String.class);
        assertEquals(expected, response.getStatusCode(), method + " " + path + " response: " + response.getBody());
        return response.getBody() == null || response.getBody().isBlank() ? mapper.createObjectNode() : mapper.readTree(response.getBody());
    }
}
