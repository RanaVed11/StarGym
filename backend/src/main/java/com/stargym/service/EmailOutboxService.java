package com.stargym.service;

import com.stargym.entity.EmailOutbox;
import com.stargym.repository.EmailOutboxRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/** Queue + sender with delivery status and retries. Called every minute by the scheduler. */
@Service
public class EmailOutboxService {
    private static final Logger log = LoggerFactory.getLogger(EmailOutboxService.class);
    static final int MAX_ATTEMPTS = 3;

    private final EmailOutboxRepository repo;
    private final EmailService email;
    private final ReceiptPdfService receipts;

    public EmailOutboxService(EmailOutboxRepository repo, EmailService email, ReceiptPdfService receipts) {
        this.repo = repo;
        this.email = email;
        this.receipts = receipts;
    }

    /** Saves an email for sending. Returns false when skipped (no address, or this dedupeKey was already queued). */
    @Transactional
    public boolean enqueue(String to, String subject, String body, Long receiptPaymentId, String dedupeKey) {
        if (to == null || to.isBlank()) return false;
        if (dedupeKey != null && repo.existsByDedupeKey(dedupeKey)) return false;
        EmailOutbox e = new EmailOutbox();
        e.setToEmail(to.trim());
        e.setSubject(subject.length() > 200 ? subject.substring(0, 200) : subject);
        e.setBody(body.length() > 3000 ? body.substring(0, 3000) : body);
        e.setReceiptPaymentId(receiptPaymentId);
        e.setDedupeKey(dedupeKey);
        repo.save(e);
        return true;
    }

    /** Sends PENDING and FAILED (retry) emails. A failure never affects the business transaction that queued the email. */
    @Transactional
    public int dispatchPending() {
        List<EmailOutbox> batch = repo.findTop50ByStatusInAndAttemptsLessThanOrderByIdAsc(List.of("PENDING", "FAILED"), MAX_ATTEMPTS);
        int sent = 0;
        for (EmailOutbox e : batch) {
            if (!email.isEnabled()) {
                e.setStatus("SKIPPED");
                e.setLastError("Email not configured (set MAIL_ENABLED and SMTP settings)");
                continue;
            }
            e.setAttempts(e.getAttempts() + 1);
            try {
                byte[] pdf = e.getReceiptPaymentId() == null ? null : receipts.buildById(e.getReceiptPaymentId());
                String name = e.getReceiptPaymentId() == null ? null : "StarGym-receipt-" + e.getReceiptPaymentId() + ".pdf";
                email.send(e.getToEmail(), e.getSubject(), e.getBody(), pdf, name);
                e.setStatus("SENT");
                e.setSentAt(LocalDateTime.now());
                e.setLastError(null);
                sent++;
            } catch (Exception ex) {
                e.setStatus("FAILED");
                String msg = ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage();
                e.setLastError(msg.length() > 290 ? msg.substring(0, 290) : msg);
                log.warn("Email {} failed (attempt {}): {}", e.getId(), e.getAttempts(), e.getLastError());
            }
        }
        return sent;
    }
}
