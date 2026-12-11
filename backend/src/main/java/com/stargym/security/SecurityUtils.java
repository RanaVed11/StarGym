package com.stargym.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtils {
    private SecurityUtils() {}

    public static AuthUser currentUser() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        if (a != null && a.getPrincipal() instanceof AuthUser u) return u;
        return null;
    }

    public static String currentUsername() {
        AuthUser u = currentUser();
        return u == null ? "system" : u.username();
    }

    public static boolean isOwner() {
        AuthUser u = currentUser();
        return u != null && u.role() == com.stargym.entity.Role.OWNER;
    }
}
