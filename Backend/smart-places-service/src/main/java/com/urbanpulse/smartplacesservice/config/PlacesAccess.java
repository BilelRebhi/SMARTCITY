package com.urbanpulse.smartplacesservice.config;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

public final class PlacesAccess {
    public static final String STAFF = "hasAnyRole('ADMIN','MUNICIPAL_AGENT')";
    public static final String MEMBER = "hasAnyRole('ADMIN','MUNICIPAL_AGENT','CITIZEN')";

    private PlacesAccess() {}

    private static JwtAuthenticationToken current() {
        if (SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken jwt
                && jwt.isAuthenticated() && jwt.getToken().getSubject() != null) {
            return jwt;
        }
        throw new AccessDeniedException("Authenticated user required");
    }

    public static boolean staff() {
        return current().getAuthorities().stream().anyMatch(a ->
                "ROLE_ADMIN".equals(a.getAuthority()) || "ROLE_MUNICIPAL_AGENT".equals(a.getAuthority()));
    }

    // Older clients can still send their own ID, but the JWT is the source of truth.
    public static String creator(String supplied) {
        String subject = current().getToken().getSubject();
        if (supplied != null && !subject.equals(supplied)) {
            throw new AccessDeniedException("Citizen ID does not match the authenticated user");
        }
        return subject;
    }

    public static void requireOwnerOrStaff(String owner) {
        if (!staff() && !current().getToken().getSubject().equals(owner)) {
            throw new AccessDeniedException("Access to another citizen's record is forbidden");
        }
    }
}
