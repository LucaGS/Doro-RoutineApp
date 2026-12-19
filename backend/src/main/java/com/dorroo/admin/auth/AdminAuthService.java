package com.dorroo.admin.auth;

import com.dorroo.auth.LoginAttemptService;
import com.dorroo.security.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Locale;

/**
 * Anmeldung am Admin-Dashboard. Es gibt genau einen Admin: E-Mail aus ADMIN_EMAIL
 * (Standard luca.stieme@outlook.de), Passwort aus der Umgebungsvariable ADMIN_PASSWORD.
 * Der Admin ist kein App-Konto, sein Token gilt nur für /api/v1/admin/**.
 * Ohne ADMIN_PASSWORD ist die Admin-Anmeldung gesperrt.
 */
@Service
public class AdminAuthService {
    public static final String AUTHORITY = "SCOPE_admin_dashboard";
    static final Duration TOKEN_VALIDITY = Duration.ofHours(12);

    private final String adminEmail;
    private final String adminPassword;
    private final String jwtSecret;
    private final JwtService jwtService;
    private final LoginAttemptService loginAttemptService;

    public AdminAuthService(@Value("${admin.email:luca.stieme@outlook.de}") String adminEmail,
                            @Value("${admin.password:}") String adminPassword,
                            @Value("${jwt.secret-key}") String jwtSecret,
                            JwtService jwtService,
                            LoginAttemptService loginAttemptService) {
        this.adminEmail = adminEmail.trim().toLowerCase(Locale.ROOT);
        this.adminPassword = adminPassword == null ? "" : adminPassword;
        this.jwtSecret = jwtSecret;
        this.jwtService = jwtService;
        this.loginAttemptService = loginAttemptService;
    }

    public record LoginResult(String token, String email, Instant expiresAt) {
    }

    public LoginResult login(String email, String password) {
        String normalized = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        String attemptKey = "admin:" + normalized;
        loginAttemptService.checkAllowed(attemptKey);
        boolean ok = !adminPassword.isEmpty()
                & constantTimeEquals(normalized, adminEmail)
                & constantTimeEquals(password == null ? "" : password, adminPassword);
        if (!ok) {
            loginAttemptService.loginFailed(attemptKey);
            throw new BadCredentialsException("Ungültige Anmeldedaten");
        }
        loginAttemptService.loginSucceeded(attemptKey);
        String token = jwtService.generateAdminToken(adminEmail, fingerprint(), TOKEN_VALIDITY);
        return new LoginResult(token, adminEmail, Instant.now().plus(TOKEN_VALIDITY));
    }

    public String adminEmail() {
        return adminEmail;
    }

    /** True, wenn der Token mit dem aktuellen ADMIN_PASSWORD ausgestellt wurde. */
    public boolean isCurrentFingerprint(String fingerprint) {
        return !adminPassword.isEmpty() && fingerprint != null && constantTimeEquals(fingerprint, fingerprint());
    }

    private String fingerprint() {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest((jwtSecret + "\u0000" + adminEmail + "\u0000" + adminPassword)
                    .getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash, 0, 16);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static boolean constantTimeEquals(String a, String b) {
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }
}
