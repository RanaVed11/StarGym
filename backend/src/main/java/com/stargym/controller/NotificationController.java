package com.stargym.controller;

import com.stargym.dto.CommonDtos.MessageResponse;
import com.stargym.dto.CommonDtos.PageResponse;
import com.stargym.dto.NotificationDtos.*;
import com.stargym.service.NotificationService;
import com.stargym.util.PageUtil;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Set;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
    private static final Set<String> SORTS = Set.of("createdAt");
    private final NotificationService service;

    public NotificationController(NotificationService service) { this.service = service; }

    @GetMapping
    public PageResponse<NotificationResponse> list(@RequestParam(defaultValue = "false") boolean unreadOnly,
                                                   @RequestParam(defaultValue = "0") int page,
                                                   @RequestParam(defaultValue = "20") int size) {
        return service.list(unreadOnly, PageUtil.of(page, size, "createdAt", "desc", SORTS, "createdAt"));
    }

    @GetMapping("/unread-count")
    public UnreadCount unread() { return service.unread(); }

    @PatchMapping("/{id}/read")
    public NotificationResponse read(@PathVariable Long id) { return service.markRead(id); }

    @RequestMapping(value = "/read-all", method = {RequestMethod.POST, RequestMethod.PATCH})
    public MessageResponse readAll() { return new MessageResponse(service.markAllRead() + " notifications marked as read"); }

    /** Owner can trigger the daily job manually (useful for testing and demos). Safe to run repeatedly. */
    @PostMapping("/run-expiry-job")
    @PreAuthorize("hasRole('OWNER')")
    public MessageResponse runJob() {
        int expired = service.expireMemberships();
        int created = service.generateExpiryReminders();
        return new MessageResponse(expired + " memberships expired, " + created + " new reminders created");
    }
}
