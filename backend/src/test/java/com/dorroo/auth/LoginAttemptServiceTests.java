package com.dorroo.auth;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;

class LoginAttemptServiceTests {

    private static class MutableClock extends Clock {
        Instant now = Instant.parse("2026-01-01T00:00:00Z");
        @Override public ZoneOffset getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(java.time.ZoneId zone) { return this; }
        @Override public Instant instant() { return now; }
    }

    private final MutableClock clock = new MutableClock();
    private final LoginAttemptService service = new LoginAttemptService(clock);

    @Test
    void locksAfterMaxFailures() {
        for (int i = 0; i < LoginAttemptService.MAX_FAILURES - 1; i++) {
            service.loginFailed("a@b.de");
        }
        assertDoesNotThrow(() -> service.checkAllowed("a@b.de"));
        service.loginFailed("a@b.de");
        TooManyLoginAttemptsException e =
                assertThrows(TooManyLoginAttemptsException.class, () -> service.checkAllowed("a@b.de"));
        assertTrue(e.getRetryAfterSeconds() > 0);
        assertDoesNotThrow(() -> service.checkAllowed("other@b.de"));
    }

    @Test
    void unlocksAfterLockDuration() {
        for (int i = 0; i < LoginAttemptService.MAX_FAILURES; i++) {
            service.loginFailed("a@b.de");
        }
        clock.now = clock.now.plus(LoginAttemptService.LOCK_DURATION).plusSeconds(1);
        assertDoesNotThrow(() -> service.checkAllowed("a@b.de"));
    }

    @Test
    void failuresOutsideWindowDoNotAccumulate() {
        for (int i = 0; i < LoginAttemptService.MAX_FAILURES - 1; i++) {
            service.loginFailed("a@b.de");
        }
        clock.now = clock.now.plus(LoginAttemptService.WINDOW).plus(Duration.ofSeconds(1));
        service.loginFailed("a@b.de");
        assertDoesNotThrow(() -> service.checkAllowed("a@b.de"));
    }

    @Test
    void successResetsFailures() {
        for (int i = 0; i < LoginAttemptService.MAX_FAILURES - 1; i++) {
            service.loginFailed("a@b.de");
        }
        service.loginSucceeded("a@b.de");
        service.loginFailed("a@b.de");
        assertDoesNotThrow(() -> service.checkAllowed("a@b.de"));
    }
}
