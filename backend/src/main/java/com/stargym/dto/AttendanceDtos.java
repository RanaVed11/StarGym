package com.stargym.dto;

import com.stargym.entity.Attendance;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalDateTime;

public final class AttendanceDtos {
    private AttendanceDtos() {}

    /** identifier = Member ID (GYM-10001) or phone number. */
    public record CheckRequest(@NotBlank(message = "Member ID or phone is required") String memberCode,
                               @Size(max = 200) String notes) {}

    public record AttendanceResponse(Long id, Long memberId, String memberCode, String memberName,
                                     LocalDate date, LocalDateTime checkInAt, LocalDateTime checkOutAt,
                                     String recordedBy, String notes, LocalDate membershipEndDate, Long daysLeft) {
        public static AttendanceResponse from(Attendance a) {
            return new AttendanceResponse(a.getId(), a.getMember().getId(), a.getMember().getMemberCode(),
                    a.getMember().getFullName(), a.getAttendanceDate(), a.getCheckInAt(), a.getCheckOutAt(),
                    a.getRecordedBy(), a.getNotes(), null, null);
        }

        public AttendanceResponse withMembership(LocalDate end, long daysLeft) {
            return new AttendanceResponse(id, memberId, memberCode, memberName, date, checkInAt, checkOutAt,
                    recordedBy, notes, end, daysLeft);
        }
    }
}
