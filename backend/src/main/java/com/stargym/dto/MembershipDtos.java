package com.stargym.dto;

import com.stargym.entity.Membership;
import com.stargym.entity.MembershipStatus;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

public final class MembershipDtos {
    private MembershipDtos() {}

    public record AssignRequest(@NotNull(message = "Member is required") Long memberId,
                                @NotNull(message = "Plan is required") Long planId,
                                LocalDate startDate) {}

    /** planId is optional: omit it to renew with the same plan. */
    public record RenewRequest(Long planId) {}

    public record StatusRequest(@NotNull(message = "Status is required") MembershipStatus status) {}

    public record MembershipResponse(Long id, Long memberId, String memberCode, String memberName, Long planId,
                                     String planName, LocalDate startDate, LocalDate endDate,
                                     BigDecimal originalPrice, BigDecimal discount, BigDecimal finalAmount,
                                     BigDecimal paidAmount, BigDecimal pendingAmount, MembershipStatus status,
                                     String paymentStatus, Long renewedFromId, String createdBy,
                                     LocalDateTime createdAt, long daysLeft) {
        public static MembershipResponse from(Membership m, LocalDate today) {
            String payStatus;
            if (m.getPaidAmount().signum() == 0) payStatus = "UNPAID";
            else if (m.getPendingAmount().signum() > 0) payStatus = "PARTIALLY_PAID";
            else payStatus = "PAID";
            return new MembershipResponse(m.getId(), m.getMember().getId(), m.getMember().getMemberCode(),
                    m.getMember().getFullName(), m.getPlan().getId(), m.getPlan().getName(), m.getStartDate(),
                    m.getEndDate(), m.getOriginalPrice(), m.getDiscount(), m.getFinalAmount(), m.getPaidAmount(),
                    m.getPendingAmount(), m.getStatus(), payStatus, m.getRenewedFromId(), m.getCreatedBy(),
                    m.getCreatedAt(), ChronoUnit.DAYS.between(today, m.getEndDate()));
        }
    }
}
