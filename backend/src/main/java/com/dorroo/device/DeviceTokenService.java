package com.dorroo.device;

import com.dorroo.user.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class DeviceTokenService {
    /** Expo-Push-Token, z. B. ExpoPushToken[xxxxxxxxxxxxxxxxxxxxxx]. */
    private static final Pattern EXPO_TOKEN =
            Pattern.compile("^Expo(nent)?PushToken\\[[A-Za-z0-9_\\-]{1,200}]$");

    private final DeviceTokenRepository repository;
    private final Clock clock = Clock.systemUTC();

    public static boolean isValid(String token) {
        return token != null && EXPO_TOKEN.matcher(token).matches();
    }

    /**
     * Speichert den Token für den Benutzer. Ist er bereits einem anderen Konto
     * zugeordnet (Gerät hat das Konto gewechselt), wird er umgehängt, damit das
     * alte Konto keine Benachrichtigungen mehr auf dieses Gerät bekommt.
     */
    @Transactional
    public void register(User user, String rawToken) {
        String token = rawToken == null ? null : rawToken.trim();
        if (!isValid(token)) {
            throw new InvalidDeviceTokenException();
        }
        DeviceToken deviceToken = repository.findByToken(token)
                .orElseGet(() -> DeviceToken.builder().token(token).build());
        deviceToken.setUser(user);
        deviceToken.setUpdatedAt(Instant.now(clock));
        repository.save(deviceToken);
    }

    /** Entfernt alle Push-Tokens eines Benutzers, z. B. beim Logout. */
    @Transactional
    public void removeAllForUser(User user) {
        repository.deleteAllByUser_Id(user.getId());
    }
}
