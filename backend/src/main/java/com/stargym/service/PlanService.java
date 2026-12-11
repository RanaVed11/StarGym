package com.stargym.service;

import com.stargym.dto.PlanDtos.*;
import com.stargym.entity.MembershipPlan;
import com.stargym.exception.BusinessException;
import com.stargym.exception.NotFoundException;
import com.stargym.repository.PlanRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@Transactional
public class PlanService {
    private final PlanRepository plans;
    private final AuditService audit;

    public PlanService(PlanRepository plans, AuditService audit) {
        this.plans = plans;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<PlanResponse> list(boolean onlyActive) {
        var list = onlyActive ? plans.findByActiveTrueOrderByPriceAsc() : plans.findAllByOrderByPriceAsc();
        return list.stream().map(PlanResponse::from).toList();
    }

    public PlanResponse create(PlanRequest r) {
        MembershipPlan p = new MembershipPlan();
        apply(p, r);
        p = plans.save(p);
        audit.log("PLAN_CREATED", "MembershipPlan", p.getId(), "Created plan " + p.getName());
        return PlanResponse.from(p);
    }

    /** Existing memberships keep their copied price/dates, so editing a plan never rewrites history. */
    public PlanResponse update(Long id, PlanRequest r) {
        MembershipPlan p = find(id);
        apply(p, r);
        audit.log("PLAN_UPDATED", "MembershipPlan", id, "Updated plan " + p.getName());
        return PlanResponse.from(p);
    }

    public PlanResponse setActive(Long id, boolean active) {
        MembershipPlan p = find(id);
        p.setActive(active);
        audit.log("PLAN_STATUS_CHANGED", "MembershipPlan", id, p.getName() + (active ? " activated" : " deactivated"));
        return PlanResponse.from(p);
    }

    public MembershipPlan find(Long id) {
        return plans.findById(id).orElseThrow(() -> new NotFoundException("Plan not found"));
    }

    private void apply(MembershipPlan p, PlanRequest r) {
        BigDecimal discount = r.discount() == null ? BigDecimal.ZERO : r.discount();
        if (discount.compareTo(r.price()) > 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Discount cannot be more than the price");
        }
        p.setName(r.name().trim());
        p.setDurationValue(r.durationValue());
        p.setDurationUnit(r.durationUnit());
        p.setPrice(r.price());
        p.setDiscount(discount);
        p.setBenefits(r.benefits());
        p.setDescription(r.description());
    }
}
