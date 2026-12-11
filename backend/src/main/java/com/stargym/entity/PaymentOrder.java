package com.stargym.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** An order created at the payment gateway (Razorpay) for one membership. The webhook is matched against it. */
@Entity
@Table(name = "payment_orders")
@Getter @Setter @NoArgsConstructor
public class PaymentOrder {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 60)
    private String gatewayOrderId;
    @Column(nullable = false)
    private Long membershipId;
    @Column(nullable = false)
    private Long memberId;
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;
    @Column(nullable = false, length = 20)
    private String status = "CREATED";      // CREATED, PAID, FAILED
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() { if (createdAt == null) createdAt = LocalDateTime.now(java.time.ZoneId.of("Asia/Kolkata")); }
}
