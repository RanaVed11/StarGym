package com.stargym.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Insert-only. Never stores passwords, tokens or payment secrets. */
@Entity
@Table(name = "audit_logs", indexes = {@Index(name = "idx_audit_created", columnList = "createdAt")})
@Getter @Setter @NoArgsConstructor
public class AuditLog {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long userId;
    @Column(length = 60)
    private String username;
    @Column(length = 20)
    private String role;
    @Column(nullable = false, length = 60)
    private String action;
    @Column(length = 40)
    private String entity;
    @Column(length = 40)
    private String entityId;
    @Column(length = 500)
    private String details;
    @Column(length = 64)
    private String ipAddress;
    @Column(nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() { if (createdAt == null) createdAt = LocalDateTime.now(java.time.ZoneId.of("Asia/Kolkata")); }
}
