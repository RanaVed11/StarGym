package com.stargym.dto;

import com.stargym.dto.MembershipDtos.MembershipResponse;
import com.stargym.dto.PaymentDtos.PaymentResponse;
import com.stargym.dto.PublicDtos.GymInfo;
import com.stargym.dto.TrainerDtos.TrainerResponse;
import com.stargym.entity.Attendance;
import com.stargym.entity.Member;
import com.stargym.entity.MemberStatus;
import jakarta.validation.constraints.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Everything a logged-in MEMBER may see. All of it is filtered by the member's own id on the server. */
public final class MeDtos {
    private MeDtos() {}

    public record MeProfile(Long id, String memberCode, String fullName, String phone, String email, LocalDate dateOfBirth,
                            String gender, String address, String emergencyContact, MemberStatus status,
                            LocalDateTime registeredAt, boolean personalTrainerRequired, TrainerResponse trainer) {
        public static MeProfile from(Member m, TrainerResponse trainer) {
            return new MeProfile(m.getId(), m.getMemberCode(), m.getFullName(), m.getPhone(), m.getEmail(),
                    m.getDateOfBirth(), m.getGender(), m.getAddress(), m.getEmergencyContact(), m.getStatus(),
                    m.getRegisteredAt(), m.isPersonalTrainerRequired(), trainer);
        }
    }

    public record MeAttendance(LocalDate date, LocalDateTime checkInAt, LocalDateTime checkOutAt) {
        public static MeAttendance from(Attendance a) {
            return new MeAttendance(a.getAttendanceDate(), a.getCheckInAt(), a.getCheckOutAt());
        }
    }

    public record MeDashboard(MeProfile profile, MembershipResponse currentMembership, List<MembershipResponse> memberships,
                              List<PaymentResponse> payments, List<MeAttendance> attendance, long unreadNotifications,
                              GymInfo gym, boolean hasQr, boolean onlinePaymentAvailable) {}

    /** payOption is CASH or QR; it only tells the receptionist what the member intends. Nothing is paid by this call. */
    public record PlanChoice(@NotNull(message = "Plan is required") Long planId,
                             @Pattern(regexp = "^(CASH|QR)?$", message = "Pay option must be CASH or QR") String payOption) {}

    public record RenewChoice(Long planId) {}

    public record ProfileUpdate(@Past(message = "Date of birth must be in the past") LocalDate dateOfBirth,
                                @Size(max = 20) String gender, @Size(max = 300) String address,
                                @Size(max = 100) String emergencyContact) {}
}
