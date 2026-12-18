package com.goaps.activity;

import com.goaps.routine.Routine;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@Data
@Entity
@AllArgsConstructor
@Builder
public class Activity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    private String name;
    private String description;
    private Integer duration;
    private Integer position;
    /** Kurzes Symbol (Emoji) für den Schritt. */
    private String icon;
    /** Dateiname des Fotos, das die App lokal auf dem Gerät speichert. */
    private String imageName;
    /** Eigene Spotify-Musik für diesen Schritt, ersetzt die der Routine. */
    private String spotifyUri;
    private String spotifyTitle;
    /** Zwischenton bei diesem Anteil der Dauer in Prozent; null = Standard (75). */
    private Integer cuePercent;
    /** Ton-IDs der App; null = was in den Einstellungen gewählt ist. */
    private String cueSound;
    private String endSound;
    @ManyToOne
    @JoinColumn(name = "routine_id")
    private Routine routine;

    public void updateFrom(ActivityChangeRequest request) {
        this.position = request.getPosition();
        this.description = request.getDescription();
        this.duration = request.getDuration();
        this.name = request.getName();
        // Nur übernehmen, wenn mitgeschickt; leerer Text entfernt das Symbol.
        if (request.getIcon() != null) {
            this.icon = request.getIcon().isBlank() ? null : request.getIcon().trim();
        }
        // Wie beim Symbol: leerer Text entfernt das Foto.
        if (request.getImageName() != null) {
            this.imageName = request.getImageName().isBlank() ? null : request.getImageName().trim();
        }
        // Musik: leerer Text entfernt sie, fehlendes Feld lässt sie unverändert.
        if (request.getSpotifyUri() != null) {
            boolean none = request.getSpotifyUri().isBlank();
            this.spotifyUri = none ? null : request.getSpotifyUri().trim();
            this.spotifyTitle = none || request.getSpotifyTitle() == null || request.getSpotifyTitle().isBlank()
                    ? null : request.getSpotifyTitle().trim();
        }
        if (request.getCuePercent() != null) {
            this.cuePercent = request.getCuePercent();
        }
        if (request.getCueSound() != null) {
            this.cueSound = blankToNull(request.getCueSound());
        }
        if (request.getEndSound() != null) {
            this.endSound = blankToNull(request.getEndSound());
        }
    }

    static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
