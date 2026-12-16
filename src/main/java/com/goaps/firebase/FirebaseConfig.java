package com.goaps.firebase;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.auth.oauth2.ServiceAccountCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.messaging.FirebaseMessaging;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Optional;

/**
 * Initialisiert Firebase mit dem Service-Account aus einer Umgebungsvariable statt aus einer Datei im Repo.
 *
 * Gelesen wird FIREBASE_SERVICE_ACCOUNT_JSON, ersatzweise das ältere FIREBASE_CONFIG_JSON.
 * Der Wert ist der komplette Inhalt der serviceAccountKey.json, als JSON oder Base64-kodiert.
 * Fehlt der Wert oder ist er ungültig, startet das Backend trotzdem, nur ohne Firebase.
 */
@Slf4j
@Component
public class FirebaseConfig {

    private final String serviceAccountJson;
    private FirebaseApp app;

    public FirebaseConfig(@Value("${firebase.service-account-json:}") String serviceAccountJson) {
        this.serviceAccountJson = serviceAccountJson;
    }

    @PostConstruct
    void initialize() {
        String json;
        try {
            json = decode(serviceAccountJson);
        } catch (IllegalArgumentException e) {
            log.error("Firebase ist deaktiviert: FIREBASE_SERVICE_ACCOUNT_JSON ist weder JSON noch Base64");
            return;
        }
        if (json.isEmpty()) {
            log.warn("Firebase ist deaktiviert: FIREBASE_SERVICE_ACCOUNT_JSON ist nicht gesetzt");
            return;
        }
        if (!FirebaseApp.getApps().isEmpty()) {
            app = FirebaseApp.getInstance();
            return;
        }
        try {
            GoogleCredentials credentials = GoogleCredentials.fromStream(
                    new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8)));
            app = FirebaseApp.initializeApp(FirebaseOptions.builder().setCredentials(credentials).build());
            String projectId = credentials instanceof ServiceAccountCredentials sa ? sa.getProjectId() : "?";
            log.info("Firebase initialisiert (Projekt {})", projectId);
        } catch (Exception e) {
            // Nur den Fehlertyp loggen: Die Meldung könnte Teile des privaten Schlüssels enthalten.
            log.error("Firebase ist deaktiviert: Service-Account ungültig ({})", e.getClass().getSimpleName());
        }
    }

    public boolean isEnabled() {
        return app != null;
    }

    /** FirebaseMessaging zum Senden von Pushes, leer wenn Firebase nicht konfiguriert ist. */
    public Optional<FirebaseMessaging> messaging() {
        return Optional.ofNullable(app).map(FirebaseMessaging::getInstance);
    }

    /** Akzeptiert das JSON direkt oder Base64-kodiert (praktisch, wenn Zeilenumbrüche stören). */
    static String decode(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        String trimmed = value.trim();
        if (trimmed.startsWith("{")) {
            return trimmed;
        }
        return new String(Base64.getMimeDecoder().decode(trimmed), StandardCharsets.UTF_8).trim();
    }
}
