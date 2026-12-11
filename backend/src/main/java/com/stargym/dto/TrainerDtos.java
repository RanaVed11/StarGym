package com.stargym.dto;

import com.stargym.entity.Member;
import com.stargym.entity.Trainer;
import jakarta.validation.constraints.*;

public final class TrainerDtos {
    private TrainerDtos() {}

    public record TrainerRequest(
            @NotBlank(message = "Name is required") @Size(max = 100) String fullName,
            @Pattern(regexp = "^([6-9]\\d{9})?$", message = "Enter a valid 10-digit mobile number") String phone,
            @Email(message = "Enter a valid email") @Size(max = 150) String email,
            @Size(max = 120) String specialization,
            Boolean available) {}

    public record ActiveRequest(boolean active) {}

    public record AssignRequest(@NotNull(message = "Trainer is required") Long trainerId) {}

    public record TrainerResponse(Long id, String fullName, String phone, String email, String specialization,
                                  boolean available, boolean active) {
        public static TrainerResponse from(Trainer t) {
            return new TrainerResponse(t.getId(), t.getFullName(), t.getPhone(), t.getEmail(), t.getSpecialization(),
                    t.isAvailable(), t.isActive());
        }
    }

    public record TrainerRequestItem(Long memberId, String memberCode, String fullName, String phone, Long trainerId) {
        public static TrainerRequestItem from(Member m) {
            return new TrainerRequestItem(m.getId(), m.getMemberCode(), m.getFullName(), m.getPhone(), m.getTrainerId());
        }
    }
}
