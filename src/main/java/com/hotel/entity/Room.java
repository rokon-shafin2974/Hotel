package com.hotel.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "rooms")
@Getter @Setter @NoArgsConstructor
public class Room {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String roomNumber;

    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private RoomType type;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal pricePerNight;

    @Column(nullable = false)
    private int capacity;

    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private RoomStatus status = RoomStatus.ACTIVE;

    @Column(length = 500)
    private String description;

    @Column(length = 500)
    private String amenities;

    @Column(length = 32)
    private String cleaningStatus = "READY";

    public String getCleaningStatus() {
        return cleaningStatus == null ? "READY" : cleaningStatus;
    }
}
