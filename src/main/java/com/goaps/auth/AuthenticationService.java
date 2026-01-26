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
        // 1. Anführungszeichen entfernen (Wichtig für Firebase!)
        String cleanToken = deviceToken.replace("\"", "");

        // 2. User aus der Datenbank holen
        User user = (User) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        User dbUser = repository.findById(user.getId())
                .orElseThrow(() -> new EntityNotFoundException("User not Found"));

        // 3. Neuen Token speichern
        dbUser.setDeviceToken(cleanToken);
        repository.save(dbUser);

        // 4. Test-Push an den NEUEN, sauberen Token senden
        System.out.println("Versuche Test-Push an Token: " + cleanToken);
        fcmService.sendPushNotification(cleanToken, "Verbindung steht! 🚀", "Dein Device Token wurde erfolgreich registriert.");
    }
}
