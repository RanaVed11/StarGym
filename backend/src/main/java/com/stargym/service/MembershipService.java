package com.stargym.service;

import com.stargym.dto.CommonDtos.PageResponse;
import com.stargym.dto.MembershipDtos.*;
import com.stargym.entity.*;
import com.stargym.exception.BusinessException;
import com.stargym.exception.NotFoundException;
import com.stargym.repository.MemberRepository;
import com.stargym.repository.MembershipRepository;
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
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
public class MembershipService {
    private final MembershipRepository repo;
    private final MemberRepository members;
    private final PlanService plans;
    private final SettingsService settings;
    private final AuditService audit;

    public MembershipService(MembershipRepository repo, MemberRepository members, PlanService plans,
                             SettingsService settings, AuditService audit) {
        this.repo = repo;
        this.members = members;
        this.plans = plans;
        this.settings = settings;
        this.audit = audit;
    }

    public MembershipResponse assign(AssignRequest r) {
        Member m = members.findById(r.memberId()).orElseThrow(() -> new NotFoundException("Member not found"));
        requireActiveMember(m);
        MembershipPlan plan = plans.find(r.planId());
        if (!plan.isActive()) throw new BusinessException(HttpStatus.BAD_REQUEST, "This plan is not active");
        LocalDate today = DateUtil.today();
        LocalDate start = r.startDate() == null ? today : r.startDate();
        if (start.isBefore(today.minusDays(7))) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Start date cannot be more than 7 days in the past");
        }
        Membership ms = create(m, plan, start, null);
        audit.log("MEMBERSHIP_ASSIGNED", "Membership", ms.getId(), m.getMemberCode() + " -> " + plan.getName());
        return MembershipResponse.from(ms, today);
    }

    /**
     * Renewal rules (end date E = latest non-cancelled membership end, today T):
     *  - T <= E : new membership starts E+1 (no remaining days wasted)
     *  - T >  E : gym setting decides: FROM_TODAY -> starts T, or CONTINUE_FROM_OLD_END -> starts E+1
     * A membership can be renewed only once (duplicate renewals are blocked).
     */
    public MembershipResponse renew(Long membershipId, RenewRequest r) {
        Membership old = repo.findByIdForUpdate(membershipId).orElseThrow(() -> new NotFoundException("Membership not found"));
        if (old.getStatus() == MembershipStatus.CANCELLED) {
            throw new BusinessException(HttpStatus.CONFLICT, "A cancelled membership cannot be renewed. Assign a new membership instead.");
        }
        if (repo.existsByRenewedFromIdAndStatusNot(old.getId(), MembershipStatus.CANCELLED)) {
            throw new BusinessException(HttpStatus.CONFLICT, "This membership has already been renewed");
        }
        Member m = old.getMember();
        requireActiveMember(m);
        MembershipPlan plan = (r == null || r.planId() == null) ? old.getPlan() : plans.find(r.planId());
        if (!plan.isActive()) throw new BusinessException(HttpStatus.BAD_REQUEST, "This plan is not active. Choose another plan.");

        LocalDate today = DateUtil.today();
        LocalDate latestEnd = repo.findLatestEndDate(m.getId());
        if (latestEnd == null) latestEnd = old.getEndDate();
        LocalDate start;
        if (!latestEnd.isBefore(today)) {
            start = latestEnd.plusDays(1);
        } else if (settings.get().getRenewalRule() == RenewalRule.FROM_TODAY) {
            start = today;
        } else {
            start = latestEnd.plusDays(1);
        }
        Membership ms = create(m, plan, start, old.getId());
        audit.log("MEMBERSHIP_RENEWED", "Membership", ms.getId(),
                m.getMemberCode() + " renewed from #" + old.getId() + " starting " + start);
        return MembershipResponse.from(ms, today);
    }

    /** Owner only. SUSPENDED / CANCELLED, or ACTIVE to resume a suspended membership. */
    public MembershipResponse changeStatus(Long id, MembershipStatus target) {
        Membership ms = repo.findByIdForUpdate(id).orElseThrow(() -> new NotFoundException("Membership not found"));
        LocalDate today = DateUtil.today();
        switch (target) {
            case SUSPENDED, CANCELLED -> ms.setStatus(target);
            case ACTIVE -> {
                if (ms.getStatus() != MembershipStatus.SUSPENDED) {
                    throw new BusinessException(HttpStatus.CONFLICT, "Only a suspended membership can be resumed");
                }
                ms.setStatus(MembershipStatus.PENDING_PAYMENT);
                ms.recalculateStatus(settings.get().getActivationPercent(), today);
            }
            default -> throw new BusinessException(HttpStatus.BAD_REQUEST, "Status can only be set to SUSPENDED, CANCELLED or ACTIVE");
        }
        audit.log("MEMBERSHIP_STATUS_CHANGED", "Membership", id, "Status -> " + ms.getStatus());
        return MembershipResponse.from(ms, today);
    }

    @Transactional(readOnly = true)
    public MembershipResponse get(Long id) {
        return MembershipResponse.from(find(id), DateUtil.today());
    }

    @Transactional(readOnly = true)
    public List<MembershipResponse> historyOf(Long memberId) {
        LocalDate today = DateUtil.today();
        return repo.findByMemberIdOrderByStartDateDesc(memberId).stream().map(ms -> MembershipResponse.from(ms, today)).toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<MembershipResponse> search(MembershipStatus status, Long memberId, Boolean pendingOnly, Pageable pageable) {
        Specification<Membership> spec = (root, q, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (status != null) p.add(cb.equal(root.get("status"), status));
            if (memberId != null) p.add(cb.equal(root.get("member").get("id"), memberId));
            if (Boolean.TRUE.equals(pendingOnly)) {
                p.add(cb.greaterThan(root.<BigDecimal>get("pendingAmount"), BigDecimal.ZERO));
                p.add(cb.notEqual(root.get("status"), MembershipStatus.CANCELLED));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
        LocalDate today = DateUtil.today();
        Page<Membership> page = repo.findAll(spec, pageable);
        return PageResponse.of(page, ms -> MembershipResponse.from(ms, today));
    }

    @Transactional(readOnly = true)
    public List<MembershipResponse> expiring(int days, Pageable pageable) {
        LocalDate today = DateUtil.today();
        Page<Membership> page = repo.findByStatusAndEndDateBetween(MembershipStatus.ACTIVE, today, today.plusDays(days), pageable);
        return page.getContent().stream().map(ms -> MembershipResponse.from(ms, today)).toList();
    }

    @Transactional(readOnly = true)
    public List<MembershipResponse> pending(Pageable pageable) {
        return search(null, null, true, pageable).content();
    }

    // ---- helpers ----
    public Membership find(Long id) {
        return repo.findById(id).orElseThrow(() -> new NotFoundException("Membership not found"));
    }

    private Membership create(Member m, MembershipPlan plan, LocalDate start, Long renewedFromId) {
        LocalDate end = plan.endDateFrom(start);
        if (repo.existsOverlap(m.getId(), start, end)) {
            throw new BusinessException(HttpStatus.CONFLICT,
                    "This member already has a membership overlapping " + start + " to " + end + ". Renew it instead.");
        }
        BigDecimal discount = plan.getDiscount() == null ? BigDecimal.ZERO : plan.getDiscount();
        Membership ms = new Membership();
        ms.setMember(m);
        ms.setPlan(plan);
        ms.setStartDate(start);
        ms.setEndDate(end);
        ms.setOriginalPrice(plan.getPrice());
        ms.setDiscount(discount);
        ms.setFinalAmount(plan.getPrice().subtract(discount).max(BigDecimal.ZERO));
        ms.setPaid(BigDecimal.ZERO);
        ms.setStatus(MembershipStatus.PENDING_PAYMENT);
        ms.setRenewedFromId(renewedFromId);
        ms.setCreatedBy(SecurityUtils.currentUsername());
        ms.recalculateStatus(settings.get().getActivationPercent(), DateUtil.today());
        return repo.save(ms);
    }

    private void requireActiveMember(Member m) {
        if (m.getStatus() != MemberStatus.ACTIVE) {
            throw new BusinessException(HttpStatus.CONFLICT, "Member is " + m.getStatus() + ". Activate the member first.");
        }
    }
}
