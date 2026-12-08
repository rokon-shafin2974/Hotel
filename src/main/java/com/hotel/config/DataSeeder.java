package com.hotel.config;

import com.hotel.entity.*;
import com.hotel.repository.RoomRepository;
import com.hotel.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;

/** Creates the first admin (and demo data) on an empty database. CHANGE THE PASSWORDS after first login. */
@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {
    private final UserRepository users;
    private final RoomRepository rooms;
    private final PasswordEncoder encoder;
    private final JdbcTemplate jdbc;
    @Value("${app.admin.username}") private String adminUsername;
    @Value("${app.admin.password}") private String adminPassword;

    @Override
    public void run(String... args) {
        // Older H2 files used a native enum for statuses, so widen it to support new booking states.
        jdbc.execute("ALTER TABLE BOOKINGS ALTER COLUMN STATUS SET DATA TYPE VARCHAR(32)");
        // Widen the stored role type so new staff roles work with existing development databases.
        jdbc.execute("ALTER TABLE USERS ALTER COLUMN ROLE SET DATA TYPE VARCHAR(32)");
        if (users.count() == 0) {
            if (adminPassword == null || adminPassword.isBlank())
                throw new IllegalStateException("Set ADMIN_PASSWORD before starting with an empty database");
            userIfConfigured(adminUsername, adminPassword, "System Admin", Role.ADMIN);
        }
        if (rooms.count() == 0) {
            room("101", RoomType.SINGLE, "50.00", 1);
            room("102", RoomType.SINGLE, "55.00", 1);
            room("201", RoomType.DOUBLE, "90.00", 2);
            room("202", RoomType.DOUBLE, "95.00", 2);
            room("301", RoomType.DELUXE, "150.00", 3);
            room("401", RoomType.SUITE, "300.00", 4);
        }
    }

    private void userIfConfigured(String username, String pass, String name, Role role) {
        if (username != null && !username.isBlank() && pass != null && !pass.isBlank())
            user(username, pass, name, role);
    }

    private void user(String username, String pass, String name, Role role) {
        User u = new User();
        u.setUsername(username);
        u.setPassword(encoder.encode(pass));
        u.setFullName(name);
        u.setRole(role);
        users.save(u);
    }

    private void room(String number, RoomType type, String price, int capacity) {
        Room r = new Room();
        r.setRoomNumber(number);
        r.setType(type);
        r.setPricePerNight(new BigDecimal(price));
        r.setCapacity(capacity);
        r.setStatus(RoomStatus.ACTIVE);
        rooms.save(r);
    }
}
