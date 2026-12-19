package com.goaps.activity;

import jakarta.persistence.criteria.CriteriaBuilder;
import lombok.Builder;
import lombok.Data;

@Builder
@Data
public class ActivityResponse {
    private Integer id;
    private String name;
    private String description;
    private Integer duration;
    private Integer position;
    private String icon;
    private String imageName;
    /** Spotify-Musik, die während der Routine bzw. des Schritts läuft. */
    private String spotifyUri;
    private String spotifyTitle;
    private Integer cuePercent;
    private String cueSound;
    private String endSound;
}
