package com.stargym.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Every email we want to send is first saved here, then sent by a scheduled job. This gives us delivery status,
 * safe retries (max 3 attempts) and no duplicates (dedupeKey is UNIQUE). OTP codes are never stored here.
 */
@Entity
@Table(name = "email_outbox", indexes = @Index(name = "idx_outbox_status", columnList = "status,attempts"))
@Getter @Setter @NoArgsConstructor
public class EmailOutbox {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 150)
    private String toEmail;
    @Column(nullable = false, length = 200)
    private String subject;
    @Column(nullable = false, length = 3000)
    private String body;
    /** When set, the PDF receipt of this payment is attached. */
    private Long receiptPaymentId;
    @Column(nullable = false, length = 20)
    private String status = "PENDING";     // PENDING, SENT, FAILED, SKIPPED
    @Column(nullable = false)
    private int attempts = 0;
    @Column(length = 300)
    private String lastError;
    @Column(unique = true, length = 120)
    private String dedupeKey;
    private LocalDateTime createdAt;
    private LocalDateTime sentAt;

    @PrePersist
    void onCreate() { if (createdAt == null) createdAt = LocalDateTime.now(java.time.ZoneId.of("Asia/Kolkata")); }
}
