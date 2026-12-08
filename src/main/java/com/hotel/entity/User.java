package com.hotel.entity;

import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "users")
@Getter @Setter @NoArgsConstructor
public class User {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @Column(nullable = false)
    @JsonIgnore
    private String password; // BCrypt hash

    @Column(nullable = false)
    private long tokenVersion = 0;

    // Retained for compatibility with existing local H2 databases created before this field was removed.
    @Column(nullable = false)
    private boolean enabled = true;

    private String fullName;
    private String email;
    private String phone;
    private String address;
    private String idNumber;

    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 32, columnDefinition = "VARCHAR(32)")
    private Role role;
}
