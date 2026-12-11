package com.stargym.security;

import com.stargym.entity.Role;

/** The logged-in user as seen by the rest of the app (stored in the SecurityContext). */
public record AuthUser(Long id, String username, Role role) {}
