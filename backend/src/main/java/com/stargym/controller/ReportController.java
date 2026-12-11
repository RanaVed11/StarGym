package com.stargym.controller;

import com.stargym.dto.ReportDtos.*;
import com.stargym.service.ReportService;
import com.stargym.util.DateUtil;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/reports")
@PreAuthorize("hasRole('OWNER')")
public class ReportController {
    private final ReportService service;

    public ReportController(ReportService service) { this.service = service; }

    @GetMapping("/monthly-revenue")
    public List<MonthlyFinance> monthly(@RequestParam(defaultValue = "6") int months) { return service.monthlyFinance(months); }

    @GetMapping("/payment-methods")
    public List<LabelAmount> methods(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                     @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        LocalDate t = to == null ? DateUtil.today() : to;
        LocalDate f = from == null ? t.withDayOfMonth(1) : from;
        return service.paymentMethods(f, t);
    }

    @GetMapping("/summary")
    public Summary summary(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        LocalDate t = to == null ? DateUtil.today() : to;
        LocalDate f = from == null ? t.withDayOfMonth(1) : from;
        return service.summary(f, t);
    }

    @GetMapping("/plan-distribution")
    public List<LabelCount> plans() { return service.planDistribution(); }

    @GetMapping("/attendance-trend")
    public List<DailyCount> attendance(@RequestParam(defaultValue = "14") int days) { return service.attendanceTrend(days); }

    @GetMapping({"/payments/export", "/export/payments.csv"})
    public ResponseEntity<byte[]> export(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        LocalDate t = to == null ? DateUtil.today() : to;
        LocalDate f = from == null ? t.withDayOfMonth(1) : from;
        byte[] body = service.paymentsCsv(f, t).getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"payments-" + f + "-to-" + t + ".csv\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(body);
    }
}
