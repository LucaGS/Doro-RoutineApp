package com.goaps.activity;

import com.fasterxml.jackson.annotation.JsonAlias;

import jakarta.validation.constraints.Max;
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
}