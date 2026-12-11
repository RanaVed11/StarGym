package com.stargym.service;

import com.stargym.dto.CommonDtos.PageResponse;
import com.stargym.dto.MemberDtos.*;
import com.stargym.entity.*;
import com.stargym.exception.BusinessException;
import com.stargym.exception.NotFoundException;
import com.stargym.repository.MemberRepository;
import com.stargym.repository.MembershipRepository;
import com.stargym.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import com.stargym.security.SecurityUtils;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@Transactional
public class MemberService {
    private final MemberRepository members;
    private final MembershipRepository memberships;
    private final AuditService audit;
    private final NotificationService notifications;
    private final UserRepository users;
    private final PasswordEncoder encoder;

    public MemberService(MemberRepository members, MembershipRepository memberships, AuditService audit,
                         NotificationService notifications, UserRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
        this.members = members;
        this.memberships = memberships;
        this.audit = audit;
        this.notifications = notifications;
    }

    public MemberResponse register(MemberRequest r) {
        String phone = r.phone().trim();
        String email = blankToNull(r.email());
        if (members.existsByPhone(phone)) {
            throw new BusinessException(HttpStatus.CONFLICT, "A member with this phone number already exists");
        }
        if (email != null && members.existsByEmailIgnoreCase(email)) {
            throw new BusinessException(HttpStatus.CONFLICT, "A member with this email already exists");
        }
        Member m = new Member();
        apply(m, r, phone, email);
        m.setCreatedBy(SecurityUtils.currentUsername());
        // A walk-in with an email also gets a passwordless login so they can see their own dashboard later.
        if (email != null && !users.existsByUsernameIgnoreCase(email)) {
            User u = new User();
            u.setUsername(email.toLowerCase());
            u.setPasswordHash(encoder.encode(java.util.UUID.randomUUID().toString()));
            u.setFullName(r.fullName().trim());
            u.setRole(Role.MEMBER);
            u.setPhone(phone);
            u.setEmail(email.toLowerCase());
            m.setUserId(users.save(u).getId());
        }
        m = members.save(m);
        m.setMemberCode("GYM-" + (10000 + m.getId()));
        audit.log("MEMBER_REGISTERED", "Member", m.getMemberCode(), "Registered " + m.getFullName());
        notifications.create("NEW_MEMBER", "New member registered", m.getFullName() + " (" + m.getMemberCode() + ") joined.",
                "Member", m.getId(), null);
        if (m.isPersonalTrainerRequired()) {
            notifications.create("TRAINER_REQUEST", "Personal trainer requested",
                    m.getFullName() + " (" + m.getMemberCode() + ") wants a personal trainer.", "Member", m.getId(), null);
        }
        return MemberResponse.from(m, null);
    }

    public MemberResponse update(Long id, MemberRequest r) {
        Member m = find(id);
        String phone = r.phone().trim();
        String email = blankToNull(r.email());
        if (!phone.equals(m.getPhone()) && members.existsByPhone(phone)) {
            throw new BusinessException(HttpStatus.CONFLICT, "Another member already uses this phone number");
        }
        if (email != null && !email.equalsIgnoreCase(m.getEmail()) && members.existsByEmailIgnoreCase(email)) {
            throw new BusinessException(HttpStatus.CONFLICT, "Another member already uses this email");
        }
        apply(m, r, phone, email);
        audit.log("MEMBER_UPDATED", "Member", m.getMemberCode(), "Updated profile of " + m.getFullName());
        return toResponse(m);
    }

    /** Owner only (enforced in the controller). Members are never deleted because they have financial history. */
    public MemberResponse changeStatus(Long id, MemberStatus status) {
        Member m = find(id);
        m.setStatus(status);
        audit.log("MEMBER_STATUS_CHANGED", "Member", m.getMemberCode(), "Status set to " + status);
        return toResponse(m);
    }

    @Transactional(readOnly = true)
    public MemberResponse get(Long id) { return toResponse(find(id)); }

    @Transactional(readOnly = true)
    public PageResponse<MemberResponse> search(String q, MemberStatus status, MembershipStatus membershipStatus, Pageable pageable) {
        Specification<Member> spec = (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (q != null && !q.isBlank()) {
                String like = "%" + q.trim().toLowerCase() + "%";
                p.add(cb.or(cb.like(cb.lower(root.get("fullName")), like),
                        cb.like(root.get("phone"), like),
                        cb.like(cb.lower(root.get("memberCode")), like)));
            }
            if (status != null) p.add(cb.equal(root.get("status"), status));
            if (membershipStatus != null) {
                Subquery<Long> sq = query.subquery(Long.class);
                Root<Membership> ms = sq.from(Membership.class);
                sq.select(ms.get("id")).where(cb.equal(ms.get("member"), root), cb.equal(ms.get("status"), membershipStatus));
                p.add(cb.exists(sq));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
        Page<Member> page = members.findAll(spec, pageable);
        // One extra query for the whole page instead of one per row (avoids the N+1 problem).
        Map<Long, Membership> latest = latestFor(page.getContent());
        return PageResponse.of(page, m -> MemberResponse.from(m, latest.get(m.getId())));
    }

    // ---- helpers ----
    public Member find(Long id) {
        return members.findById(id).orElseThrow(() -> new NotFoundException("Member not found"));
    }

    private MemberResponse toResponse(Member m) {
        return MemberResponse.from(m, latestFor(List.of(m)).get(m.getId()));
    }

    private Map<Long, Membership> latestFor(List<Member> list) {
        if (list.isEmpty()) return Map.of();
        List<Long> ids = list.stream().map(Member::getId).toList();
        Map<Long, Membership> out = new HashMap<>();
        for (Membership ms : memberships.findForMembers(ids)) { // sorted newest end date first
            out.putIfAbsent(ms.getMember().getId(), ms);
        }
        return out;
    }

    private void apply(Member m, MemberRequest r, String phone, String email) {
        m.setFullName(r.fullName().trim());
        m.setPhone(phone);
        m.setEmail(email);
        m.setDateOfBirth(r.dateOfBirth());
        m.setGender(blankToNull(r.gender()));
        m.setAddress(blankToNull(r.address()));
        m.setEmergencyContact(blankToNull(r.emergencyContact()));
        m.setNotes(blankToNull(r.notes()));
        if (r.personalTrainerRequired() != null) m.setPersonalTrainerRequired(r.personalTrainerRequired());
    }

    private static String blankToNull(String s) { return s == null || s.isBlank() ? null : s.trim(); }
}
