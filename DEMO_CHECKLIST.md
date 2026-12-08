# Local demonstration checklist

1. Start the app from this folder with `mvn spring-boot:run`.
2. Open <http://localhost:8080/> to browse rooms and make a guest reservation.
3. Open <http://localhost:8080/management.html> and sign in with the configured administrator account.
4. In the staff console, review room inventory, bookings, guest records, and staff records.
5. Check in and check out a confirmed reservation, then review its updated status.

The first startup creates a local H2 database and sample rooms. Configure `ADMIN_PASSWORD` before the first startup when using an empty database.
