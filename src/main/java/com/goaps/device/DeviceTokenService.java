package com.goaps.device;

import com.goaps.user.User;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DeviceTokenService {

    private static final Logger log = LoggerFactory.getLogger(DeviceTokenService.class);
    private final DeviceTokenRepository repository;

    @Transactional
    public DeviceToken upsertToken(User user, String token, String platform) {
        if (user == null) {
            throw new EntityNotFoundException("User not found");
        }
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("Token is empty");
        }
        if (!ExpoTokenValidator.isExpoPushToken(token)) {
            throw new IllegalArgumentException("Token is not a valid Expo push token (expects ExpoPushToken[...] or ExponentPushToken[...])");
        }

        DeviceToken entity = repository.findByToken(token)
                .orElse(DeviceToken.builder()
                        .token(token)
                        .user(user)
                        .build());

        entity.setUser(user);
        entity.setPlatform(platform);
        entity.setLastSeen(LocalDateTime.now());
        entity.setEnabled(true);

        DeviceToken saved = repository.save(entity);
        log.info("Upserted device token {} for user {}", saved.getToken(), user.getId());
        return saved;
    }

    public List<String> getEnabledTokensForUser(Integer userId) {
        return repository.findEnabledByUserId(userId)
                .stream()
                .map(DeviceToken::getToken)
                .toList();
    }

    @Transactional
    public void disableTokens(List<String> tokens) {
        if (tokens == null || tokens.isEmpty()) {
            return;
        }
        repository.disableTokens(tokens);
        log.warn("Disabled {} device tokens after Expo error", tokens.size());
    }
}
