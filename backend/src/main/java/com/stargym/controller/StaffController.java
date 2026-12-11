package com.stargym.controller;

import com.stargym.dto.StaffDtos.*;
import com.stargym.service.StaffService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/staff")
@PreAuthorize("hasRole('OWNER')")
public class StaffController {
    private final StaffService service;

    public StaffController(StaffService service) { this.service = service; }

    @GetMapping
    public List<StaffResponse> list() { return service.list(); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StaffResponse create(@Valid @RequestBody StaffRequest r) { return service.create(r); }

    @PutMapping("/{id}")
    public StaffResponse update(@PathVariable Long id, @Valid @RequestBody StaffRequest r) { return service.update(id, r); }

    @PatchMapping("/{id}/status")
    public StaffResponse active(@PathVariable Long id, @RequestBody ActiveRequest r) { return service.setActive(id, r.active()); }
}
