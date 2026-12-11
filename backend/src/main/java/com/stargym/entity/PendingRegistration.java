package com.stargym.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** A candidate who filled the form but has not yet proven they own the email. Becomes a Member after OTP verification. */
@Entity
@Table(name = "pending_registrations", indexes = @Index(name = "idx_pending_email", columnList = "email"))
@Getter @Setter @NoArgsConstructor
public class PendingRegistration {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 100)
    private String fullName;
    @Column(nullable = false, length = 150)
    private String email;
    @Column(nullable = false, length = 15)
    private String phone;
    private LocalDate dateOfBirth;
    @Column(length = 20)
    private String gender;
    @Column(length = 300)
    private String address;
    @Column(length = 100)
    private String emergencyContact;
    @Column(nullable = false)
    private boolean personalTrainerRequired = false;
    @Column(nullable = false)
    private String codeHash;
    @Column(nullable = false)
    private LocalDateTime expiresAt;
    @Column(nullable = false)
    private int attempts = 0;
    @Column(nullable = false)
    private LocalDateTime createdAt;
}
