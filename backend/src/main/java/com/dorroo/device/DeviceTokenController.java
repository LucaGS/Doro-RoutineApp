package com.dorroo.device;

import com.dorroo.user.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Nimmt den Expo-Push-Token der App entgegen (Body als text/plain).
 * Liegt unter /api/v1/auth, ist aber nicht öffentlich: Es braucht ein gültiges JWT.
 */
@RestController
@RequiredArgsConstructor
public class DeviceTokenController {
    private final DeviceTokenService service;

    @PostMapping(value = "/api/v1/auth/DeviceToken",
            consumes = {MediaType.TEXT_PLAIN_VALUE, MediaType.APPLICATION_JSON_VALUE})
    public ResponseEntity<Void> register(@RequestBody String token) {
        String value = token == null ? null : token.trim();
        // Ältere App-Versionen schicken den Token als JSON-String ("...")
        if (value != null && value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
            value = value.substring(1, value.length() - 1);
        }
        service.register(CurrentUser.get(), value);
        return ResponseEntity.noContent().build();
    }
}
