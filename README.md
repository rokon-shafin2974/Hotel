# Staywise Hotel Management System

A localhost hotel management app built with Spring Boot, Java 17, H2, and a small HTML/CSS/JavaScript frontend.

## Run locally

Requirements: Java 17+ and Maven 3.8+.

```sh
mvn spring-boot:run
```

Open the guest portal at <http://localhost:8080/> and staff management at <http://localhost:8080/management.html>. The default development profile stores data in `./data/hoteldb`. Set `ADMIN_PASSWORD` before the first startup if the database is empty. Development account settings are in `src/main/resources/application-dev.properties`.

## Accounts and access

The system has four roles, each with a separate login and limited access:

- **ADMIN** manages rooms, bookings, guests, staff accounts, and all guest requests.
- **RECEPTIONIST** manages guest records and reservations, completes check-in/check-out and payment recording, and reviews booking change or cancellation requests.
- **HOUSEKEEPER** sees room occupancy and cleaning status and handles in-stay service requests. Guest contact details and booking/payment management are not available to this role.
- **CUSTOMER** registers through the guest portal, browses available rooms, makes reservations, and sees their own profile, stays, and requests.

Admins create receptionist and housekeeper accounts in **Staff**. The account username and temporary password are set there; staff can use those details on the staff sign-in page.

## Main features

- Room listings include facilities/amenities. Staff can record cleaning readiness.
- Guests can ask to change dates or cancel a future confirmed reservation. Reception or an admin approves or declines the request.
- During an active stay, guests can request housekeeping or towels, report maintenance issues, or send another request. Housekeeping or an admin updates its progress.
- Booking checks prevent overlapping reservations and enforce room capacity.
- The staff dashboard summarizes room availability and upcoming arrivals.
- Payment is recorded at check-out. The system does not include additional charges or guest feedback.

## Backend layout

- `controller`: HTTP endpoints and access rules
- `service`: booking and hotel workflow rules
- `repository`: database queries
- `entity`: database records
- `dto`: validated request and response shapes
- `config`: Spring Security, JWT, and initial sample data

The frontend is served from `src/main/resources/static`. H2 is the simplest database for local use; it needs no separate database server. Hibernate creates and updates the local schema.

## Tests

Run `mvn test` to execute the unit and workflow tests. Booking date rules use a half-open stay interval: check-in is included and check-out is excluded. The workflow test exercises role restrictions and the customer, reception, and housekeeping request flows against an in-memory H2 database.
