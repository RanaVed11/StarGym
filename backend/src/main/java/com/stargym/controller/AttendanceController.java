package com.stargym.controller;

import com.stargym.dto.AttendanceDtos.*;
import com.stargym.service.AttendanceService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/attendance")
public class AttendanceController {
    private final AttendanceService service;

    public AttendanceController(AttendanceService service) { this.service = service; }

    @PostMapping("/check-in")
    @ResponseStatus(HttpStatus.CREATED)
    public AttendanceResponse checkIn(@Valid @RequestBody CheckRequest r) { return service.checkIn(r); }

    @PostMapping("/check-out")
    public AttendanceResponse checkOut(@Valid @RequestBody CheckRequest r) { return service.checkOut(r); }

    @GetMapping("/today")
    public List<AttendanceResponse> today(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return service.byDate(date);
    }

    @GetMapping("/inside")
    public List<AttendanceResponse> inside() { return service.inside(); }

    @GetMapping("/member/{memberId}")
    public List<AttendanceResponse> history(@PathVariable Long memberId) { return service.history(memberId); }
}
