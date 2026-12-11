package com.stargym.service;

import com.stargym.dto.AuthDtos.*;
import com.stargym.entity.OtpToken;
import com.stargym.entity.User;
import com.stargym.exception.BusinessException;
import com.stargym.repository.OtpTokenRepository;
import com.stargym.repository.UserRepository;
import com.stargym.security.JwtService;
import com.stargym.security.OtpSender;
import com.stargym.util.DateUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;

/**
 * Passwordless sign-in for owner, staff and members: email + 6-digit one-time code.
 * Code valid 5 minutes, 5 wrong tries, at most 3 codes per 10 minutes. Only a BCrypt hash of the code is stored.
 */
@Service
public class OtpService {
    private static final Logger log = LoggerFactory.getLogger(OtpService.class);
    static final int MAX_ATTEMPTS = 5;
    static final int MAX_CODES_PER_10_MIN = 3;
    static final String GENERIC = "If this email is registered, a verification code has been sent.";

    private final OtpTokenRepository tokens;
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final OtpSender sender;
    private final AuditService audit;
    private final boolean devEcho;
    private final SecureRandom random = new SecureRandom();

    public OtpService(OtpTokenRepository tokens, UserRepository users, PasswordEncoder encoder, JwtService jwt,
                      OtpSender sender, AuditService audit, @Value("${app.otp.dev-echo:false}") boolean devEcho) {
        this.tokens = tokens;
        this.users = users;
        this.encoder = encoder;
        this.jwt = jwt;
        this.sender = sender;
        this.audit = audit;
        this.devEcho = devEcho;
    }

    public static String normalize(String email) { return email == null ? "" : email.trim().toLowerCase(); }

    public String newCode() { return String.format("%06d", random.nextInt(1_000_000)); }

    @Transactional
    public OtpSentResponse request(String rawEmail) {
        String email = normalize(rawEmail);
        // Same answer whether or not the email exists, so nobody can probe which emails are registered.
        User u = users.findByUsernameIgnoreCase(email).filter(User::isActive).orElse(null);
        if (u == null) return new OtpSentResponse(GENERIC, null);
        LocalDateTime now = DateUtil.now();
        if (tokens.countByEmailAndCreatedAtAfter(email, now.minusMinutes(10)) >= MAX_CODES_PER_10_MIN) {
            throw new BusinessException(HttpStatus.TOO_MANY_REQUESTS, "Too many codes requested. Try again in a few minutes.");
        }
        String code = newCode();
        OtpToken t = new OtpToken();
        t.setEmail(email);
        t.setCodeHash(encoder.encode(code));
        t.setCreatedAt(now);
        t.setExpiresAt(now.plusMinutes(5));
        tokens.save(t);
        try {
            sender.send(email, code);
        } catch (Exception e) {
            log.error("Could not send sign-in code email: {}", e.getMessage());
            throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "Could not send the email right now. Try again shortly.");
        }
        return new OtpSentResponse(GENERIC, devEcho ? code : null);
    }

    @Transactional(noRollbackFor = BusinessException.class)
    public LoginResponse verify(OtpVerifyRequest r) {
        String email = normalize(r.email());
        OtpToken t = tokens.findFirstByEmailAndUsedFalseOrderByIdDesc(email).orElse(null);
        if (t == null || t.getExpiresAt().isBefore(DateUtil.now()) || t.getAttempts() >= MAX_ATTEMPTS) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "Invalid or expired code. Request a new one.");
        }
        if (!encoder.matches(r.code(), t.getCodeHash())) {
            t.setAttempts(t.getAttempts() + 1);
            tokens.save(t);
            audit.logLogin("OTP_FAILED", email, null, null);
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "Invalid or expired code. Request a new one.");
        }
        t.setUsed(true);
        tokens.save(t);
        User u = users.findByUsernameIgnoreCase(email).filter(User::isActive)
                .orElseThrow(() -> new BusinessException(HttpStatus.UNAUTHORIZED, "Account is disabled. Contact the gym."));
        audit.logLogin("LOGIN_SUCCESS", u.getUsername(), u.getRole().name(), u.getId());
        return toLogin(u);
    }

    public LoginResponse toLogin(User u) {
        return new LoginResponse(jwt.generate(u), "Bearer", jwt.expiresInSeconds(), u.getUsername(), u.getFullName(), u.getRole());
    }
}
