package com.stargym.controller;

import com.stargym.dto.CommonDtos.PageResponse;
import com.stargym.dto.DashboardDtos.AuditResponse;
import com.stargym.repository.AuditLogRepository;
import com.stargym.util.PageUtil;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.Set;

@RestController
@RequestMapping("/api/audit-logs")
@PreAuthorize("hasRole('OWNER')")
public class AuditController {
    private static final Set<String> SORTS = Set.of("createdAt");
    private final AuditLogRepository repo;

    public AuditController(AuditLogRepository repo) { this.repo = repo; }

    @GetMapping
    @Transactional(readOnly = true)
    public PageResponse<AuditResponse> list(@RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "20") int size) {
        return PageResponse.of(repo.findAll(PageUtil.of(page, size, "createdAt", "desc", SORTS, "createdAt")), AuditResponse::from);
    }
}
