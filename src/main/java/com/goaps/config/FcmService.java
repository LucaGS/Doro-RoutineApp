package com.goaps.config;

import com.google.firebase.messaging.AndroidConfig;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingException;
import com.google.firebase.messaging.Message;
import com.google.firebase.messaging.Notification;
import org.springframework.stereotype.Service;

@Service // Wichtig: Damit Spring diesen Service als Bean registriert
public class FcmService {

    /**
     * Sendet eine Push-Benachrichtigung an ein spezifisches Gerät (Token).
     */
    public void sendPushNotification(String targetToken, String title, String body) {
        if (targetToken == null || targetToken.isEmpty()) {
            System.err.println("Abbruch: Kein Device-Token vorhanden.");
            return;
        }

        Message message = Message.builder()
                .setToken(targetToken)
                .setNotification(Notification.builder()
                        .setTitle(title)
                        .setBody(body)
                        .build())
                .setAndroidConfig(AndroidConfig.builder()
                        .setPriority(AndroidConfig.Priority.HIGH) // Erscheint sofort auf dem Handy
                        .build())
                .build();

        try {
            String response = FirebaseMessaging.getInstance().send(message);
            System.out.println("Push-Nachricht erfolgreich gesendet: " + response);
        } catch (FirebaseMessagingException e) {
            System.err.println("Fehler beim Senden an Firebase: " + e.getMessage());
        }
    }
}