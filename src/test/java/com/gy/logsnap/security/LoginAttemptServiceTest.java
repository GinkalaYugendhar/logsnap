package com.gy.logsnap.security.service;

import com.gy.logsnap.exception.TooManyRequestsException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LoginAttemptServiceTest {

    /** Clock whose time the test can advance. */
    private static final class MutableClock extends Clock {
        private final AtomicReference<Instant> now = new AtomicReference<>(Instant.parse("2026-11-06T04:00:00Z"));

        void advance(Duration d) {
            now.updateAndGet(i -> i.plus(d));
        }

        @Override
        public java.time.ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now.get();
        }
    }

    @Test
    @DisplayName("locks the account after five consecutive failures")
    void locksAfterFiveFailures() {
        LoginAttemptService service = new LoginAttemptService(new MutableClock());
        for (int i = 0; i < 4; i++) {
            service.recordFailure("a@b.com");
        }
        assertThatCode(() -> service.assertNotLocked("a@b.com")).doesNotThrowAnyException();

        service.recordFailure("a@b.com");
        assertThatThrownBy(() -> service.assertNotLocked("a@b.com")).isInstanceOf(TooManyRequestsException.class);
    }

    @Test
    @DisplayName("email matching ignores case and whitespace")
    void normalisesEmail() {
        LoginAttemptService service = new LoginAttemptService(new MutableClock());
        for (int i = 0; i < 5; i++) {
            service.recordFailure("  A@B.com ");
        }
        assertThatThrownBy(() -> service.assertNotLocked("a@b.com")).isInstanceOf(TooManyRequestsException.class);
    }

    @Test
    @DisplayName("the lock expires after fifteen minutes")
    void lockExpires() {
        MutableClock clock = new MutableClock();
        LoginAttemptService service = new LoginAttemptService(clock);
        for (int i = 0; i < 5; i++) {
            service.recordFailure("a@b.com");
        }
        clock.advance(Duration.ofMinutes(14));
        assertThatThrownBy(() -> service.assertNotLocked("a@b.com")).isInstanceOf(TooManyRequestsException.class);

        clock.advance(Duration.ofMinutes(2));
        assertThatCode(() -> service.assertNotLocked("a@b.com")).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("a successful login resets the failure counter")
    void successResets() {
        LoginAttemptService service = new LoginAttemptService(new MutableClock());
        for (int i = 0; i < 4; i++) {
            service.recordFailure("a@b.com");
        }
        service.recordSuccess("a@b.com");
        service.recordFailure("a@b.com");

        assertThatCode(() -> service.assertNotLocked("a@b.com")).doesNotThrowAnyException();
    }
}
