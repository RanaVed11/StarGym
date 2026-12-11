package com.stargym.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "members", indexes = {@Index(name = "idx_member_name", columnList = "fullName"),
        @Index(name = "idx_member_status", columnList = "status")})
@Getter @Setter @NoArgsConstructor
public class Member {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(unique = true, length = 20)
    private String memberCode;            // GYM-10001, set right after the first save
    @Column(nullable = false, length = 100)
    private String fullName;
    @Column(nullable = false, unique = true, length = 15)
    private String phone;
    @Column(length = 150)
    private String email;
    private LocalDate dateOfBirth;
    @Column(length = 20)
    private String gender;
    @Column(length = 300)
    private String address;
    @Column(length = 100)
    private String emergencyContact;
    @Column(length = 500)
    private String notes;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private MemberStatus status = MemberStatus.ACTIVE;
    private LocalDateTime registeredAt;
    @Column(length = 60)
    private String createdBy;
    /** Login account of this member (null for walk-ins registered by staff who never logged in). */
    private Long userId;
    /** Answer to "Do you need a Personal Trainer?" (optional; can be changed later via a request). */
    @Column(nullable = false)
    private boolean personalTrainerRequired = false;
    private Long trainerId;

    @PrePersist
    void onCreate() { if (registeredAt == null) registeredAt = LocalDateTime.now(java.time.ZoneId.of("Asia/Kolkata")); }
}
