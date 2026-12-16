package com.goaps.routine;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

@Builder
@Data
@AllArgsConstructor
public class RoutineChangeRequest {
    private Integer id;
    @Size(max = 100)
    private String name;
    @Size(max = 1000)
    private String description;
}
