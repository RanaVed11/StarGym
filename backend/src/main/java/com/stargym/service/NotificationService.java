package com.stargym.service;

import com.stargym.dto.CommonDtos.PageResponse;
import com.stargym.dto.NotificationDtos.*;
import com.stargym.entity.Membership;
import com.stargym.entity.MembershipStatus;
import com.stargym.entity.Notification;
import com.stargym.exception.NotFoundException;
import com.stargym.repository.MembershipRepository;
import com.stargym.repository.NotificationRepository;
import com.stargym.util.DateUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Two separate ideas:
 *  1) RUNNING the job  = deciding which reminders are needed and creating Notification rows (generateExpiryReminders).
 *  2) DELIVERING       = showing them (in-app, instantly) or sending email/WhatsApp (not implemented yet: needs a provider).
 * dedupeKey is UNIQUE, so running the job twice, or on two servers, cannot create the same reminder twice.
 */
@Service
public class NotificationService {
    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository repo;
    private final MembershipRepository memberships;
    private final SettingsService settings;
    private final EmailOutboxService outbox;

    public NotificationService(NotificationRepository repo, MembershipRepository memberships, SettingsService settings,
                               EmailOutboxService outbox) {
        this.repo = repo;
        this.memberships = memberships;
        this.settings = settings;
        this.outbox = outbox;
    }

    /** Creates a notification. If dedupeKey already exists nothing is created. Returns true when created. */
    @Transactional
    public boolean create(String type, String title, String message, String entity, Long entityId, String dedupeKey) {
        if (dedupeKey != null && repo.existsByDedupeKey(dedupeKey)) return false;
        Notification n = new Notification();
        n.setType(type);
        n.setTitle(title);
        n.setMessage(message);
        n.setRelatedEntity(entity);
        n.setRelatedId(entityId);
        n.setDedupeKey(dedupeKey);
        repo.save(n);
        return true;
    }

    @Transactional(readOnly = true)
    public PageResponse<NotificationResponse> list(boolean unreadOnly, Pageable pageable) {
        var page = unreadOnly ? repo.findByMemberIdIsNullAndSeenFalse(pageable) : repo.findByMemberIdIsNull(pageable);
        return PageResponse.of(page, NotificationResponse::from);
    }

    @Transactional(readOnly = true)
    public UnreadCount unread() { return new UnreadCount(repo.countByMemberIdIsNullAndSeenFalse()); }

    @Transactional
    public NotificationResponse markRead(Long id) {
        Notification n = repo.findById(id).orElseThrow(() -> new NotFoundException("Notification not found"));
        if (n.getMemberId() != null) throw new NotFoundException("Notification not found");
        n.setSeen(true);
        return NotificationResponse.from(n);
    }

    // ---- member-facing notifications ----

    /** In-app notification visible only to that member. */
    @Transactional
    public boolean createForMember(Long memberId, String type, String title, String message, String dedupeKey) {
        if (dedupeKey != null && repo.existsByDedupeKey(dedupeKey)) return false;
        Notification n = new Notification();
        n.setType(type);
        n.setTitle(title);
        n.setMessage(message);
        n.setMemberId(memberId);
        n.setDedupeKey(dedupeKey);
        repo.save(n);
        return true;
    }

    @Transactional(readOnly = true)
    public PageResponse<NotificationResponse> listForMember(Long memberId, Pageable pageable) {
        return PageResponse.of(repo.findByMemberId(memberId, pageable), NotificationResponse::from);
    }

    @Transactional(readOnly = true)
    public UnreadCount unreadForMember(Long memberId) { return new UnreadCount(repo.countByMemberIdAndSeenFalse(memberId)); }

    @Transactional
    public NotificationResponse markReadForMember(Long id, Long memberId) {
        Notification n = repo.findById(id).orElseThrow(() -> new NotFoundException("Notification not found"));
        if (!memberId.equals(n.getMemberId())) throw new NotFoundException("Notification not found");
        n.setSeen(true);
        return NotificationResponse.from(n);
    }

    @Transactional
    public int markAllRead() { return repo.markAllSeen(); }

    /**
     * Daily job body. For each reminder day (e.g. 7, 3, 1 and 0 = today) find ACTIVE memberships ending that day
     * which have not been renewed, and create one notification each. Cancelled/renewed memberships are skipped.
     * Returns how many NEW notifications were created.
     */
    @Transactional
    public int generateExpiryReminders() {
        LocalDate today = DateUtil.today();
        Set<Integer> days = new LinkedHashSet<>(settings.reminderDays());
        days.add(0);
        int created = 0;
        for (int d : days) {
            LocalDate target = today.plusDays(d);
            for (Membership ms : memberships.findByStatusAndEndDate(MembershipStatus.ACTIVE, target)) {
                if (memberships.existsByRenewedFromIdAndStatusNot(ms.getId(), MembershipStatus.CANCELLED)) continue;
                String when = d == 0 ? "today" : "in " + d + " day" + (d == 1 ? "" : "s");
                String key = "EXPIRY_" + d + "D:" + ms.getId();
                // If two servers race, the UNIQUE dedupe_key makes the loser's run fail safely; the winner's rows stay.
                if (create("MEMBERSHIP_EXPIRY", "Membership expiring " + when,
                        ms.getMember().getFullName() + " (" + ms.getMember().getMemberCode() + ", "
                                + ms.getMember().getPhone() + ") - " + ms.getPlan().getName()
                                + " ends on " + ms.getEndDate() + ".",
                        "Membership", ms.getId(), key)) created++;
                notifyMemberExpiry(ms, d, when);
            }
        }
        // Memberships that ended yesterday and were not renewed.
        for (Membership ms : memberships.findByStatusAndEndDate(MembershipStatus.EXPIRED, today.minusDays(1))) {
            if (memberships.existsByRenewedFromIdAndStatusNot(ms.getId(), MembershipStatus.CANCELLED)) continue;
            if (create("MEMBERSHIP_EXPIRED", "Membership expired",
                    ms.getMember().getFullName() + " (" + ms.getMember().getMemberCode() + ") expired on "
                            + ms.getEndDate() + ". Renewal pending.",
                    "Membership", ms.getId(), "EXPIRED:" + ms.getId())) created++;
            notifyMemberExpiry(ms, -1, "yesterday");
        }
        log.info("Expiry reminder job finished, {} new notifications", created);
        return created;
    }

    /** The member's own in-app notification + an email to the registered address. Both are de-duplicated. */
    private void notifyMemberExpiry(Membership ms, int daysBefore, String when) {
        var m = ms.getMember();
        String tag = "MEMBER_EXPIRY_" + daysBefore + "D:" + ms.getId();
        long left = java.time.temporal.ChronoUnit.DAYS.between(DateUtil.today(), ms.getEndDate());
        boolean expired = daysBefore < 0;
        String title = expired ? "Your membership has expired" : "Your membership expires " + when;
        createForMember(m.getId(), "MEMBERSHIP_EXPIRY", title,
                ms.getPlan().getName() + " " + (expired ? "ended on " : "ends on ") + ms.getEndDate() + ". Open Renew to continue.", tag);
        var g = settings.get();
        String contact = (g.getContactPhone() == null ? "" : "Phone: " + g.getContactPhone() + "\n")
                + (g.getContactEmail() == null ? "" : "Email: " + g.getContactEmail() + "\n")
                + (g.getAddress() == null ? "" : "Address: " + g.getAddress() + "\n");
        String body = "Hello " + m.getFullName() + ",\n\n"
                + (expired ? "Your membership has expired.\n" : "Your membership is expiring " + when + ".\n")
                + "\nMember ID: " + m.getMemberCode()
                + "\nPlan: " + ms.getPlan().getName()
                + "\nExpiry date: " + ms.getEndDate()
                + "\nRemaining days: " + Math.max(left, 0)
                + "\n\nHow to renew: sign in to StarGym and choose Renew, or visit the reception and pay by cash or UPI QR."
                + "\n\n" + g.getGymName() + "\n" + contact;
        outbox.enqueue(m.getEmail(), g.getGymName() + ": membership " + (expired ? "expired" : "expiring " + when), body, null,
                "EMAIL_" + tag);
    }

    @Transactional
    public int expireMemberships() {
        int n = memberships.expireOld(DateUtil.today());
        log.info("Marked {} memberships as EXPIRED", n);
        return n;
    }
}
