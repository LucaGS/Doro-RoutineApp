package com.dorroo.auth;

import lombok.Getter;

@Getter
public class TooManyLoginAttemptsException extends RuntimeException {
    private final long retryAfterSeconds;

    public TooManyLoginAttemptsException(long retryAfterSeconds) {
        super("Zu viele fehlgeschlagene Anmeldeversuche");
        this.retryAfterSeconds = retryAfterSeconds;
    }
}
