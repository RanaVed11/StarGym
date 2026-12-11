package com.stargym.controller;

import com.stargym.dto.PlanDtos.*;
import com.stargym.service.PlanService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/membership-plans")
public class PlanController {
    private final PlanService service;

    public PlanController(PlanService service) { this.service = service; }

    @GetMapping
    public List<PlanResponse> list(@RequestParam(defaultValue = "true") boolean activeOnly) { return service.list(activeOnly); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('OWNER')")
    public PlanResponse create(@Valid @RequestBody PlanRequest r) { return service.create(r); }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('OWNER')")
    public PlanResponse update(@PathVariable Long id, @Valid @RequestBody PlanRequest r) { return service.update(id, r); }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('OWNER')")
    public PlanResponse active(@PathVariable Long id, @RequestBody ActiveRequest r) { return service.setActive(id, r.active()); }
}
