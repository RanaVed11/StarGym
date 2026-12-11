package com.stargym.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "membership_plans")
@Getter @Setter @NoArgsConstructor
public class MembershipPlan {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 80)
    private String name;
    @Column(nullable = false)
    private int durationValue;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 10)
    private DurationUnit durationUnit;
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal discount = BigDecimal.ZERO;
    @Column(length = 500)
    private String benefits;
    @Column(length = 500)
    private String description;
    @Column(nullable = false)
    private boolean active = true;

    /**
     * Inclusive last valid day = start + duration - 1 day.
     * plusMonths() clamps to the last day of shorter months (31 Jan + 1 month = 28/29 Feb), leap years included.
     */
    public LocalDate endDateFrom(LocalDate start) {
        LocalDate exclusive = durationUnit == DurationUnit.MONTHS ? start.plusMonths(durationValue) : start.plusDays(durationValue);
        return exclusive.minusDays(1);
    }
}
