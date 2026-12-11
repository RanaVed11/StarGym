package com.stargym.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** One row per webhook delivery. The UNIQUE eventId is what makes a repeated delivery harmless (idempotency). */
@Entity
@Table(name = "payment_webhook_events")
@Getter @Setter @NoArgsConstructor
public class PaymentWebhookEvent {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 100)
    private String eventId;
    @Column(length = 60)
    private String eventType;
    @Column(length = 60)
    private String gatewayPaymentId;
    @Column(nullable = false, length = 30)
    private String result;                 // PROCESSED, REJECTED_MISMATCH, UNKNOWN_ORDER, PAYMENT_FAILED, IGNORED
    @Column(length = 300)
    private String detail;
    private LocalDateTime receivedAt;

    @PrePersist
    void onCreate() { if (receivedAt == null) receivedAt = LocalDateTime.now(java.time.ZoneId.of("Asia/Kolkata")); }
}
