package com.stargym.repository;

import com.stargym.entity.MembershipPlan;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlanRepository extends JpaRepository<MembershipPlan, Long> {
    List<MembershipPlan> findByActiveTrueOrderByPriceAsc();
    List<MembershipPlan> findAllByOrderByPriceAsc();
}
