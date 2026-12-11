package com.stargym.controller;

import com.stargym.dto.CommonDtos.MessageResponse;
import com.stargym.dto.CommonDtos.PageResponse;
import com.stargym.dto.TrainerDtos.*;
import com.stargym.service.TrainerService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class TrainerController {
    private final TrainerService service;

    public TrainerController(TrainerService service) { this.service = service; }

    /** Owner + staff can read (staff need it to assist with assignments). */
    @GetMapping("/api/trainers")
    public List<TrainerResponse> list() { return service.list(); }

    @PostMapping("/api/trainers")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('OWNER')")
    public TrainerResponse create(@Valid @RequestBody TrainerRequest r) { return service.create(r); }

    @PutMapping("/api/trainers/{id}")
    @PreAuthorize("hasRole('OWNER')")
    public TrainerResponse update(@PathVariable Long id, @Valid @RequestBody TrainerRequest r) { return service.update(id, r); }

    @PatchMapping("/api/trainers/{id}/status")
    @PreAuthorize("hasRole('OWNER')")
    public TrainerResponse status(@PathVariable Long id, @RequestBody ActiveRequest r) { return service.setActive(id, r.active()); }

    @GetMapping("/api/trainers/requests")
    public PageResponse<TrainerRequestItem> requests(@RequestParam(defaultValue = "0") int page,
                                                     @RequestParam(defaultValue = "20") int size) {
        return service.requests(page, size);
    }

    /** Owner, or staff when the owner allowed it (checked in the service). */
    @PostMapping("/api/members/{memberId}/trainer")
    public MessageResponse assign(@PathVariable Long memberId, @Valid @RequestBody AssignRequest r) {
        service.assign(memberId, r.trainerId());
        return new MessageResponse("Trainer assigned");
    }
}
