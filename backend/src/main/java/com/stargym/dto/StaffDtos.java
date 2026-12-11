package com.stargym.dto;

import com.stargym.entity.User;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public final class StaffDtos {
    private StaffDtos() {}

    /** Staff have no password: they sign in with a code emailed to this address. */
    public record StaffRequest(
            @NotBlank(message = "Full name is required") @Size(max = 100) String fullName,
            @NotBlank(message = "Email is required (staff sign in with an emailed code)")
            @Email(message = "Enter a valid email") @Size(max = 150) String email,
            @Pattern(regexp = "^([6-9]\\d{9})?$", message = "Enter a valid 10-digit mobile number") String phone,
            @Size(max = 60) String position,
            LocalDate joiningDate,
            @DecimalMin("0.0") BigDecimal salary) {}

    public record ActiveRequest(boolean active) {}

    public record StaffResponse(Long id, String username, String fullName, String role, String phone, String email,
                                String position, LocalDate joiningDate, BigDecimal salary, boolean active) {
        public static StaffResponse from(User u) {
            return new StaffResponse(u.getId(), u.getUsername(), u.getFullName(), u.getRole().name(), u.getPhone(),
                    u.getEmail(), u.getPosition(), u.getJoiningDate(), u.getSalary(), u.isActive());
        }
    }
}
