package com.gy.logsnap.security.service;

import com.gy.logsnap.exception.TooManyRequestsException;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory brute-force protection: five failed logins lock the account for fifteen minutes.
 * For multi-instance deployments swap this for a shared store such as Redis.
 */
@Service
public class LoginAttemptService {

    static final int MAX_ATTEMPTS = 5;
    static final Duration LOCK_DURATION = Duration.ofMinutes(15);

    private record Attempt(int failures, Instant lockedUntil) {
    }

    private final ConcurrentHashMap<String, Attempt> attempts = new ConcurrentHashMap<>();
    private final Clock clock;

    public LoginAttemptService(Clock clock) {
        this.clock = clock;
    }

    public void assertNotLocked(String email) {
        Attempt a = attempts.get(key(email));
        if (a != null && a.lockedUntil() != null) {
            if (a.lockedUntil().isAfter(clock.instant())) {
                throw new TooManyRequestsException("Too many failed attempts. Try again in a few minutes.");
            }
            attempts.remove(key(email));
        }
    }

    public void recordFailure(String email) {
        attempts.merge(key(email), new Attempt(1, null), (old, ignored) -> {
            int failures = old.failures() + 1;
            Instant lock = failures >= MAX_ATTEMPTS ? clock.instant().plus(LOCK_DURATION) : null;
            return new Attempt(failures, lock);
        });
    }

    public void recordSuccess(String email) {
        attempts.remove(key(email));
    }

    private static String key(String email) {
        return email == null ? "" : email.trim().toLowerCase();
    }
}
