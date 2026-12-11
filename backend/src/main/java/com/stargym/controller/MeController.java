package com.stargym.controller;

import com.stargym.dto.CommonDtos.MessageResponse;
import com.stargym.dto.CommonDtos.PageResponse;
import com.stargym.dto.MeDtos.*;
import com.stargym.dto.MembershipDtos.MembershipResponse;
import com.stargym.dto.NotificationDtos.*;
import com.stargym.service.GatewayService;
import com.stargym.service.MeService;
import com.stargym.service.NotificationService;
import com.stargym.service.SettingsService;
import com.stargym.util.PageUtil;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Set;

/** Member-only API. SecurityConfig and @PreAuthorize both require ROLE_MEMBER; every query uses the id from the JWT. */
@RestController
@RequestMapping("/api/me")
@PreAuthorize("hasRole('MEMBER')")
public class MeController {
    private static final Set<String> SORTS = Set.of("createdAt");
    private final MeService service;
    private final NotificationService notifications;
    private final SettingsService settings;

    public MeController(MeService service, NotificationService notifications, SettingsService settings) {
        this.service = service;
        this.notifications = notifications;
        this.settings = settings;
    }

    @GetMapping("/dashboard")
    public MeDashboard dashboard() { return service.dashboard(); }

    @PutMapping("/profile")
    public MeProfile profile(@Valid @RequestBody ProfileUpdate r) { return service.updateProfile(r); }

    @PostMapping("/memberships")
    @ResponseStatus(HttpStatus.CREATED)
    public MembershipResponse choose(@Valid @RequestBody PlanChoice r) { return service.chooseMembership(r); }

    @PostMapping("/memberships/{id}/renew")
    @ResponseStatus(HttpStatus.CREATED)
    public MembershipResponse renew(@PathVariable Long id, @RequestBody(required = false) RenewChoice r) { return service.renew(id, r); }

    @PostMapping("/memberships/{id}/gateway-order")
    public GatewayService.OrderResponse order(@PathVariable Long id) { return service.createGatewayOrder(id); }

    @PostMapping("/trainer-request")
    public MessageResponse trainer() {
        service.requestTrainer();
        return new MessageResponse("Request sent. The gym will assign a trainer.");
    }

    @GetMapping("/qr")
    public ResponseEntity<byte[]> qr() {
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(settings.qrContentType()))
                .cacheControl(CacheControl.noStore()).body(settings.qrBytes());
    }

    @GetMapping("/payments/{id}/receipt.pdf")
    public ResponseEntity<byte[]> receipt(@PathVariable Long id) {
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
                .header("Content-Disposition", "inline; filename=\"StarGym-receipt-" + id + ".pdf\"")
                .body(service.receiptPdf(id));
    }

    @GetMapping("/notifications")
    public PageResponse<NotificationResponse> notifications(@RequestParam(defaultValue = "0") int page,
                                                            @RequestParam(defaultValue = "20") int size) {
        return notifications.listForMember(service.me().getId(), PageUtil.of(page, size, "createdAt", "desc", SORTS, "createdAt"));
    }

    @PatchMapping("/notifications/{id}/read")
    public NotificationResponse read(@PathVariable Long id) { return notifications.markReadForMember(id, service.me().getId()); }
}
