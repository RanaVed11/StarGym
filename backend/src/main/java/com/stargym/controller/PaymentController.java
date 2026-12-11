package com.stargym.controller;

import com.stargym.dto.CommonDtos.PageResponse;
import com.stargym.dto.PaymentDtos.*;
import com.stargym.service.PaymentService;
import com.stargym.util.PageUtil;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Set;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {
    private static final Set<String> SORTS = Set.of("paidAt", "amount");
    private final PaymentService service;

    private final com.stargym.service.ReceiptPdfService pdf;

    public PaymentController(PaymentService service, com.stargym.service.ReceiptPdfService pdf) {
        this.service = service;
        this.pdf = pdf;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PaymentResponse collect(@Valid @RequestBody PaymentRequest r) { return service.collect(r); }

    /** Owner only. */
    @PostMapping("/{id}/refund")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('OWNER')")
    public PaymentResponse refund(@PathVariable Long id, @Valid @RequestBody RefundRequest r) { return service.refund(id, r); }

    @GetMapping
    public PageResponse<PaymentResponse> list(@RequestParam(required = false) Long memberId,
                                              @RequestParam(required = false) Long membershipId,
                                              @RequestParam(defaultValue = "0") int page,
                                              @RequestParam(defaultValue = "10") int size) {
        return service.search(memberId, membershipId, PageUtil.of(page, size, "paidAt", "desc", SORTS, "paidAt"));
    }

    @GetMapping("/{id}/receipt")
    public ReceiptResponse receipt(@PathVariable Long id) { return service.receipt(id); }

    @GetMapping("/{id}/receipt.pdf")
    public org.springframework.http.ResponseEntity<byte[]> receiptPdf(@PathVariable Long id) {
        return org.springframework.http.ResponseEntity.ok()
                .contentType(org.springframework.http.MediaType.APPLICATION_PDF)
                .header("Content-Disposition", "inline; filename=\"StarGym-receipt-" + id + ".pdf\"")
                .body(pdf.forStaff(id));
    }
}
