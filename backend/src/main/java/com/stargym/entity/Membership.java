package com.stargym.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * One membership period. Price and discount are COPIED from the plan when created, so editing a plan later
 * never changes history. paid/pending are recalculated by the backend, never trusted from the browser.
 */
@Entity
@Table(name = "memberships", indexes = {
        @Index(name = "idx_ms_status_end", columnList = "status,endDate"),
        @Index(name = "idx_ms_member_end", columnList = "member_id,endDate")})
@Getter @Setter @NoArgsConstructor
public class Membership {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "member_id")
    private Member member;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "plan_id")
    private MembershipPlan plan;
    @Column(nullable = false)
    private LocalDate startDate;
    @Column(nullable = false)
    private LocalDate endDate;            // inclusive: the last valid day
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal originalPrice;
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal discount = BigDecimal.ZERO;
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal finalAmount;
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal paidAmount = BigDecimal.ZERO;
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal pendingAmount = BigDecimal.ZERO;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private MembershipStatus status = MembershipStatus.PENDING_PAYMENT;
    private Long renewedFromId;
    @Column(length = 60)
    private String createdBy;
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() { if (createdAt == null) createdAt = LocalDateTime.now(java.time.ZoneId.of("Asia/Kolkata")); }

    /** Sets the total paid amount and derives the pending balance (never below zero). */
    public void setPaid(BigDecimal paid) {
        this.paidAmount = paid;
        this.pendingAmount = finalAmount.subtract(paid).max(BigDecimal.ZERO);
    }

    /**
     * Status is decided here, in the backend:
     * - CANCELLED / SUSPENDED are manual decisions and are left alone.
     * - Not enough paid (below the gym's activation %) -> PENDING_PAYMENT.
     * - Enough paid -> ACTIVE, or EXPIRED when the end date has already passed.
     */
    public void recalculateStatus(int activationPercent, LocalDate today) {
        if (status == MembershipStatus.CANCELLED || status == MembershipStatus.SUSPENDED) return;
        boolean enough = finalAmount.signum() == 0
                || paidAmount.multiply(BigDecimal.valueOf(100)).compareTo(finalAmount.multiply(BigDecimal.valueOf(activationPercent))) >= 0;
        if (!enough) status = MembershipStatus.PENDING_PAYMENT;
        else status = endDate.isBefore(today) ? MembershipStatus.EXPIRED : MembershipStatus.ACTIVE;
    }
}
