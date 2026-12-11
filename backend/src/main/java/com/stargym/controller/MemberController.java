package com.stargym.controller;

import com.stargym.dto.CommonDtos.PageResponse;
import com.stargym.dto.MemberDtos.*;
import com.stargym.dto.MembershipDtos.MembershipResponse;
import com.stargym.entity.MemberStatus;
import com.stargym.entity.MembershipStatus;
import com.stargym.service.MemberService;
import com.stargym.service.MembershipService;
import com.stargym.util.PageUtil;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/members")
public class MemberController {
    private static final Set<String> SORTS = Set.of("fullName", "registeredAt", "memberCode", "status");
    private final MemberService service;
    private final MembershipService memberships;

    public MemberController(MemberService service, MembershipService memberships) {
        this.service = service;
        this.memberships = memberships;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MemberResponse register(@Valid @RequestBody MemberRequest r) { return service.register(r); }

    @GetMapping
    public PageResponse<MemberResponse> search(@RequestParam(required = false) String q,
                                               @RequestParam(required = false) MemberStatus status,
                                               @RequestParam(required = false) MembershipStatus membershipStatus,
                                               @RequestParam(defaultValue = "0") int page,
                                               @RequestParam(defaultValue = "10") int size,
                                               @RequestParam(required = false) String sortBy,
                                               @RequestParam(required = false) String dir) {
        return service.search(q, status, membershipStatus, PageUtil.of(page, size, sortBy, dir, SORTS, "registeredAt"));
    }

    @GetMapping("/{id}")
    public MemberResponse get(@PathVariable Long id) { return service.get(id); }

    @PutMapping("/{id}")
    public MemberResponse update(@PathVariable Long id, @Valid @RequestBody MemberRequest r) { return service.update(id, r); }

    /** Owner only: members with history are deactivated, never deleted. */
    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('OWNER')")
    public MemberResponse status(@PathVariable Long id, @Valid @RequestBody StatusRequest r) {
        return service.changeStatus(id, r.status());
    }

    @GetMapping("/{id}/memberships")
    public List<MembershipResponse> history(@PathVariable Long id) { return memberships.historyOf(id); }
}
