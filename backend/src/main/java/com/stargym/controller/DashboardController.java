package com.stargym.controller;

import com.stargym.dto.DashboardDtos.*;
import com.stargym.service.DashboardService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {
    private final DashboardService service;

    public DashboardController(DashboardService service) { this.service = service; }

    @GetMapping("/owner")
    @PreAuthorize("hasRole('OWNER')")
    public OwnerStats owner() { return service.owner(); }

    @GetMapping("/staff")
    public StaffStats staff() { return service.staff(); }
}
