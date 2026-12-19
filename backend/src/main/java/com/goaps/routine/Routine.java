package com.goaps.routine;

import com.goaps.user.User;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Routine {
    @Id
    @GeneratedValue
    private Integer id;
    private String name;
    private String description;
    /** Farbe zur Unterscheidung der Routinen, als Hex-Wert wie #0F766E. */
    private String color;
    /** Kurzes Symbol (Emoji) für die Routine. */
    private String icon;
    /** Wochentage als Bitmaske: Mo=1, Di=2, Mi=4, Do=8, Fr=16, Sa=32, So=64. 0 = auf Abruf. */
    private Integer scheduleDays;
    /** Geplante Startzeit im Format HH:mm (Ortszeit des Geräts). */
    private String scheduleTime;
    /** Ob das Gerät zur Startzeit erinnern soll. */
    private Boolean reminderEnabled;
    /** Manuelle Reihenfolge in der Routinen-Liste (kleiner = weiter oben). */
    private Integer position;
    /** Spotify-Musik für die ganze Routine (URI wie spotify:playlist:…). */
    private String spotifyUri;
    private String spotifyTitle;
    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user;
}
