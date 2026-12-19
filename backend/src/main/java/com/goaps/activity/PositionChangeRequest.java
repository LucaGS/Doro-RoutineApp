package com.goaps.activity;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class PositionChangeRequest {
    private int activityId;
    @PositiveOrZero
    @Max(10000)
    private int position;
}
