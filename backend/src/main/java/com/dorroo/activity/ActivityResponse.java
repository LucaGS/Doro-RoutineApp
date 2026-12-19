package com.dorroo.activity;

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
    private Integer cuePercent;
    private String cueSound;
    private String endSound;
}
