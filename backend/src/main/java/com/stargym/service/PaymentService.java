package com.stargym.service;

import com.stargym.dto.CommonDtos.PageResponse;
import com.stargym.dto.PaymentDtos.*;
import com.stargym.entity.*;
import com.stargym.exception.BusinessException;
import com.stargym.exception.NotFoundException;
import com.stargym.repository.MembershipRepository;
import com.stargym.repository.PaymentRepository;
import com.stargym.security.SecurityUtils;
import com.stargym.util.DateUtil;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Money rules live here. Everything that changes balances runs in ONE transaction:
 * if any step throws, the database rolls back ALL steps (no payment saved without the membership update).
 */
@Service
@Transactional
public class PaymentService {
    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private final SecureRandom random = new SecureRandom();

    private final PaymentRepository payments;
    private final MembershipRepository memberships;
    private final SettingsService settings;
    private final AuditService audit;
    private final NotificationService notifications;
    private final EmailOutboxService outbox;

    public PaymentService(PaymentRepository payments, MembershipRepository memberships, SettingsService settings,
                          AuditService audit, NotificationService notifications, EmailOutboxService outbox) {
        this.outbox = outbox;
        this.payments = payments;
        this.memberships = memberships;
        this.settings = settings;
        this.audit = audit;
        this.notifications = notifications;
    }

    public PaymentResponse collect(PaymentRequest r) {
        // Idempotency: the same key returns the original payment instead of charging twice.
        if (r.idempotencyKey() != null && !r.idempotencyKey().isBlank()) {
            Optional<Payment> existing = payments.findByIdempotencyKey(r.idempotencyKey());
            if (existing.isPresent()) return PaymentResponse.from(existing.get());
        }
        // Lock the membership row so two simultaneous payments cannot both see the same pending amount.
        Membership ms = memberships.findByIdForUpdate(r.membershipId())
                .orElseThrow(() -> new NotFoundException("Membership not found"));
        if (ms.getStatus() == MembershipStatus.CANCELLED) {
            throw new BusinessException(HttpStatus.CONFLICT, "Cannot take payment for a cancelled membership");
        }
        BigDecimal amount = r.amount();
        if (amount.compareTo(ms.getPendingAmount()) > 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Amount exceeds the pending balance of " + ms.getPendingAmount());
        }
        String ref = r.transactionReference() == null || r.transactionReference().isBlank() ? null : r.transactionReference().trim();
        if (r.method() == PaymentMethod.UPI && ref == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST,
                    "UPI payments need the transaction reference (UTR). Verify the payment in your bank/UPI app first.");
        }
        if (ref != null && payments.existsByMethodAndTransactionRef(r.method(), ref)) {
            throw new BusinessException(HttpStatus.CONFLICT, "This transaction reference was already recorded");
        }

        String idem = r.idempotencyKey() == null || r.idempotencyKey().isBlank() ? null : r.idempotencyKey();
        VerificationMode mode = r.method() == PaymentMethod.CASH ? VerificationMode.CASH_CONFIRMED : VerificationMode.MANUAL;
        Payment p = record(ms, amount, r.method(), ref, r.notes(), idem, mode, SecurityUtils.currentUsername(), null, null);
        return PaymentResponse.from(p);
    }

    /**
     * Called ONLY by GatewayService after the webhook signature, order, amount and currency were all verified.
     * Never call this from a controller that trusts the browser.
     */
    public Payment recordGateway(Long membershipId, BigDecimal amount, String gatewayPaymentId, String gatewayOrderId) {
        Optional<Payment> existing = payments.findByIdempotencyKey("GW:" + gatewayPaymentId);
        if (existing.isPresent()) return existing.get();
        Membership ms = memberships.findByIdForUpdate(membershipId).orElseThrow(() -> new NotFoundException("Membership not found"));
        return record(ms, amount, PaymentMethod.UPI, gatewayPaymentId, "Verified automatically by payment gateway",
                "GW:" + gatewayPaymentId, VerificationMode.AUTOMATIC, "gateway", gatewayOrderId, gatewayPaymentId);
    }

    /** The one place a payment row is created, so cash, manual and gateway payments all follow the same rules. */
    private Payment record(Membership ms, BigDecimal amount, PaymentMethod method, String ref, String notes, String idem,
                           VerificationMode mode, String by, String gatewayOrderId, String gatewayPaymentId) {
        Payment p = new Payment();
        p.setMembership(ms);
        p.setMember(ms.getMember());
        p.setAmount(amount);
        p.setMethod(method);
        p.setType(PaymentType.PAYMENT);
        p.setTransactionRef(ref);
        p.setPaidAt(DateUtil.now());
        p.setCollectedBy(by);
        p.setVerifiedBy(by);
        p.setVerificationMode(mode);
        p.setReceiptNo(newReceiptNo());
        p.setNotes(notes);
        p.setIdempotencyKey(idem);
        p.setGatewayOrderId(gatewayOrderId);
        p.setGatewayPaymentId(gatewayPaymentId);
        p = payments.save(p);

        ms.setPaid(ms.getPaidAmount().add(amount));
        ms.recalculateStatus(settings.get().getActivationPercent(), DateUtil.today());

        String action = switch (mode) {
            case CASH_CONFIRMED -> "CASH_PAYMENT_CONFIRMED";
            case MANUAL -> "PAYMENT_MANUALLY_VERIFIED";
            case AUTOMATIC -> "PAYMENT_AUTO_VERIFIED";
        };
        audit.log(action, "Payment", p.getId(),
                p.getReceiptNo() + " Rs " + amount + " via " + method + " for " + ms.getMember().getMemberCode());
        notifications.create("PAYMENT", "Payment received",
                ms.getMember().getFullName() + " paid Rs " + amount + " (" + p.getReceiptNo() + ").",
                "Payment", p.getId(), null);
        Member m = ms.getMember();
        notifications.createForMember(m.getId(), "PAYMENT", "Payment confirmed",
                "Rs " + amount + " received (" + p.getReceiptNo() + "). Pending balance: Rs " + ms.getPendingAmount() + ".",
                "PAYMENT_M:" + p.getId());
        // The PAID receipt is emailed only here, i.e. after the payment was confirmed/verified.
        outbox.enqueue(m.getEmail(), "Payment receipt " + p.getReceiptNo(),
                "Hello " + m.getFullName() + ",\n\nWe received Rs " + amount + " (" + method + ") for your "
                        + ms.getPlan().getName() + " membership.\nReceipt: " + p.getReceiptNo()
                        + "\nPending balance: Rs " + ms.getPendingAmount()
                        + "\nMembership status: " + ms.getStatus() + "\n\nYour PDF receipt is attached.\n\n"
                        + settings.get().getGymName(), p.getId(), "RECEIPT:" + p.getId());
        return p;
    }

    /** Owner only (enforced in controller). Creates a REFUND row; the original payment is never changed. */
    public PaymentResponse refund(Long paymentId, RefundRequest r) {
        Payment original = payments.findById(paymentId).orElseThrow(() -> new NotFoundException("Payment not found"));
        if (original.getType() != PaymentType.PAYMENT) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Only a payment can be refunded");
        }
        Membership ms = memberships.findByIdForUpdate(original.getMembership().getId())
                .orElseThrow(() -> new NotFoundException("Membership not found"));
        BigDecimal already = payments.sumRefunded(paymentId);
        BigDecimal refundable = original.getAmount().subtract(already == null ? BigDecimal.ZERO : already);
        if (r.amount().compareTo(refundable) > 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Refund exceeds the refundable amount of " + refundable);
        }
        Payment f = new Payment();
        f.setMembership(ms);
        f.setMember(ms.getMember());
        f.setAmount(r.amount());
        f.setMethod(original.getMethod());
        f.setType(PaymentType.REFUND);
        f.setPaidAt(DateUtil.now());
        f.setCollectedBy(SecurityUtils.currentUsername());
        f.setReceiptNo(newReceiptNo());
        f.setNotes(r.reason());
        f.setRefundOfId(paymentId);
        f = payments.save(f);

        ms.setPaid(ms.getPaidAmount().subtract(r.amount()).max(BigDecimal.ZERO));
        ms.recalculateStatus(settings.get().getActivationPercent(), DateUtil.today());
        audit.log("PAYMENT_REFUNDED", "Payment", f.getId(), "Refund Rs " + r.amount() + " of " + original.getReceiptNo());
        return PaymentResponse.from(f);
    }

    @Transactional(readOnly = true)
    public PageResponse<PaymentResponse> search(Long memberId, Long membershipId, Pageable pageable) {
        // Owner sees everything; staff only see payments they collected themselves.
        boolean owner = SecurityUtils.isOwner();
        String me = SecurityUtils.currentUsername();
        Specification<Payment> spec = (root, q, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (memberId != null) p.add(cb.equal(root.get("member").get("id"), memberId));
            if (membershipId != null) p.add(cb.equal(root.get("membership").get("id"), membershipId));
            if (!owner) p.add(cb.equal(root.get("collectedBy"), me));
            return cb.and(p.toArray(new Predicate[0]));
        };
        Page<Payment> page = payments.findAll(spec, pageable);
        return PageResponse.of(page, PaymentResponse::from);
    }

    @Transactional(readOnly = true)
    public ReceiptResponse receipt(Long paymentId) {
        Payment p = payments.findById(paymentId).orElseThrow(() -> new NotFoundException("Payment not found"));
        if (!SecurityUtils.isOwner() && !p.getCollectedBy().equals(SecurityUtils.currentUsername())) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "You can only view receipts of payments you collected");
        }
        Membership ms = p.getMembership();
        return new ReceiptResponse(p.getReceiptNo(), settings.get().getGymName(), p.getMember().getFullName(),
                p.getMember().getMemberCode(), ms.getPlan().getName(), p.getAmount(), p.getMethod(), p.getType(),
                p.getTransactionRef(), p.getPaidAt(), p.getCollectedBy(), ms.getFinalAmount(), ms.getPaidAmount(),
                ms.getPendingAmount());
    }

    private String newReceiptNo() {
        StringBuilder sb = new StringBuilder("RCP-")
                .append(DateUtil.today().format(DateTimeFormatter.BASIC_ISO_DATE)).append('-');
        for (int i = 0; i < 6; i++) sb.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        return sb.toString(); // UNIQUE column guards the (very unlikely) collision
    }
}
