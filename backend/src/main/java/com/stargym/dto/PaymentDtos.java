package com.stargym.dto;

import com.stargym.entity.Payment;
import com.stargym.entity.PaymentMethod;
import com.stargym.entity.PaymentType;
import com.stargym.entity.VerificationMode;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class PaymentDtos {
    private PaymentDtos() {}

    public record PaymentRequest(
            @NotNull(message = "Membership is required") Long membershipId,
            @NotNull(message = "Amount is required")
            @DecimalMin(value = "0.01", message = "Amount must be greater than zero")
            @Digits(integer = 10, fraction = 2, message = "Amount has too many digits") BigDecimal amount,
            @NotNull(message = "Payment method is required") PaymentMethod method,
            @Size(max = 100) String transactionReference,
            @Size(max = 300) String notes,
            @Size(max = 80) String idempotencyKey) {}

    public record RefundRequest(
            @NotNull(message = "Amount is required") @DecimalMin(value = "0.01", message = "Amount must be greater than zero") BigDecimal amount,
            @NotBlank(message = "Reason is required") @Size(max = 300) String reason) {}

    public record PaymentResponse(Long id, Long membershipId, Long memberId, String memberCode, String memberName,
                                  BigDecimal amount, PaymentMethod method, PaymentType type, String transactionReference,
                                  LocalDateTime paidAt, String collectedBy, String receiptNo, String notes,
                                  VerificationMode verificationMode, String verifiedBy, String gatewayOrderId,
                                  String gatewayPaymentId) {
        public static PaymentResponse from(Payment p) {
            return new PaymentResponse(p.getId(), p.getMembership().getId(), p.getMember().getId(),
                    p.getMember().getMemberCode(), p.getMember().getFullName(), p.getAmount(), p.getMethod(),
                    p.getType(), p.getTransactionRef(), p.getPaidAt(), p.getCollectedBy(), p.getReceiptNo(),
                    p.getNotes(), p.getVerificationMode(), p.getVerifiedBy(), p.getGatewayOrderId(),
                    p.getGatewayPaymentId());
        }
    }

    public record ReceiptResponse(String receiptNo, String gymName, String memberName, String memberCode,
                                  String planName, BigDecimal amount, PaymentMethod method, PaymentType type,
                                  String transactionRef, LocalDateTime paidAt, String collectedBy,
                                  BigDecimal finalAmount, BigDecimal totalPaid, BigDecimal pending) {}
}
