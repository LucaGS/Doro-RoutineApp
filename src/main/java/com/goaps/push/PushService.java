package com.goaps.push;

import com.goaps.device.DeviceTokenService;
import com.goaps.device.ExpoTokenValidator;
import com.goaps.user.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PushService {

    private static final Logger log = LoggerFactory.getLogger(PushService.class);
    private static final String CHANNEL_ID = "routine-timer";

    private final WebClient expoWebClient;
    private final DeviceTokenService deviceTokenService;
    private final UserRepository userRepository;

    public void sendToTokens(List<String> tokens, String title, String body, Map<String, Object> data) {
        if (tokens == null || tokens.isEmpty()) {
            log.info("No tokens to send push.");
            return;
        }

        List<String> validTokens = tokens.stream()
                .filter(ExpoTokenValidator::isExpoPushToken)
                .toList();

        List<String> invalidTokens = tokens.stream()
                .filter(t -> !ExpoTokenValidator.isExpoPushToken(t))
                .toList();

        if (!invalidTokens.isEmpty()) {
            log.warn("Filtered {} invalid Expo tokens", invalidTokens.size());
            deviceTokenService.disableTokens(invalidTokens);
        }

        if (validTokens.isEmpty()) {
            log.warn("No valid Expo tokens remain after filtering.");
            return;
        }

        for (List<String> chunk : chunk(validTokens, 100)) {
            sendChunk(chunk, title, body, data);
        }
    }

    public void sendToUser(Integer userId, String title, String body, Map<String, Object> data) {
        var user = userRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User not found"));
        List<String> tokens = deviceTokenService.getEnabledTokensForUser(user.getId());
        sendToTokens(tokens, title, body, data);
    }

    private void sendChunk(List<String> tokens, String title, String body, Map<String, Object> data) {
        List<ExpoPushMessage> messages = tokens.stream()
                .map(token -> ExpoPushMessage.builder()
                        .to(token)
                        .sound("default")
                        .title(title)
                        .body(body)
                        .data(data)
                        .channelId(CHANNEL_ID)
                        .build())
                .toList();

        try {
            ExpoTicketResponse response = expoWebClient.post()
                    .uri("/--/api/v2/push/send")
                    .bodyValue(messages)
                    .retrieve()
                    .bodyToMono(ExpoTicketResponse.class)
                    .block();

            handleTickets(tokens, response);
        } catch (Exception ex) {
            log.error("Failed to send Expo push chunk ({} tokens): {}", tokens.size(), ex.getMessage());
        }
    }

    private void handleTickets(List<String> tokens, ExpoTicketResponse response) {
        if (response == null || response.getData() == null) {
            log.warn("Empty Expo response for chunk of {} tokens", tokens.size());
            return;
        }
        List<String> disableList = new ArrayList<>();
        for (int i = 0; i < response.getData().size(); i++) {
            ExpoPushTicket ticket = response.getData().get(i);
            String token = tokens.size() > i ? tokens.get(i) : null;

            if (ticket == null) {
                continue;
            }

            if ("ok".equalsIgnoreCase(ticket.getStatus())) {
                log.info("Expo ticket ok for token {} -> id {}", token, ticket.getId());
            } else {
                String error = ticket.getDetails() == null ? null : ticket.getDetails().get("error");
                log.warn("Expo ticket error for token {}: {} ({})", token, error, ticket.getMessage());
                if (isDeactivatingError(error) && token != null) {
                    disableList.add(token);
                }
            }
        }
        if (!disableList.isEmpty()) {
            deviceTokenService.disableTokens(disableList);
        }
    }

    private boolean isDeactivatingError(String error) {
        if (error == null) return false;
        return error.equals("DeviceNotRegistered") || error.equals("InvalidCredentials");
    }

    private List<List<String>> chunk(List<String> list, int size) {
        List<List<String>> parts = new ArrayList<>();
        for (int i = 0; i < list.size(); i += size) {
            parts.add(list.subList(i, Math.min(list.size(), i + size)));
        }
        return parts;
    }
}
