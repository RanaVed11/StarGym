package com.stargym.scheduler;

import com.stargym.service.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Cron format: second minute hour day-of-month month day-of-week.
 * NOTE: with several backend instances every instance runs this. Idempotency (unique dedupe_key) prevents
 * duplicate notifications; for heavy jobs add a distributed lock such as ShedLock.
 */
@Component
public class ExpiryScheduler {
    private static final Logger log = LoggerFactory.getLogger(ExpiryScheduler.class);
    private final NotificationService notifications;
    private final com.stargym.service.EmailOutboxService outbox;

    public ExpiryScheduler(NotificationService notifications, com.stargym.service.EmailOutboxService outbox) {
        this.notifications = notifications;
        this.outbox = outbox;
    }

    /** Every minute: send queued emails and retry failed ones (max 3 attempts each). */
    @Scheduled(fixedDelay = 60_000, initialDelay = 30_000)
    public void sendEmails() {
        try { outbox.dispatchPending(); } catch (Exception e) { log.error("Email dispatch failed", e); }
    }

    /** 00:05 every day: flip memberships whose end date has passed to EXPIRED. */
    @Scheduled(cron = "0 5 0 * * *", zone = "Asia/Kolkata")
    public void expire() {
        try { notifications.expireMemberships(); } catch (Exception e) { log.error("Expire job failed", e); }
    }

    /** 09:00 every day: create the reminder notifications. */
    @Scheduled(cron = "0 0 9 * * *", zone = "Asia/Kolkata")
    public void remind() {
        try { notifications.generateExpiryReminders(); } catch (Exception e) { log.error("Reminder job failed", e); }
    }
}
