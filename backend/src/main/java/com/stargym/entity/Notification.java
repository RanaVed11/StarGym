package com.stargym.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * In-app notification. dedupeKey is UNIQUE so the reminder job can safely run twice (or on two servers)
 * without creating the same reminder again.
 */
@Entity
@Table(name = "notifications", indexes = {@Index(name = "idx_notif_seen_created", columnList = "seen,createdAt"), @Index(name = "idx_notif_member", columnList = "member_id")})
@Getter @Setter @NoArgsConstructor
public class Notification {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 40)
    private String type;
    @Column(nullable = false, length = 150)
    private String title;
    @Column(nullable = false, length = 500)
    private String message;
    @Column(length = 40)
    private String relatedEntity;
    private Long relatedId;
    /** null = for owner/staff, otherwise visible only to that member. */
    @Column(name = "member_id")
    private Long memberId;
    @Column(nullable = false)
    private boolean seen = false;
    @Column(nullable = false, length = 10)
    private String deliveryStatus = "SENT";   // in-app notifications are delivered instantly
    @Column(unique = true, length = 120)
    private String dedupeKey;
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() { if (createdAt == null) createdAt = LocalDateTime.now(java.time.ZoneId.of("Asia/Kolkata")); }
}
