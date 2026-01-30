package com.goaps.auth;

import com.goaps.config.FcmService;
import com.goaps.config.JwtService;
import com.goaps.user.Role;
import com.goaps.user.User;
import com.goaps.user.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthenticationService {
    private final UserRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    @Autowired
    private FcmService fcmService;
    public AuthenticationResponse register(RegisterRequest request) {
        var user = User.builder()
                .firstname(request.getFirstname())
                .lastname(request.getLastname())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(Role.USER)
                .build();
        repository.save(user);
        var jwtToken = jwtService.generateToken(user);
        return  AuthenticationResponse.builder().token(jwtToken)
                .build();
    }

    public AuthenticationResponse authenticate(AuthenticationRequest request) {
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(
                request.getEmail(),
                request.getPassword()
            )
        );
        var user = repository.findByEmail(request.getEmail()).orElseThrow();
        var jwtToken = jwtService.generateToken(user);
        return  AuthenticationResponse.builder().token(jwtToken)
                .build();

    }

    public void SetDeviceToken(String deviceToken) {
        if (deviceToken == null || deviceToken.isEmpty()) {
            System.out.println("DEBUG: Empfangener Token ist leer.");
            return;
        }

        // 1. Token bereinigen (Anführungszeichen entfernen)
        String cleanToken = deviceToken.replace("\"", "").trim();

        // 2. User-ID direkt aus dem Principal holen (Vermeidet unnötige Queries)
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (!(principal instanceof User)) {
            System.out.println("DEBUG: Principal ist keine User-Instanz");
            return;
        }

        Integer userId = ((User) principal).getId();

        // 3. Nur ein einziges Update-Statement ausführen
        // Wir nutzen hier ein direktes Update im Repository, um die Hibernate-Schleife zu umgehen
        repository.updateDeviceToken(userId, cleanToken);

        System.out.println("DEBUG: Token erfolgreich für User " + userId + " aktualisiert.");

        // 4. Test-Push senden
        try {
            fcmService.sendPushNotification(cleanToken, "System Check", "Push-Verbindung ist aktiv! 🚀");
            System.out.println("DEBUG: Test-Push an Firebase gesendet.");
        } catch (Exception e) {
            System.err.println("DEBUG: Firebase Fehler: " + e.getMessage());
        }
    }
}
