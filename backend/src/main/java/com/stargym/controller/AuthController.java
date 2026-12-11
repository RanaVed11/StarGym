package com.stargym.controller;

import com.stargym.dto.AuthDtos.*;
import com.stargym.entity.User;
import com.stargym.exception.NotFoundException;
import com.stargym.repository.UserRepository;
import com.stargym.security.SecurityUtils;
import com.stargym.service.OtpService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final OtpService otp;
    private final UserRepository users;

    public AuthController(OtpService otp, UserRepository users) {
        this.otp = otp;
        this.users = users;
    }

    /** Step 1: ask for a code. Always answers the same way, whether or not the email is registered. */
    @PostMapping("/otp/request")
    public OtpSentResponse request(@Valid @RequestBody OtpRequest r) { return otp.request(r.email()); }

    /** Step 2: exchange email + code for a JWT. */
    @PostMapping("/otp/verify")
    public LoginResponse verify(@Valid @RequestBody OtpVerifyRequest r) { return otp.verify(r); }

    @GetMapping("/me")
    public UserInfo me() {
        User u = users.findById(SecurityUtils.currentUser().id()).orElseThrow(() -> new NotFoundException("User not found"));
        return new UserInfo(u.getId(), u.getUsername(), u.getFullName(), u.getRole());
    }
}
