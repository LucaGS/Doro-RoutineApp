package com.dorroo.auth;

import com.dorroo.device.DeviceTokenService;
import com.dorroo.security.JwtService;
import com.dorroo.user.Plan;
import com.dorroo.user.Role;
import com.dorroo.user.User;
import com.dorroo.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AuthenticationService {
    private final UserRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final LoginAttemptService loginAttemptService;
    private final DeviceTokenService deviceTokenService;

    static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    public AuthenticationResponse register(RegisterRequest request) {
        String email = normalizeEmail(request.getEmail());
        if (repository.findByEmail(email).isPresent()) {
            throw new EmailAlreadyRegisteredException();
        }
        var user = User.builder()
                .firstname(request.getFirstname().trim())
                .lastname(request.getLastname() == null ? "" : request.getLastname().trim())
                .email(email)
                .password(passwordEncoder.encode(request.getPassword()))
                .role(Role.USER)
                .plan(Plan.FREE)
                .createdAt(Instant.now())
                .lastSeenAt(Instant.now())
                .build();
        try {
            repository.save(user);
        } catch (DataIntegrityViolationException e) {
            // Gleichzeitige Registrierung mit derselben E-Mail
            throw new EmailAlreadyRegisteredException();
        }
        var jwtToken = jwtService.generateToken(user);
        return  AuthenticationResponse.builder().token(jwtToken)
                .build();
    }

    public AuthenticationResponse authenticate(AuthenticationRequest request) {
        String email = normalizeEmail(request.getEmail());
        loginAttemptService.checkAllowed(email);
        try {
            authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(
                    email,
                    request.getPassword()
                )
            );
        } catch (AuthenticationException e) {
            loginAttemptService.loginFailed(email);
            // Einheitliche Antwort für unbekannte E-Mail und falsches Passwort
            throw new BadCredentialsException("Ungültige Anmeldedaten");
        }
        loginAttemptService.loginSucceeded(email);
        var user = repository.findByEmail(email).orElseThrow();
        touchLastSeen(user);
        var jwtToken = jwtService.generateToken(user);
        return  AuthenticationResponse.builder().token(jwtToken)
                .build();

    }

    /** Stellt für einen angemeldeten Benutzer einen neuen Token aus. */
    public AuthenticationResponse refresh(User user) {
        User stored = repository.findById(user.getId()).orElseThrow();
        touchLastSeen(stored);
        return AuthenticationResponse.builder().token(jwtService.generateToken(stored)).build();
    }

    private void touchLastSeen(User user) {
        user.setLastSeenAt(Instant.now());
        repository.save(user);
    }

    /**
     * Entwertet alle bisher ausgestellten Tokens des Benutzers.
     */
    @Transactional
    public void logout(User user) {
        User stored = repository.findById(user.getId()).orElseThrow();
        stored.setTokenVersion(stored.currentTokenVersion() + 1);
        repository.save(stored);
        // Abgemeldete Geräte sollen keine Push-Nachrichten mehr bekommen
        deviceTokenService.removeAllForUser(stored);
    }
}
