package com.stargym.dto;

import com.stargym.entity.Member;
import com.stargym.entity.MemberStatus;
import com.stargym.entity.Membership;
import jakarta.validation.constraints.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

public final class MemberDtos {
    private MemberDtos() {}

    public record MemberRequest(
            @NotBlank(message = "Full name is required") @Size(max = 100) String fullName,
            @NotBlank(message = "Phone is required")
            @Pattern(regexp = "^[6-9]\\d{9}$", message = "Enter a valid 10-digit Indian mobile number") String phone,
            @Email(message = "Enter a valid email") @Size(max = 150) String email,
            @Past(message = "Date of birth must be in the past") LocalDate dateOfBirth,
            @Size(max = 20) String gender,
            @Size(max = 300) String address,
            @Size(max = 100) String emergencyContact,
            @Size(max = 500) String notes,
            Boolean personalTrainerRequired) {}

    public record StatusRequest(@NotNull(message = "Status is required") MemberStatus status) {}

    public record MemberResponse(Long id, String memberCode, String fullName, String phone, String email,
                                 LocalDate dateOfBirth, String gender, String address, String emergencyContact,
                                 String notes, MemberStatus status, LocalDateTime registeredAt,
                                 String currentMembershipStatus, LocalDate currentMembershipEnd,
                                 boolean personalTrainerRequired, Long trainerId) {
        public static MemberResponse from(Member m, Membership latest) {
            return new MemberResponse(m.getId(), m.getMemberCode(), m.getFullName(), m.getPhone(), m.getEmail(),
                    m.getDateOfBirth(), m.getGender(), m.getAddress(), m.getEmergencyContact(), m.getNotes(),
                    m.getStatus(), m.getRegisteredAt(),
                    latest == null ? null : latest.getStatus().name(),
                    latest == null ? null : latest.getEndDate(), m.isPersonalTrainerRequired(), m.getTrainerId());
        }
    }
}
