package com.stargym.controller;

import com.stargym.dto.CommonDtos.PageResponse;
import com.stargym.dto.MembershipDtos.*;
import com.stargym.entity.MembershipStatus;
import com.stargym.service.MembershipService;
import com.stargym.util.PageUtil;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/memberships")
public class MembershipController {
    private static final Set<String> SORTS = Set.of("endDate", "startDate", "createdAt", "pendingAmount");
    private final MembershipService service;

    public MembershipController(MembershipService service) { this.service = service; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MembershipResponse assign(@Valid @RequestBody AssignRequest r) { return service.assign(r); }

    @PostMapping("/{id}/renew")
    @ResponseStatus(HttpStatus.CREATED)
    public MembershipResponse renew(@PathVariable Long id, @RequestBody(required = false) RenewRequest r) {
        return service.renew(id, r);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('OWNER')")
    public MembershipResponse status(@PathVariable Long id, @Valid @RequestBody StatusRequest r) {
        return service.changeStatus(id, r.status());
    }

    @GetMapping("/expiring")
    public List<MembershipResponse> expiring(@RequestParam(defaultValue = "7") int days) {
        return service.expiring(Math.max(0, Math.min(days, 90)), PageUtil.of(0, 100, "endDate", "asc", SORTS, "endDate"));
    }

    /** Memberships with an unpaid balance (for the payment collection desk). */
    @GetMapping("/pending")
    public List<MembershipResponse> pending() {
        return service.pending(PageUtil.of(0, 100, "pendingAmount", "desc", SORTS, "pendingAmount"));
    }

    @GetMapping
    public PageResponse<MembershipResponse> search(@RequestParam(required = false) MembershipStatus status,
                                                   @RequestParam(required = false) Long memberId,
                                                   @RequestParam(required = false) Boolean pendingOnly,
                                                   @RequestParam(defaultValue = "0") int page,
                                                   @RequestParam(defaultValue = "10") int size,
                                                   @RequestParam(required = false) String sortBy,
                                                   @RequestParam(required = false) String dir) {
        return service.search(status, memberId, pendingOnly, PageUtil.of(page, size, sortBy, dir, SORTS, "createdAt"));
    }

    @GetMapping("/{id}")
    public MembershipResponse get(@PathVariable Long id) { return service.get(id); }
}
