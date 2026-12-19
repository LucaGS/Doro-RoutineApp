package com.dorroo.push;

import com.dorroo.device.DeviceToken;
import com.dorroo.device.DeviceTokenRepository;
import com.dorroo.user.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class PushService {
    private final DeviceTokenRepository deviceTokenRepository;
    private final ExpoPushClient expoPushClient;

    public record Result(int devices, int sent, List<String> errors) {
    }

    /**
     * Schickt eine Nachricht an alle Geräte des Benutzers. Tokens, die Expo als
     * DeviceNotRegistered meldet (App gelöscht), werden entfernt.
     */
    @Transactional
    public Result sendToUser(User user, String title, String body, Map<String, Object> data) {
        List<DeviceToken> devices = deviceTokenRepository.findAllByUser_Id(user.getId());
        if (devices.isEmpty()) {
            return new Result(0, 0, List.of());
        }
        List<String> tokens = devices.stream().map(DeviceToken::getToken).toList();
        List<ExpoPushClient.Ticket> tickets = expoPushClient.send(tokens, title, body, data);

        int sent = 0;
        List<String> errors = new java.util.ArrayList<>();
        for (ExpoPushClient.Ticket ticket : tickets) {
            if (ticket.ok()) {
                sent++;
                continue;
            }
            errors.add(ticket.error() == null ? "Unbekannt" : ticket.error());
            if (ticket.deviceNotRegistered()) {
                deviceTokenRepository.findByToken(ticket.token()).ifPresent(deviceTokenRepository::delete);
            }
            log.warn("Push an Benutzer {} fehlgeschlagen: {} {}", user.getId(), ticket.error(), ticket.message());
        }
        return new Result(devices.size(), sent, errors);
    }
}
