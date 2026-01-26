package com.goaps.config;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

public class FcmConfig {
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
                System.err.println("WARNUNG: Keine Firebase-Konfiguration in Railway gefunden!");
            }
        } catch (Exception e) {
            System.err.println("Fehler bei der Firebase-Initialisierung: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
