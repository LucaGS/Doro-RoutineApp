package com.goaps.auth;

public class EmailAlreadyRegisteredException extends RuntimeException {
    public EmailAlreadyRegisteredException() {
        super("E-Mail ist bereits registriert");
    }
}
