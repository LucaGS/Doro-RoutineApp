package com.dorroo.setting;

import com.dorroo.admin.audit.AdminAuditService;
import com.dorroo.common.InvalidRequestException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

/**
 * Einstellungen für eine spätere Monetarisierung. Die App kann sie über
 * /api/v1/app-config lesen; solange paywall.enabled aus ist, ändert sich für Benutzer nichts.
 */
@Service
@RequiredArgsConstructor
public class AppSettingService {
    public enum Type { TEXT, NUMBER, BOOLEAN }

    public record Definition(String key, String label, String group, Type type, String defaultValue) {
    }

    public record SettingView(String key, String label, String group, Type type, String value,
                              String defaultValue, Instant updatedAt) {
    }

    static final List<Definition> DEFINITIONS = List.of(
            new Definition("paywall.enabled", "Paywall aktiv", "Monetarisierung", Type.BOOLEAN, "false"),
            new Definition("price.monthly", "Preis pro Monat", "Monetarisierung", Type.NUMBER, "3.99"),
            new Definition("price.yearly", "Preis pro Jahr", "Monetarisierung", Type.NUMBER, "29.99"),
            new Definition("price.lifetime", "Preis einmalig (Lifetime)", "Monetarisierung", Type.NUMBER, "59.99"),
            new Definition("currency", "Währung", "Monetarisierung", Type.TEXT, "EUR"),
            new Definition("trial.days", "Testphase in Tagen", "Monetarisierung", Type.NUMBER, "7"),
            new Definition("premium.features", "Premium-Vorteile (eine Zeile je Vorteil)", "Monetarisierung", Type.TEXT,
                    "Unbegrenzte Routinen\nEigene Fotos für Schritte\nEigene Töne\nStatistiken und Verlauf\nBelohnungen"),
            new Definition("free.maxRoutines", "Kostenlos: max. Routinen", "Limits (Free)", Type.NUMBER, "3"),
            new Definition("free.maxActivitiesPerRoutine", "Kostenlos: max. Schritte je Routine", "Limits (Free)", Type.NUMBER, "10"),
            new Definition("free.maxRewards", "Kostenlos: max. Belohnungen", "Limits (Free)", Type.NUMBER, "3"),
            new Definition("free.photos", "Kostenlos: Fotos erlaubt", "Limits (Free)", Type.BOOLEAN, "true"),
            new Definition("free.customSounds", "Kostenlos: eigene Töne erlaubt", "Limits (Free)", Type.BOOLEAN, "true"),
            new Definition("free.history", "Kostenlos: Verlauf/Statistik erlaubt", "Limits (Free)", Type.BOOLEAN, "true"),
            new Definition("announcement.enabled", "Hinweis in der App zeigen", "Kommunikation", Type.BOOLEAN, "false"),
            new Definition("announcement.text", "Hinweistext", "Kommunikation", Type.TEXT, ""),
            new Definition("app.minVersion", "Mindest-App-Version", "Kommunikation", Type.TEXT, ""),
            new Definition("support.email", "Support-E-Mail", "Kommunikation", Type.TEXT, "")
    );
    private static final Map<String, Definition> BY_KEY = new LinkedHashMap<>();

    static {
        DEFINITIONS.forEach(d -> BY_KEY.put(d.key(), d));
    }

    private final AppSettingRepository repository;
    private final AdminAuditService auditService;

    public List<SettingView> list() {
        Map<String, AppSetting> stored = new HashMap<>();
        repository.findAll().forEach(s -> stored.put(s.getKey(), s));
        List<SettingView> result = new ArrayList<>();
        for (Definition d : DEFINITIONS) {
            AppSetting s = stored.get(d.key());
            result.add(new SettingView(d.key(), d.label(), d.group(), d.type(),
                    s == null ? d.defaultValue() : s.getValue(), d.defaultValue(), s == null ? null : s.getUpdatedAt()));
        }
        return result;
    }

    /** Alle Werte als einfache Map, für die App. */
    public Map<String, String> values() {
        Map<String, String> values = new LinkedHashMap<>();
        list().forEach(v -> values.put(v.key(), v.value()));
        return values;
    }

    public String get(String key) {
        return values().get(key);
    }

    public BigDecimal getNumber(String key) {
        try {
            return new BigDecimal(get(key).trim());
        } catch (RuntimeException e) {
            return BigDecimal.ZERO;
        }
    }

    @Transactional
    public List<SettingView> update(Map<String, String> changes) {
        for (var entry : changes.entrySet()) {
            Definition d = BY_KEY.get(entry.getKey());
            if (d == null) {
                throw new InvalidRequestException("Unbekannte Einstellung: " + entry.getKey());
            }
            String value = entry.getValue() == null ? "" : entry.getValue().trim();
            if (value.length() > 2000) {
                throw new InvalidRequestException("Wert zu lang: " + d.label());
            }
            if (d.type() == Type.NUMBER) {
                try {
                    if (new BigDecimal(value).signum() < 0) {
                        throw new NumberFormatException();
                    }
                } catch (NumberFormatException e) {
                    throw new InvalidRequestException("Keine gültige Zahl: " + d.label());
                }
            }
            if (d.type() == Type.BOOLEAN && !value.equals("true") && !value.equals("false")) {
                throw new InvalidRequestException("Nur true oder false: " + d.label());
            }
            repository.save(new AppSetting(d.key(), value, Instant.now()));
        }
        auditService.record("settings.update", null, String.join(", ", changes.keySet()));
        return list();
    }
}
