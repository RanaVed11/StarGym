package com.stargym.service;

import com.stargym.dto.AttendanceDtos.*;
import com.stargym.dto.CommonDtos.PageResponse;
import com.stargym.entity.*;
import com.stargym.exception.BusinessException;
import com.stargym.exception.NotFoundException;
import com.stargym.repository.AttendanceRepository;
import com.stargym.repository.MemberRepository;
import com.stargym.repository.MembershipRepository;
import com.stargym.security.SecurityUtils;
import com.stargym.util.DateUtil;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@Transactional
public class AttendanceService {
    private static final DateTimeFormatter NICE = DateTimeFormatter.ofPattern("d MMMM yyyy");

    private final AttendanceRepository attendance;
    private final MemberRepository members;
    private final MembershipRepository memberships;
    private final AuditService audit;

    public AttendanceService(AttendanceRepository attendance, MemberRepository members,
                             MembershipRepository memberships, AuditService audit) {
        this.attendance = attendance;
        this.members = members;
        this.memberships = memberships;
        this.audit = audit;
    }

    public AttendanceResponse checkIn(CheckRequest r) {
        Member found = lookup(r.memberCode());
        // Lock the member row: prevents a double check-in from two screens at the same instant.
        Member m = members.findByIdForUpdate(found.getId()).orElseThrow();
        LocalDate today = DateUtil.today();

        if (m.getStatus() != MemberStatus.ACTIVE) {
            throw new BusinessException(HttpStatus.CONFLICT, "Member is " + m.getStatus().name().toLowerCase() + ". Check-in not allowed.");
        }
        List<Membership> covering = memberships.findCovering(m.getId(), today);
        if (covering.isEmpty()) throw new BusinessException(HttpStatus.CONFLICT, explainNoMembership(m, today));
        Membership ms = covering.get(0);

        if (attendance.findFirstByMemberIdAndAttendanceDateAndCheckOutAtIsNull(m.getId(), today).isPresent()) {
            throw new BusinessException(HttpStatus.CONFLICT, m.getFullName() + " is already checked in. Check out first.");
        }
        Attendance a = new Attendance();
        a.setMember(m);
        a.setAttendanceDate(today);
        a.setCheckInAt(DateUtil.now());
        a.setRecordedBy(SecurityUtils.currentUsername());
        a.setNotes(r.notes());
        a = attendance.save(a);
        audit.log("MEMBER_CHECKED_IN", "Attendance", a.getId(), m.getMemberCode());
        return AttendanceResponse.from(a).withMembership(ms.getEndDate(), ChronoUnit.DAYS.between(today, ms.getEndDate()));
    }

    public AttendanceResponse checkOut(CheckRequest r) {
        Member m = lookup(r.memberCode());
        Attendance a = attendance.findFirstByMemberIdAndAttendanceDateAndCheckOutAtIsNull(m.getId(), DateUtil.today())
                .orElseThrow(() -> new BusinessException(HttpStatus.CONFLICT, m.getFullName() + " is not currently checked in"));
        a.setCheckOutAt(DateUtil.now());
        audit.log("MEMBER_CHECKED_OUT", "Attendance", a.getId(), m.getMemberCode());
        return AttendanceResponse.from(a);
    }

    @Transactional(readOnly = true)
    public List<AttendanceResponse> byDate(LocalDate date) {
        LocalDate d = date == null ? DateUtil.today() : date;
        return attendance.findByAttendanceDateOrderByCheckInAtDesc(d).stream().map(AttendanceResponse::from).toList();
    }

    /** Members who checked in today and have not checked out yet. */
    @Transactional(readOnly = true)
    public List<AttendanceResponse> inside() {
        return attendance.findByAttendanceDateAndCheckOutAtIsNullOrderByCheckInAtDesc(DateUtil.today())
                .stream().map(AttendanceResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<AttendanceResponse> history(Long memberId) {
        return attendance.findTop100ByMemberIdOrderByCheckInAtDesc(memberId).stream().map(AttendanceResponse::from).toList();
    }

    // ---- helpers ----
    private Member lookup(String identifier) {
        String id = identifier.trim();
        return members.findByMemberCodeIgnoreCase(id)
                .or(() -> members.findByPhone(id))
                .orElseThrow(() -> new NotFoundException("No member found for '" + id + "'"));
    }

    /** Builds the helpful message from the spec: "Membership expired on 25 November 2026. Renew ..." */
    private String explainNoMembership(Member m, LocalDate today) {
        List<Membership> all = memberships.findByMemberIdOrderByStartDateDesc(m.getId());
        if (all.isEmpty()) return "No membership found. Assign a membership before checking in.";
        Membership latest = all.stream().filter(x -> x.getStatus() != MembershipStatus.CANCELLED)
                .max(java.util.Comparator.comparing(Membership::getEndDate)).orElse(null);
        if (latest == null) return "Membership was cancelled. Assign a new membership before checking in.";
        if (latest.getStatus() == MembershipStatus.SUSPENDED) return "Membership is suspended. Contact the owner.";
        if (latest.getEndDate().isBefore(today)) {
            return "Membership expired on " + latest.getEndDate().format(NICE) + ". Renew membership before checking in.";
        }
        if (latest.getStartDate().isAfter(today)) {
            return "Membership starts on " + latest.getStartDate().format(NICE) + ".";
        }
        return "Membership payment is pending (Rs " + latest.getPendingAmount() + " due). Collect payment before checking in.";
    }
}
