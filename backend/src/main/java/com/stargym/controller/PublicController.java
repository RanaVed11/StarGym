package com.stargym.controller;

import com.stargym.dto.AuthDtos.*;
import com.stargym.dto.PlanDtos.PlanResponse;
import com.stargym.dto.PublicDtos.*;
import com.stargym.service.PlanService;
import com.stargym.service.PublicService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** No login needed. Only harmless, public information plus the registration steps. */
@RestController
@RequestMapping("/api/public")
public class PublicController {
    private final PublicService service;
    private final PlanService plans;

    public PublicController(PublicService service, PlanService plans) {
        this.service = service;
        this.plans = plans;
    }

    @GetMapping("/gym")
    public GymInfo gym() { return service.gym(); }

    @GetMapping("/plans")
    public List<PlanResponse> plans() { return plans.list(true); }

    @PostMapping("/register/start")
    public OtpSentResponse start(@Valid @RequestBody RegisterRequest r) { return service.startRegistration(r); }

    @PostMapping("/register/verify")
    public LoginResponse verify(@Valid @RequestBody OtpVerifyRequest r) { return service.completeRegistration(r); }
}
