package com.dorroo.common;

/** Fachlich ungültige Anfrage; die Nachricht wird dem Client gezeigt (400). */
public class InvalidRequestException extends RuntimeException {
    public InvalidRequestException(String message) {
        super(message);
    }
}
