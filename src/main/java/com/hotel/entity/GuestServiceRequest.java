package com.hotel.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "guest_service_requests")
@Getter @Setter @NoArgsConstructor
public class GuestServiceRequest {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false) @JoinColumn(name = "booking_id")
    private Booking booking;

    @ManyToOne(optional = false) @JoinColumn(name = "customer_user_id")
    @JsonIgnore
    private User customer;

    @Column(nullable = false, length = 32)
    private String type;

    @Column(length = 500)
    private String details;

    private LocalDate requestedCheckIn;
    private LocalDate requestedCheckOut;

    @Column(nullable = false, length = 24)
    private String status = "NEW";

    @Column(length = 500)
    private String response;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
