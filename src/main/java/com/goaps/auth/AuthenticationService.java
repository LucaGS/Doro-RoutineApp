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
        // 1. WICHTIG: Säubere den Token von Anführungszeichen und Leerzeichen
        if (deviceToken == null) return;
        String cleanToken = deviceToken.replace("\"", "").trim();

        // 2. User aus Security Context holen
        User user = (User) SecurityContextHolder.getContext().getAuthentication().getPrincipal();

        // 3. User frisch aus der DB laden, um sicherzugehen, dass wir die ID haben
        User dbUser = repository.findById(user.getId())
                .orElseThrow(() -> new EntityNotFoundException("User nicht gefunden"));

        // 4. Token speichern
        dbUser.setDeviceToken(cleanToken);
        repository.save(dbUser);

        // 5. LOGGING: Damit du in Railway siehst, was passiert
        System.out.println("DEBUG: Token registriert für: " + dbUser.getEmail());
        System.out.println("DEBUG: Gereinigter Token: " + cleanToken);

        // 6. Push senden mit dem GEREINIGTEN Token
        try {
            fcmService.sendPushNotification(cleanToken, "System Check", "Verbindung zum Backend steht! 🚀");
        } catch (Exception e) {
            System.err.println("Fehler beim Senden des Test-Pushs: " + e.getMessage());
        }
    }
}
