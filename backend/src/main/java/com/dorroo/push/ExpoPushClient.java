package com.dorroo.push;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Schickt Nachrichten über den Expo-Push-Dienst (https://docs.expo.dev/push-notifications/sending-notifications/).
 * Expo leitet sie an FCM (Android) bzw. APNs (iOS) weiter. Die FCM-Zugangsdaten dafür liegen bei Expo
 * (expo.dev → Credentials → Android → FCM V1), nicht in diesem Backend.
 */
@Slf4j
@Component
public class ExpoPushClient {
    /** Expo nimmt höchstens 100 Nachrichten pro Anfrage an. */
    static final int MAX_BATCH = 100;

    private final RestClient restClient;

    @Autowired
    public ExpoPushClient(@Value("${expo.push.url:https://exp.host/--/api/v2/push/send}") String url,
                          @Value("${expo.push.access-token:}") String accessToken) {
        this(RestClient.builder(), url, accessToken);
    }

    ExpoPushClient(RestClient.Builder builder, String url, String accessToken) {
        builder.baseUrl(url)
                .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE);
        if (accessToken != null && !accessToken.isBlank()) {
            builder.defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken.trim());
        }
        this.restClient = builder.build();
    }

    /** Ergebnis pro Token, in derselben Reihenfolge wie die Eingabe. */
    public record Ticket(String token, boolean ok, String error, String message) {
        boolean deviceNotRegistered() {
            return "DeviceNotRegistered".equals(error);
        }
    }

    public List<Ticket> send(List<String> tokens, String title, String body, Map<String, Object> data) {
        List<Ticket> tickets = new ArrayList<>();
        for (int from = 0; from < tokens.size(); from += MAX_BATCH) {
            List<String> batch = tokens.subList(from, Math.min(from + MAX_BATCH, tokens.size()));
            tickets.addAll(sendBatch(batch, title, body, data));
        }
        return tickets;
    }

    private List<Ticket> sendBatch(List<String> tokens, String title, String body, Map<String, Object> data) {
        List<Map<String, Object>> messages = tokens.stream().map(token -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("to", token);
            m.put("title", title);
            m.put("body", body);
            m.put("sound", "default");
            m.put("priority", "high");
            // Kanal, den die App beim Registrieren des Tokens anlegt (utils/pushToken.js)
            m.put("channelId", "routine-timer");
            if (data != null && !data.isEmpty()) {
                m.put("data", data);
            }
            return m;
        }).toList();

        Map<String, Object> response;
        try {
            response = restClient.post()
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(messages)
                    .retrieve()
                    .body(new ParameterizedTypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            log.error("Expo-Push fehlgeschlagen: {}", e.getMessage());
            return tokens.stream().map(t -> new Ticket(t, false, "RequestFailed", e.getMessage())).toList();
        }

        Object rawData = response == null ? null : response.get("data");
        List<?> results = rawData instanceof List<?> list ? list : List.of();
        List<Ticket> tickets = new ArrayList<>();
        for (int i = 0; i < tokens.size(); i++) {
            Object entry = i < results.size() ? results.get(i) : null;
            tickets.add(toTicket(tokens.get(i), entry));
        }
        return tickets;
    }

    private static Ticket toTicket(String token, Object entry) {
        if (!(entry instanceof Map<?, ?> map)) {
            return new Ticket(token, false, "NoTicket", "Expo hat keine Antwort für diesen Token geliefert");
        }
        if ("ok".equals(map.get("status"))) {
            return new Ticket(token, true, null, null);
        }
        String error = null;
        if (map.get("details") instanceof Map<?, ?> details && details.get("error") != null) {
            error = String.valueOf(details.get("error"));
        }
        Object message = map.get("message");
        return new Ticket(token, false, error, message == null ? null : String.valueOf(message));
    }
}
