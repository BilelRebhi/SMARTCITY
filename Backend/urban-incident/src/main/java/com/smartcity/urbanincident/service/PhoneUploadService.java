package com.smartcity.urbanincident.service;

import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Temporary phone-photo upload sessions behind the QR code of the citizen
 * report wizard. A session lives 5 minutes, is single-draft bound by its
 * unguessable token, and then expires so nobody else can reuse the link.
 */
@Service
public class PhoneUploadService {

    public static final Duration TTL = Duration.ofMinutes(5);

    static final class Session {
        final Instant expiresAt;
        volatile String photoUrl;

        Session(Instant expiresAt) {
            this.expiresAt = expiresAt;
        }
    }

    private final Map<String, Session> sessions = new ConcurrentHashMap<>();

    public String createSession() {
        purgeExpired();
        String token = UUID.randomUUID().toString();
        sessions.put(token, new Session(Instant.now().plus(TTL)));
        return token;
    }

    public Session getValid(String token) {
        if (token == null) return null;
        Session session = sessions.get(token);
        if (session == null) return null;
        if (Instant.now().isAfter(session.expiresAt)) {
            sessions.remove(token);
            return null;
        }
        return session;
    }

    public boolean complete(String token, String photoUrl) {
        Session session = getValid(token);
        if (session == null) return false;
        session.photoUrl = photoUrl;
        return true;
    }

    public String statusOf(String token) {
        Session session = getValid(token);
        if (session == null) return "EXPIRED";
        return session.photoUrl != null ? "DONE" : "PENDING";
    }

    public String photoUrlOf(String token) {
        Session session = getValid(token);
        return session == null ? null : session.photoUrl;
    }

    private void purgeExpired() {
        Instant now = Instant.now();
        sessions.entrySet().removeIf(e -> now.isAfter(e.getValue().expiresAt));
    }
}
