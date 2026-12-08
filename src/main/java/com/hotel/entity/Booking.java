package com.hotel.entity;

import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "bookings")
@Getter @Setter @NoArgsConstructor
public class Booking {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false) @JoinColumn(name = "guest_id")
    private Guest guest;

    @ManyToOne(optional = false) @JoinColumn(name = "room_id")
    private Room room;

    @ManyToOne @JoinColumn(name = "customer_user_id")
    @JsonIgnore
    private User customer;

    @Column(nullable = false)
    private LocalDate checkIn;

    @Column(nullable = false)
    private LocalDate checkOut;

    @Column(nullable = false)
    private int numberOfGuests;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal totalPrice;

    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 32, columnDefinition = "VARCHAR(32)")
    private BookingStatus status;

    private String paymentMethod;
    private String paymentStatus;

    private LocalDateTime createdAt;
}
