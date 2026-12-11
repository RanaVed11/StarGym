package com.stargym.dto;

import jakarta.validation.constraints.*;

import java.time.LocalDate;

public final class PublicDtos {
    private PublicDtos() {}

    public record GymInfo(String gymName, String contactPhone, String contactEmail, String address) {}

    public record RegisterRequest(
            @NotBlank(message = "Full name is required") @Size(max = 100) String fullName,
            @NotBlank(message = "Email is required") @Email(message = "Enter a valid email") @Size(max = 150) String email,
            @NotBlank(message = "Phone is required")
            @Pattern(regexp = "^[6-9]\\d{9}$", message = "Enter a valid 10-digit Indian mobile number") String phone,
            @Past(message = "Date of birth must be in the past") LocalDate dateOfBirth,
            @Size(max = 20) String gender,
            @Size(max = 300) String address,
            @Size(max = 100) String emergencyContact,
            @NotNull(message = "Please answer the personal trainer question") Boolean personalTrainerRequired) {}
}
