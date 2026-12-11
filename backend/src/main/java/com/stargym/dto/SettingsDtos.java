package com.stargym.dto;

import com.stargym.entity.GymSettings;
import com.stargym.entity.RenewalRule;
import jakarta.validation.constraints.*;

public final class SettingsDtos {
    private SettingsDtos() {}

    /** Only gymName is required; the other fields are optional so a simple form can save just name + UPI ID. */
    public record SettingsRequest(
            @NotBlank(message = "Gym name is required") @Size(max = 100) String gymName,
            @Size(max = 80) String upiId,
            RenewalRule renewalRule,
            @Min(value = 1, message = "Minimum 1%") @Max(value = 100, message = "Maximum 100%") Integer activationPercent,
            @Pattern(regexp = "^(\\d{1,3}(,\\d{1,3})*)?$", message = "Use comma separated days, e.g. 7,3,1") String reminderDays,
            @Pattern(regexp = "^([6-9]\\d{9})?$", message = "Enter a valid 10-digit mobile number") String contactPhone,
            @Email(message = "Enter a valid email") @Size(max = 150) String contactEmail,
            @Size(max = 300) String address,
            Boolean staffCanAssignTrainer) {}

    public record SettingsResponse(String gymName, boolean hasUpiQr, String upiId, String reminderDays,
                                   RenewalRule renewalRule, int activationPercent, String contactPhone,
                                   String contactEmail, String address, boolean staffCanAssignTrainer) {
        public static SettingsResponse from(GymSettings s) {
            return new SettingsResponse(s.getGymName(), s.getUpiQrFile() != null, s.getUpiId(), s.getReminderDays(),
                    s.getRenewalRule(), s.getActivationPercent(), s.getContactPhone(), s.getContactEmail(),
                    s.getAddress(), s.isStaffCanAssignTrainer());
        }
    }
}
