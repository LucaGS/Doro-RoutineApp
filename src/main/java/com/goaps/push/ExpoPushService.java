package com.goaps.push;

import com.goaps.device.DeviceTokenService;
import com.goaps.device.ExpoTokenValidator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ExpoPushService {

    private static final Logger log = LoggerFactory.getLogger(ExpoPushService.class);
    private static final String EXPO_SEND_URL = "https://exp.host/--/api/v2/push/send";
    private static final String EXPO_RECEIPT_URL = "https://exp.host/--/api/v2/push/getReceipts";

    private final DeviceTokenService deviceTokenService;
    private final RestTemplate restTemplate;

    public ExpoPushService(DeviceTokenService deviceTokenService, RestTemplateBuilder builder) {
        this.deviceTokenService = deviceTokenService;
        this.restTemplate = builder
                .setConnectTimeout(Duration.ofSeconds(5))
                .setReadTimeout(Duration.ofSeconds(10))
                .build();
    }

    public void sendPushToTokens(List<String> tokens, String title, String body, Map<String, Object> data) {
        if (tokens == null || tokens.isEmpty()) {
            log.info("No tokens provided for push '{}'", title);
            return;
        }

        List<String> validTokens = tokens.stream()
                .filter(ExpoTokenValidator::isExpoPushToken)
                .collect(Collectors.toList());

        List<String> invalidTokens = tokens.stream()
                .filter(t -> !ExpoTokenValidator.isExpoPushToken(t))
                .toList();

        if (!invalidTokens.isEmpty()) {
            log.warn("Filtering out {} invalid Expo tokens", invalidTokens.size());
            deviceTokenService.disableTokens(invalidTokens);
        }

        if (validTokens.isEmpty()) {
            log.warn("No valid Expo tokens remaining for push '{}'", title);
            return;
        }

        List<List<String>> batches = partition(validTokens, 100);
        for (List<String> batch : batches) {
            sendBatch(batch, title, body, data);
        }
    }

    public void sendRoutineReminder(List<String> tokens, String routineName, Integer routineId, Integer activityIndex) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("routineId", routineId);
        payload.put("activityIndex", activityIndex);
        sendPushToTokens(tokens, "Routine: " + routineName, "Naechster Schritt beginnt", payload);
    }

    private void sendBatch(List<String> batchTokens, String title, String body, Map<String, Object> data) {
        List<ExpoPushMessage> messages = batchTokens.stream()
                .map(token -> ExpoPushMessage.builder()
                        .to(token)
                        .title(title)
                        .body(body)
                        .data(data)
                        .sound("default")
                        .channelId("routine-timer")
                        .build())
                .toList();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<List<ExpoPushMessage>> request = new HttpEntity<>(messages, headers);

        try {
            ResponseEntity<ExpoPushSendResponse> response = restTemplate.exchange(
                    EXPO_SEND_URL,
                    HttpMethod.POST,
                    request,
                    ExpoPushSendResponse.class);
            handleTickets(batchTokens, response.getBody());
        } catch (Exception ex) {
            log.error("Expo push send failed for batch size {}: {}", batchTokens.size(), ex.getMessage());
        }
    }

    private void handleTickets(List<String> batchTokens, ExpoPushSendResponse response) {
        if (response == null || response.getData() == null) {
            log.warn("Expo push response empty");
            return;
        }

        Map<String, String> ticketToToken = new HashMap<>();
        List<String> disableNow = new ArrayList<>();

        List<ExpoPushTicket> tickets = response.getData();
        for (int i = 0; i < tickets.size(); i++) {
            ExpoPushTicket ticket = tickets.get(i);
            String token = batchTokens.size() > i ? batchTokens.get(i) : null;
            if ("ok".equalsIgnoreCase(ticket.getStatus())) {
                log.info("Expo ticket ok for token {} => {}", token, ticket.getId());
                if (ticket.getId() != null && token != null) {
                    ticketToToken.put(ticket.getId(), token);
                }
            } else {
                String error = ticket.getDetails() != null ? ticket.getDetails().getError() : "unknown";
                log.warn("Expo ticket error for token {}: {} ({})", token, error, ticket.getMessage());
                if (isDeactivatingError(error) && token != null) {
                    disableNow.add(token);
                }
            }
        }

        if (!disableNow.isEmpty()) {
            deviceTokenService.disableTokens(disableNow);
        }

        if (!ticketToToken.isEmpty()) {
            checkReceipts(ticketToToken);
        }
    }

    private void checkReceipts(Map<String, String> ticketToToken) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        List<String> ids = new ArrayList<>(ticketToToken.keySet());
        Map<String, Object> body = Map.of("ids", ids);
        HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);

        ExpoPushReceiptResponse receiptResponse;
        try {
            ResponseEntity<ExpoPushReceiptResponse> response = restTemplate.exchange(
                    EXPO_RECEIPT_URL,
                    HttpMethod.POST,
                    request,
                    ExpoPushReceiptResponse.class);
            receiptResponse = response.getBody();
        } catch (Exception ex) {
            log.error("Expo receipt fetch failed: {}", ex.getMessage());
            return;
        }

        if (receiptResponse == null || receiptResponse.getData() == null) {
            log.warn("Expo receipt response empty");
            return;
        }

        List<String> disableList = new ArrayList<>();
        receiptResponse.getData().forEach((ticketId, receipt) -> {
            String token = ticketToToken.get(ticketId);
            String status = receipt.getStatus();
            String error = receipt.getDetails() != null ? receipt.getDetails().getError() : "unknown";
            if ("ok".equalsIgnoreCase(status)) {
                log.info("Expo receipt ok for token {}", token);
            } else {
                log.warn("Expo receipt error for token {}: {} ({})", token, error, receipt.getMessage());
                if (isDeactivatingError(error) && token != null) {
                    disableList.add(token);
                }
            }
        });

        if (!disableList.isEmpty()) {
            deviceTokenService.disableTokens(disableList);
        }
    }

    private boolean isDeactivatingError(String error) {
        if (error == null) {
            return false;
        }
        return "DeviceNotRegistered".equalsIgnoreCase(error)
                || "InvalidCredentials".equalsIgnoreCase(error);
    }

    private List<List<String>> partition(List<String> list, int size) {
        List<List<String>> parts = new ArrayList<>();
        for (int i = 0; i < list.size(); i += size) {
            parts.add(list.subList(i, Math.min(i + size, list.size())));
        }
        return parts;
    }
}
