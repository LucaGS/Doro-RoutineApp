package com.dorroo.auth;

import com.dorroo.user.CurrentUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthenticationController {

    private final AuthenticationService service;
    @PostMapping("/register")
    public ResponseEntity<AuthenticationResponse> register(
            @Valid @RequestBody RegisterRequest request
    ){
        return ResponseEntity.ok(service.register(request));
    }
    @PostMapping("/authenticate")
    public ResponseEntity<AuthenticationResponse> authenticate(
            @Valid @RequestBody AuthenticationRequest request
            ){
        return ResponseEntity.ok(service.authenticate(request));
    }

    /** Neuer Token für ein noch gültiges Login, damit die App angemeldet bleibt. */
    @PostMapping("/refresh")
    public ResponseEntity<AuthenticationResponse> refresh() {
        return ResponseEntity.ok(service.refresh(CurrentUser.get()));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout() {
        service.logout(CurrentUser.get());
        return ResponseEntity.noContent().build();
    }
}
