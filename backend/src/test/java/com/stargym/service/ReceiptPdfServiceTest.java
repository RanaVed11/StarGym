package com.stargym.service;

import com.stargym.entity.*;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ReceiptPdfServiceTest {
    @Test
    void createsAPdfForAPartialPayment() {
        SettingsService settings = mock(SettingsService.class);
        GymSettings g = new GymSettings();
        g.setGymName("StarGym");
        when(settings.get()).thenReturn(g);

        Member m = new Member();
        m.setFullName("Test Member");
        m.setMemberCode("GYM-10001");
        MembershipPlan plan = new MembershipPlan();
        plan.setName("Monthly");
        plan.setDurationValue(1);
        plan.setDurationUnit(DurationUnit.MONTHS);
        Membership ms = new Membership();
        ms.setMember(m);
        ms.setPlan(plan);
        ms.setStartDate(LocalDate.of(2026, 1, 1));
        ms.setEndDate(LocalDate.of(2026, 1, 31));
        ms.setFinalAmount(new BigDecimal("1500"));
        ms.setPaid(new BigDecimal("500"));
        Payment p = new Payment();
        p.setMember(m);
        p.setMembership(ms);
        p.setAmount(new BigDecimal("500"));
        p.setMethod(PaymentMethod.CASH);
        p.setType(PaymentType.PAYMENT);
        p.setVerificationMode(VerificationMode.CASH_CONFIRMED);
        p.setVerifiedBy("staff@stargym.local");
        p.setReceiptNo("RCP-20260101-ABC123");
        p.setPaidAt(LocalDateTime.of(2026, 1, 1, 10, 0));

        byte[] pdf = new ReceiptPdfService(null, settings).render(p);
        assertTrue(pdf.length > 500);
        assertEquals("%PDF", new String(pdf, 0, 4, StandardCharsets.US_ASCII));
    }
}
