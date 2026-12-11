package com.stargym;

import com.stargym.entity.DurationUnit;
import com.stargym.entity.Membership;
import com.stargym.entity.MembershipPlan;
import com.stargym.entity.MembershipStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MembershipDateTest {

    private MembershipPlan plan(int v, DurationUnit u) {
        MembershipPlan p = new MembershipPlan();
        p.setDurationValue(v);
        p.setDurationUnit(u);
        return p;
    }

    @Test
    void oneMonthFromNov27EndsDec26() {
        assertEquals(LocalDate.of(2026, 12, 26), plan(1, DurationUnit.MONTHS).endDateFrom(LocalDate.of(2026, 11, 27)));
    }

    @Test
    void monthEndIsClamped() {
        assertEquals(LocalDate.of(2027, 2, 27), plan(1, DurationUnit.MONTHS).endDateFrom(LocalDate.of(2027, 1, 31)));
    }

    @Test
    void leapYearFebruary() {
        assertEquals(LocalDate.of(2028, 2, 28), plan(1, DurationUnit.MONTHS).endDateFrom(LocalDate.of(2028, 1, 31)));
    }

    @Test
    void yearlyEndsDay365() {
        assertEquals(LocalDate.of(2027, 12, 31), plan(12, DurationUnit.MONTHS).endDateFrom(LocalDate.of(2027, 1, 1)));
    }

    private Membership ms(String paid, LocalDate end) {
        Membership m = new Membership();
        m.setFinalAmount(new BigDecimal("4000"));
        m.setPaid(new BigDecimal(paid));
        m.setEndDate(end);
        m.setStatus(MembershipStatus.PENDING_PAYMENT);
        return m;
    }

    @Test
    void partialPaymentKeepsPendingStatus() {
        Membership m = ms("3000", LocalDate.of(2026, 12, 31));
        m.recalculateStatus(100, LocalDate.of(2026, 11, 28));
        assertEquals(MembershipStatus.PENDING_PAYMENT, m.getStatus());
        assertEquals(new BigDecimal("1000"), m.getPendingAmount());
    }

    @Test
    void fullPaymentActivates() {
        Membership m = ms("4000", LocalDate.of(2026, 12, 31));
        m.recalculateStatus(100, LocalDate.of(2026, 11, 28));
        assertEquals(MembershipStatus.ACTIVE, m.getStatus());
    }

    @Test
    void pastEndDateIsExpired() {
        Membership m = ms("4000", LocalDate.of(2026, 11, 20));
        m.recalculateStatus(100, LocalDate.of(2026, 11, 28));
        assertEquals(MembershipStatus.EXPIRED, m.getStatus());
    }
}
