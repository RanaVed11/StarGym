package com.stargym.dto;

import com.stargym.entity.Role;
import jakarta.validation.constraints.*;

public final class AuthDtos {
    private AuthDtos() {}

    public record OtpRequest(@NotBlank(message = "Email is required") @Email(message = "Enter a valid email") @Size(max = 150) String email) {}

    public record OtpVerifyRequest(@NotBlank(message = "Email is required") @Email(message = "Enter a valid email") String email,
                                   @NotBlank(message = "Code is required") @Pattern(regexp = "^\\d{6}$", message = "Code is 6 digits") String code) {}

    /** devOtp is filled ONLY when app.otp.dev-echo=true (local demo). In production it is always null. */
    public record OtpSentResponse(String message, String devOtp) {}

    public record UserInfo(Long id, String username, String fullName, Role role) {}

    public record LoginResponse(String token, String tokenType, long expiresInSeconds, String username, String fullName, Role role) {}
}
