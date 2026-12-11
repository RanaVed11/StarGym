package com.stargym.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Append-only money ledger. Corrections are REFUND rows; payments are never edited or deleted. */
@Entity
@Table(name = "payments", indexes = {
        @Index(name = "idx_pay_paid_at", columnList = "paidAt"),
        @Index(name = "idx_pay_ref", columnList = "method,transactionRef")})
@Getter @Setter @NoArgsConstructor
public class Payment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "membership_id")
    private Membership membership;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "member_id")
    private Member member;
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 10)
    private PaymentMethod method;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 10)
    private PaymentType type = PaymentType.PAYMENT;
    @Column(length = 100)
    private String transactionRef;
    @Column(nullable = false)
    private LocalDateTime paidAt;
    @Column(length = 60)
    private String collectedBy;
    @Column(unique = true, length = 30)
    private String receiptNo;
    @Column(length = 300)
    private String notes;
    @Column(unique = true, length = 80)
    private String idempotencyKey;
    private Long refundOfId;
    /** CASH_CONFIRMED = receptionist counted cash; MANUAL = staff verified a UPI/card payment; AUTOMATIC = gateway webhook. */
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private VerificationMode verificationMode = VerificationMode.MANUAL;
    @Column(length = 60)
    private String verifiedBy;
    @Column(length = 60)
    private String gatewayOrderId;
    @Column(length = 60)
    private String gatewayPaymentId;
}
