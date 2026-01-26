package com.goaps.config;

import com.google.firebase.messaging.AndroidConfig;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingException;
import com.google.firebase.messaging.Message;
import com.google.firebase.messaging.Notification;
import org.springframework.stereotype.Service;

@Service
public class FcmService {

    /**
     * Sendet eine Push-Benachrichtigung an ein spezifisches Gerät (Token).
     */
    public void sendPushNotification(String targetToken, String title, String body) {
        // 1. Die Nachricht konfigurieren
        Message message = Message.builder()
                .setToken(targetToken)
                .setNotification(Notification.builder()
                        .setTitle(title)
                        .setBody(body)
                        .build())
                .setAndroidConfig(AndroidConfig.builder()
                        .setPriority(AndroidConfig.Priority.HIGH) // Wichtig: Damit das Handy sofort reagiert
                        .build())
                .build();

        try {
            // 2. Über FirebaseMessaging versenden
            String response = FirebaseMessaging.getInstance().send(message);
            System.out.println("Push-Nachricht erfolgreich an Google gesendet: " + response);
        } catch (FirebaseMessagingException e) {
            System.err.println("Fehler beim Senden der Push-Nachricht: " + e.getMessage());
        }
    }
}