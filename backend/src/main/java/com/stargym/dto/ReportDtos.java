package com.stargym.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public final class ReportDtos {
    private ReportDtos() {}

    public record MonthlyFinance(String month, BigDecimal revenue, BigDecimal expenses, BigDecimal profit) {}

    public record LabelAmount(String method, BigDecimal total) {}

    public record LabelCount(String plan, long count) {}
    public record Summary(BigDecimal revenue, BigDecimal expenses, BigDecimal netProfit) {}

    public record DailyCount(LocalDate date, long count) {}
}
