package com.goaps.activity;

import jakarta.validation.constraints.Pattern;
import com.fasterxml.jackson.annotation.JsonAlias;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import lombok.Data;

@Data
public class ActivityChangeRequest {
    private Integer id;
    @Size(max = 100)
    private String name;
    @Size(max = 1000)
    private String description;
    @PositiveOrZero
    @Max(1440)
    private Integer duration;
    @PositiveOrZero
    @Max(10000)
    private Integer position;
    @Size(max = 16)
    private String icon;
    /** Die App schickt "imgName", ältere Stände "imageName". */
    @JsonAlias("imgName")
    @Size(max = 255)
    private String imageName;
    /** Spotify-Lied oder -Playlist, die während der Routine läuft, z. B. spotify:track:… Leer entfernt sie. */
    @Pattern(regexp = "^spotify:(track|playlist|album|artist|episode|show):[A-Za-z0-9]{22}$|^$")
    private String spotifyUri;
    /** Anzeigename dazu, z. B. "Lofi Beats · Playlist". */
    @Size(max = 200)
    private String spotifyTitle;
    /** Zeitpunkt des Zwischentons in Prozent der Dauer (5–95); nicht mitgeschickt = unverändert. */
    @Min(5)
    @Max(95)
    private Integer cuePercent;
    /** Ton-ID für den Zwischenton; leer = Einstellung der App, nicht mitgeschickt = unverändert. */
    @Size(max = 32)
    private String cueSound;
    /** Ton-ID für das Zeitende; leer = Einstellung der App, nicht mitgeschickt = unverändert. */
    @Size(max = 32)
    private String endSound;
}