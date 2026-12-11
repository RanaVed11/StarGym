package com.stargym.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "trainers")
@Getter @Setter @NoArgsConstructor
public class Trainer {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 100)
    private String fullName;
    @Column(length = 20)
    private String phone;
    @Column(length = 150)
    private String email;
    @Column(length = 120)
    private String specialization;
    /** Availability for new members (e.g. false while fully booked). */
    @Column(nullable = false)
    private boolean available = true;
    @Column(nullable = false)
    private boolean active = true;
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() { if (createdAt == null) createdAt = LocalDateTime.now(java.time.ZoneId.of("Asia/Kolkata")); }
}
