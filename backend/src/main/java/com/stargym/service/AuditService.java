package com.stargym.service;

import com.stargym.entity.AuditLog;
import com.stargym.repository.AuditLogRepository;
import com.stargym.security.AuthUser;
import com.stargym.security.SecurityUtils;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/** Writes who-did-what records. Never pass passwords, tokens or payment secrets as details. */
@Service
public class AuditService {
    private final AuditLogRepository repo;

    public AuditService(AuditLogRepository repo) { this.repo = repo; }

    @Transactional
    public void log(String action, String entity, Object entityId, String details) {
        AuthUser u = SecurityUtils.currentUser();
        AuditLog a = new AuditLog();
        a.setUserId(u == null ? null : u.id());
        a.setUsername(u == null ? "system" : u.username());
        a.setRole(u == null ? "SYSTEM" : u.role().name());
        a.setAction(action);
        a.setEntity(entity);
        a.setEntityId(entityId == null ? null : String.valueOf(entityId));
        a.setDetails(details != null && details.length() > 500 ? details.substring(0, 500) : details);
        a.setIpAddress(currentIp());
        repo.save(a);
    }

    /** Login attempts happen before authentication, so the username is passed explicitly. */
    @Transactional
    public void logLogin(String action, String username, String role, Long userId) {
        AuditLog a = new AuditLog();
        a.setUserId(userId);
        a.setUsername(username == null ? "unknown" : (username.length() > 50 ? username.substring(0, 50) : username));
        a.setRole(role);
        a.setAction(action);
        a.setEntity("User");
        a.setEntityId(userId == null ? null : String.valueOf(userId));
        a.setIpAddress(currentIp());
        repo.save(a);
    }

    public String currentIp() {
        var attrs = RequestContextHolder.getRequestAttributes();
        if (attrs instanceof ServletRequestAttributes sra) {
            HttpServletRequest req = sra.getRequest();
            return req.getRemoteAddr(); // behind a proxy, configure forwarded headers properly instead of trusting X-Forwarded-For here
        }
        return null;
    }
}
