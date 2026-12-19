package com.dorroo.auth;

import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Sperrt eine E-Mail-Adresse nach zu vielen fehlgeschlagenen Logins vorübergehend.
 * Schutz gegen Brute-Force auf einzelne Konten. Der Zustand liegt im Speicher und
 * gilt pro Instanz; bei mehreren Instanzen wäre ein gemeinsamer Speicher (z. B. Redis) nötig.
 */
@Service
public class LoginAttemptService {
    static final int MAX_FAILURES = 5;
    static final Duration WINDOW = Duration.ofMinutes(15);
    static final Duration LOCK_DURATION = Duration.ofMinutes(15);
    private static final int MAX_TRACKED_KEYS = 100_000;

    private final Clock clock;
    private final ConcurrentHashMap<String, Attempts> attempts = new ConcurrentHashMap<>();

    public LoginAttemptService() {
        this(Clock.systemUTC());
    }

    LoginAttemptService(Clock clock) {
        this.clock = clock;
    }

    /** Wirft eine Exception, wenn die E-Mail gerade gesperrt ist. */
    public void checkAllowed(String email) {
        Attempts a = attempts.get(email);
        if (a == null) {
            return;
        }
        Instant now = clock.instant();
        synchronized (a) {
            if (a.lockedUntil != null && now.isBefore(a.lockedUntil)) {
                long seconds = Math.max(1, Duration.between(now, a.lockedUntil).toSeconds());
                throw new TooManyLoginAttemptsException(seconds);
            }
        }
    }

    public void loginFailed(String email) {
        Instant now = clock.instant();
        if (attempts.size() > MAX_TRACKED_KEYS) {
            cleanup(now);
        }
        Attempts a = attempts.computeIfAbsent(email, k -> new Attempts());
        synchronized (a) {
            if (a.windowStart == null || now.isAfter(a.windowStart.plus(WINDOW))) {
                a.windowStart = now;
                a.failures = 0;
            }
            a.failures++;
            if (a.failures >= MAX_FAILURES) {
                a.lockedUntil = now.plus(LOCK_DURATION);
                a.failures = 0;
                a.windowStart = null;
            }
        }
    }

    public void loginSucceeded(String email) {
        attempts.remove(email);
    }

    private void cleanup(Instant now) {
        attempts.entrySet().removeIf(e -> {
            Attempts a = e.getValue();
            synchronized (a) {
                boolean lockOver = a.lockedUntil == null || now.isAfter(a.lockedUntil);
                boolean windowOver = a.windowStart == null || now.isAfter(a.windowStart.plus(WINDOW));
                return lockOver && windowOver;
            }
        });
    }

    private static final class Attempts {
        private Instant windowStart;
        private int failures;
        private Instant lockedUntil;
    }
}
