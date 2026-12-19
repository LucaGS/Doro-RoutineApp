package com.goaps.routine;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Builder
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RoutineChangeRequest {
    private Integer id;
    @Size(max = 100)
    private String name;
    @Size(max = 1000)
    private String description;
    @Pattern(regexp = "^#[0-9A-Fa-f]{6}$|^$")
    private String color;
    @Size(max = 16)
    private String icon;
    @Min(0)
    @Max(127)
    private Integer scheduleDays;
    @Pattern(regexp = "^([01][0-9]|2[0-3]):[0-5][0-9]$|^$")
    private String scheduleTime;
    private Boolean reminderEnabled;
    /** Spotify-Lied oder -Playlist, die während der Routine läuft, z. B. spotify:track:… Leer entfernt sie. */
    @Pattern(regexp = "^spotify:(track|playlist|album|artist|episode|show):[A-Za-z0-9]{22}$|^$")
    private String spotifyUri;
    /** Anzeigename dazu, z. B. "Lofi Beats · Playlist". */
    @Size(max = 200)
    private String spotifyTitle;
}
