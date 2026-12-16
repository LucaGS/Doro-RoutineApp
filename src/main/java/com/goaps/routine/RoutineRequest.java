package com.goaps.routine;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import lombok.Builder;
import lombok.Data;
@Builder
@Data
public class RoutineRequest {
    @Size(max = 100)
    private String name;
    @Size(max = 1000)
    private String description;
}
