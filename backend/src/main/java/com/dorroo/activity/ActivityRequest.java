package com.dorroo.activity;

import com.fasterxml.jackson.annotation.JsonAlias;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Builder
@NoArgsConstructor
@AllArgsConstructor
@Data
public class ActivityRequest {
    private Integer routineId;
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
    @JsonAlias("imageName")
    @Size(max = 255)
    private String imgName;
    /** Zeitpunkt des Zwischentons in Prozent der Dauer (5–95); fehlt = 75. */
    @Min(5)
    @Max(95)
    private Integer cuePercent;
    /** Ton-ID für den Zwischenton; fehlt oder leer = Einstellung der App. */
    @Size(max = 32)
    private String cueSound;
    /** Ton-ID für das Zeitende; fehlt oder leer = Einstellung der App. */
    @Size(max = 32)
    private String endSound;
}
