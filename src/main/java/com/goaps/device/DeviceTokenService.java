package com.goaps.device;

import com.goaps.user.User;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class DeviceTokenService {

    private static final Logger log = LoggerFactory.getLogger(DeviceTokenService.class);
    private final DeviceTokenRepository repository;

    @Transactional
    public DeviceToken upsertToken(User user, DeviceTokenRequest request) {
        if (user == null) {
            throw new EntityNotFoundException("Authenticated user not found");
        }
        String rawToken = Optional.ofNullable(request.getToken()).orElse("").trim();
        boolean isValid = ExpoTokenValidator.isExpoPushToken(rawToken);

        DeviceToken token = repository.findByToken(rawToken)
                .orElse(DeviceToken.builder()
                        .token(rawToken)
                        .build());

        token.setUser(user);
        token.setPlatform(request.getPlatform());
        token.setLastSeen(LocalDateTime.now());
        token.setEnabled(isValid);

        DeviceToken saved = repository.save(token);

        if (!isValid) {
            log.warn("Received invalid Expo token {}; stored as disabled", rawToken);
        }
        return saved;
    }

    public List<DeviceToken> getEnabledTokensForUser(Integer userId) {
        return repository.findEnabledByUserId(userId);
    }

    public List<String> getEnabledTokenStringsForUser(Integer userId) {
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
        log.warn("Disabled {} tokens after Expo response", tokens.size());
    }
}
