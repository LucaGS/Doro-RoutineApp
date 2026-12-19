package com.dorroo.security;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTests {

    private JwtService withSecret(String secret) {
        JwtService service = new JwtService();
        ReflectionTestUtils.setField(service, "secretKey", secret);
        return service;
    }

    @Test
    void rejectsMissingSecret() {
        assertThrows(IllegalStateException.class, () -> withSecret("").initSigningKey());
    }

    @Test
    void rejectsShortSecret() {
        String shortKey = Base64.getEncoder().encodeToString(new byte[16]);
        assertThrows(IllegalStateException.class, () -> withSecret(shortKey).initSigningKey());
    }

    @Test
    void rejectsNonBase64Secret() {
        assertThrows(IllegalStateException.class, () -> withSecret("kein base64 !!! ###").initSigningKey());
    }

    @Test
    void acceptsLongBase64Secret() {
        String key = Base64.getEncoder().encodeToString(new byte[64]);
        assertDoesNotThrow(() -> withSecret(key).initSigningKey());
    }
}
