package com.goaps.activity;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import lombok.Builder;
import lombok.Data;

@Builder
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
}
