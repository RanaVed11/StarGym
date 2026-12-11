package com.stargym.dto;

import com.stargym.entity.DurationUnit;
import com.stargym.entity.MembershipPlan;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public final class PlanDtos {
    private PlanDtos() {}

    public record PlanRequest(
            @NotBlank(message = "Plan name is required") @Size(max = 80) String name,
            @Min(value = 1, message = "Duration must be at least 1") @Max(3650) int durationValue,
            @NotNull(message = "Duration unit is required") DurationUnit durationUnit,
            @NotNull(message = "Price is required") @DecimalMin(value = "0.0", message = "Price cannot be negative") BigDecimal price,
            @DecimalMin(value = "0.0", message = "Discount cannot be negative") BigDecimal discount,
            @Size(max = 500) String benefits,
            @Size(max = 500) String description) {}

    public record ActiveRequest(boolean active) {}

    public record PlanResponse(Long id, String name, int durationValue, DurationUnit durationUnit, BigDecimal price,
                               BigDecimal discount, BigDecimal finalPrice, String benefits, String description,
                               boolean active) {
        public static PlanResponse from(MembershipPlan p) {
            return new PlanResponse(p.getId(), p.getName(), p.getDurationValue(), p.getDurationUnit(), p.getPrice(),
                    p.getDiscount(), p.getPrice().subtract(p.getDiscount()).max(BigDecimal.ZERO),
                    p.getBenefits(), p.getDescription(), p.isActive());
        }
    }
}
