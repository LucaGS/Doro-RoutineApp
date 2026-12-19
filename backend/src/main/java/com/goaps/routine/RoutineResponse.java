package com.goaps.routine;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
@Builder
@Data
@AllArgsConstructor
public class RoutineResponse {
    private Integer id;
    private String name;
    private String description;
    private String color;
    private String icon;
    private Integer scheduleDays;
    private String scheduleTime;
    private Boolean reminderEnabled;
    /** Manuelle Reihenfolge in der Liste. */
    private Integer position;
    /** Anzahl der Schritte (Aktivitäten). */
    private Integer activityCount;
    /** Summe der geplanten Dauer aller Schritte in Minuten. */
    private Integer totalDuration;
    /** Spotify-Musik, die während der Routine bzw. des Schritts läuft. */
    private String spotifyUri;
    private String spotifyTitle;
}
