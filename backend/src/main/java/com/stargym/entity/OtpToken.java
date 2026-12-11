package com.stargym.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** One-time login code. Only a BCrypt hash is stored, never the code itself. */
@Entity
@Table(name = "otp_tokens", indexes = @Index(name = "idx_otp_email", columnList = "email,createdAt"))
@Getter @Setter @NoArgsConstructor
public class OtpToken {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 150)
    private String email;
    @Column(nullable = false)
    private String codeHash;
    @Column(nullable = false)
    private LocalDateTime expiresAt;
    @Column(nullable = false)
    private int attempts = 0;
    @Column(nullable = false)
    private boolean used = false;
    @Column(nullable = false)
    private LocalDateTime createdAt;
}
