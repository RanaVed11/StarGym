package com.stargym.service;

import com.stargym.dto.DashboardDtos.*;
import com.stargym.entity.*;
import com.stargym.repository.*;
import com.stargym.util.DateUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Every number comes from database queries (COUNT / SUM), never from loading lists into memory. */
@Service
@Transactional(readOnly = true)
public class DashboardService {
    private final MemberRepository members;
    private final MembershipRepository memberships;
    private final PaymentRepository payments;
    private final AttendanceRepository attendance;
    private final UserRepository users;

    public DashboardService(MemberRepository members, MembershipRepository memberships, PaymentRepository payments,
                            AttendanceRepository attendance, UserRepository users) {
        this.members = members;
        this.memberships = memberships;
        this.payments = payments;
        this.attendance = attendance;
        this.users = users;
    }

    public OwnerStats owner() {
        LocalDate today = DateUtil.today();
        LocalDate monthStart = today.withDayOfMonth(1);
        LocalDateTime from = monthStart.atStartOfDay();
        LocalDateTime to = monthStart.plusMonths(1).atStartOfDay();
        return new OwnerStats(
                members.count(),
                members.countByStatus(MemberStatus.ACTIVE),
                members.count() - members.countByStatus(MemberStatus.ACTIVE),
                memberships.countByStatus(MembershipStatus.EXPIRED),
                attendance.countByAttendanceDate(today),
                nz(payments.netBetween(from, to)),
                nz(payments.netAll()),
                nz(memberships.sumPending()),
                memberships.countByStatusAndEndDateBetween(MembershipStatus.ACTIVE, today, today.plusDays(7)),
                users.countByRole(Role.STAFF),
                members.countByRegisteredAtBetween(from, to));
    }

    /** Staff see operational counts only - no revenue figures. */
    public StaffStats staff() {
        LocalDate today = DateUtil.today();
        return new StaffStats(
                attendance.countByAttendanceDate(today),
                members.countByStatus(MemberStatus.ACTIVE),
                members.countByRegisteredAtBetween(today.atStartOfDay(), today.plusDays(1).atStartOfDay()),
                memberships.countByStatusAndEndDateBetween(MembershipStatus.ACTIVE, today, today.plusDays(7)),
                memberships.countPending(),
                attendance.countByAttendanceDateAndCheckOutAtIsNull(today));
    }

    private static BigDecimal nz(BigDecimal v) { return v == null ? BigDecimal.ZERO : v; }
}
