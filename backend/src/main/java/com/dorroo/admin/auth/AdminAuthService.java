package com.dorroo.admin.auth;

import com.dorroo.auth.LoginAttemptService;
import com.dorroo.security.JwtService;
import com.dorroo.user.Role;
import com.dorroo.user.User;
import com.dorroo.user.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Anmeldung am Admin-Dashboard mit einem normalen App-Konto, das die Rolle ADMIN hat.
 * Die Konten aus ADMIN_EMAILS (Standard luca.stieme@outlook.de) bekommen die Rolle
 * automatisch: beim Start und bei ihrer ersten Dashboard-Anmeldung. Weitere Admins
 * vergibt man im Dashboard. Der Admin-Token gilt nur für /api/v1/admin/** und wird
 * ungültig, sobald das Konto die Rolle verliert, gesperrt oder überall abgemeldet wird.
 */
@Slf4j
@Service
public class AdminAuthService {
    public static final String AUTHORITY = "SCOPE_admin_dashboard";
    static final Duration TOKEN_VALIDITY = Duration.ofHours(12);

    private final Set<String> bootstrapEmails;
    private final JwtService jwtService;
    private final LoginAttemptService loginAttemptService;
    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;

    public AdminAuthService(@Value("${admin.bootstrap-emails:luca.stieme@outlook.de}") String bootstrapEmails,
                            JwtService jwtService,
                            LoginAttemptService loginAttemptService,
                            AuthenticationManager authenticationManager,
                            UserRepository userRepository) {
        this.bootstrapEmails = Arrays.stream(bootstrapEmails.split(","))
                .map(AdminAuthService::normalize).filter(e -> !e.isEmpty()).collect(Collectors.toSet());
        this.jwtService = jwtService;
        this.loginAttemptService = loginAttemptService;
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
    }

    public record LoginResult(String token, String email, Instant expiresAt) {
    }

    /** Das angemeldete Admin-Konto, als Principal im SecurityContext. */
    public record AdminPrincipal(Integer userId, String email) {
    }

    static String normalize(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void promoteBootstrapAdmins() {
        for (String email : bootstrapEmails) {
            userRepository.findByEmail(email).ifPresentOrElse(user -> {
                if (user.getRole() != Role.ADMIN) {
                    user.setRole(Role.ADMIN);
                    userRepository.save(user);
                    log.info("Admin-Rolle vergeben an Benutzer {}", user.getId());
                }
            }, () -> log.info("Admin-Konto aus ADMIN_EMAILS ist noch nicht registriert"));
        }
    }

    @Transactional
    public LoginResult login(String rawEmail, String password) {
        String email = normalize(rawEmail);
        String attemptKey = "admin:" + email;
        loginAttemptService.checkAllowed(attemptKey);
        try {
            authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(email, password));
        } catch (AuthenticationException e) {
            loginAttemptService.loginFailed(attemptKey);
            throw new BadCredentialsException("Ungültige Anmeldedaten");
        }
        User user = userRepository.findByEmail(email).orElseThrow(() -> new BadCredentialsException("Ungültige Anmeldedaten"));
        if (user.getRole() != Role.ADMIN && bootstrapEmails.contains(email)) {
            user.setRole(Role.ADMIN);
            userRepository.save(user);
        }
        if (user.getRole() != Role.ADMIN) {
            // Passwort stimmt, aber kein Admin: gleiche Antwort wie bei falschem Passwort
            loginAttemptService.loginFailed(attemptKey);
            throw new BadCredentialsException("Ungültige Anmeldedaten");
        }
        loginAttemptService.loginSucceeded(attemptKey);
        String token = jwtService.generateAdminToken(user, TOKEN_VALIDITY);
        return new LoginResult(token, user.getEmail(), Instant.now().plus(TOKEN_VALIDITY));
    }
}
