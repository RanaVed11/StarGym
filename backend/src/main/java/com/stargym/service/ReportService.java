package com.stargym.service;

import com.stargym.dto.ReportDtos.*;
import com.stargym.entity.Payment;
import com.stargym.repository.*;
import com.stargym.util.DateUtil;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** All aggregation is done by the database (SUM/COUNT/GROUP BY). We never load every row into Java memory. */
@Service
@Transactional(readOnly = true)
public class ReportService {
    private final PaymentRepository payments;
    private final ExpenseRepository expenses;
    private final AttendanceRepository attendance;
    private final MembershipRepository memberships;

    public ReportService(PaymentRepository payments, ExpenseRepository expenses, AttendanceRepository attendance,
                         MembershipRepository memberships) {
        this.payments = payments;
        this.expenses = expenses;
        this.attendance = attendance;
        this.memberships = memberships;
    }

    public List<MonthlyFinance> monthlyFinance(int months) {
        int n = Math.max(1, Math.min(months, 24));
        LocalDate first = DateUtil.today().withDayOfMonth(1).minusMonths(n - 1L);
        List<MonthlyFinance> out = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            LocalDate start = first.plusMonths(i);
            LocalDate next = start.plusMonths(1);
            BigDecimal rev = nz(payments.netBetween(start.atStartOfDay(), next.atStartOfDay()));
            BigDecimal exp = nz(expenses.sumBetween(start, next.minusDays(1)));
            out.add(new MonthlyFinance(start.format(DateTimeFormatter.ofPattern("yyyy-MM")), rev, exp, rev.subtract(exp)));
        }
        return out;
    }

    /** Revenue (payments - refunds), expenses and net profit between two dates (inclusive). */
    public Summary summary(LocalDate from, LocalDate to) {
        BigDecimal rev = nz(payments.netBetween(from.atStartOfDay(), to.plusDays(1).atStartOfDay()));
        BigDecimal exp = nz(expenses.sumBetween(from, to));
        return new Summary(rev, exp, rev.subtract(exp));
    }

    public List<LabelAmount> paymentMethods(LocalDate from, LocalDate to) {
        List<LabelAmount> out = new ArrayList<>();
        for (Object[] row : payments.methodDistribution(from.atStartOfDay(), to.plusDays(1).atStartOfDay())) {
            out.add(new LabelAmount(String.valueOf(row[0]), (BigDecimal) row[1]));
        }
        return out;
    }

    public List<LabelCount> planDistribution() {
        List<LabelCount> out = new ArrayList<>();
        for (Object[] row : memberships.planDistribution()) {
            out.add(new LabelCount(String.valueOf(row[0]), ((Number) row[1]).longValue()));
        }
        return out;
    }

    public List<DailyCount> attendanceTrend(int days) {
        int n = Math.max(1, Math.min(days, 90));
        LocalDate today = DateUtil.today();
        List<DailyCount> out = new ArrayList<>();
        for (int i = n - 1; i >= 0; i--) {
            LocalDate d = today.minusDays(i);
            out.add(new DailyCount(d, attendance.countByAttendanceDate(d)));
        }
        return out;
    }

    /** CSV of payments in a date range (max 10,000 rows per export). */
    public String paymentsCsv(LocalDate from, LocalDate to) {
        List<Payment> rows = payments.findForExport(from.atStartOfDay(), to.plusDays(1).atStartOfDay(), PageRequest.of(0, 10000));
        StringBuilder sb = new StringBuilder("Receipt,Date,Member ID,Member,Type,Method,Amount,Reference,Collected By\n");
        for (Payment p : rows) {
            sb.append(csv(p.getReceiptNo())).append(',').append(p.getPaidAt()).append(',')
              .append(csv(p.getMember().getMemberCode())).append(',').append(csv(p.getMember().getFullName())).append(',')
              .append(p.getType()).append(',').append(p.getMethod()).append(',').append(p.getAmount()).append(',')
              .append(csv(p.getTransactionRef())).append(',').append(csv(p.getCollectedBy())).append('\n');
        }
        return sb.toString();
    }

    /** Quotes values and neutralises spreadsheet formula injection (cells starting with = + - @). */
    private static String csv(String v) {
        if (v == null) return "";
        String s = v;
        if (!s.isEmpty() && "=+-@".indexOf(s.charAt(0)) >= 0) s = "'" + s;
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }

    private static BigDecimal nz(BigDecimal v) { return v == null ? BigDecimal.ZERO : v; }
}
