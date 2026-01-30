package com.goaps.auth;

import com.goaps.config.JwtService;
import com.goaps.device.DeviceTokenRequest;
import com.goaps.device.DeviceTokenService;
import com.goaps.device.ExpoTokenValidator;
import com.goaps.user.Role;
import com.goaps.user.User;
import com.goaps.user.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthenticationService {
    private static final Logger log = LoggerFactory.getLogger(AuthenticationService.class);

    private final UserRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final DeviceTokenService deviceTokenService;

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
        return AuthenticationResponse.builder().token(jwtToken).build();
    }

    public AuthenticationResponse authenticate(AuthenticationRequest request) {
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(
                request.getEmail(),
                request.getPassword()
        ));
        var user = repository.findByEmail(request.getEmail()).orElseThrow();
        var jwtToken = jwtService.generateToken(user);
        return AuthenticationResponse.builder().token(jwtToken).build();
    }

    public void setDeviceToken(DeviceTokenRequest request) {
        if (request == null || request.getToken() == null || request.getToken().isEmpty()) {
            log.warn("Received empty device token payload");
            return;
        }

        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (!(principal instanceof User user)) {
            throw new EntityNotFoundException("Authenticated user not found");
        }

        var saved = deviceTokenService.upsertToken(user, request);
        if (!ExpoTokenValidator.isExpoPushToken(saved.getToken())) {
            log.warn("Stored invalid Expo token {} as disabled for user {}", saved.getToken(), user.getId());
        } else {
            log.info("Token upserted for user {}", user.getId());
        }
    }
}
