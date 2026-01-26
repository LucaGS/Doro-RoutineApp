package com.goaps.config;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

@Configuration // Wichtig: Damit Spring Boot diese Klasse lädt
public class FcmConfig {

    // Liest den Inhalt der serviceAccountKey.json aus den Railway-Umgebungsvariablen
    @Value("${FIREBASE_CONFIG_JSON:#{null}}")
    private String firebaseConfig;

    @PostConstruct
    public void initialize() {
        try {
            if (firebaseConfig != null && !firebaseConfig.isEmpty()) {
                FirebaseOptions options = FirebaseOptions.builder()
                        .setCredentials(GoogleCredentials.fromStream(
                                new ByteArrayInputStream(firebaseConfig.getBytes(StandardCharsets.UTF_8))))
                        .build();

                if (FirebaseApp.getApps().isEmpty()) {
                    FirebaseApp.initializeApp(options);
                    System.out.println("Firebase erfolgreich mit Railway-Variable initialisiert!");
                }
            } else {
                System.err.println("WARNUNG: Keine Firebase-Konfiguration in Railway gefunden! Prüfe die Variable FIREBASE_CONFIG_JSON.");
            }
        } catch (Exception e) {
            System.err.println("Fehler bei der Firebase-Initialisierung: " + e.getMessage());
            e.printStackTrace();
        }
    }
}