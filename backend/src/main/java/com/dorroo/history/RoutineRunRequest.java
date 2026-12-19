package com.dorroo.history;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoutineRunRequest {
    @NotNull
    private Integer routineId;
    @NotNull
    private Instant startedAt;
    @NotNull
    private Instant finishedAt;
    @PositiveOrZero
    @Max(7 * 24 * 3600)
    private Integer plannedSeconds;
    @PositiveOrZero
    @Max(7 * 24 * 3600)
    private Integer actualSeconds;
    @PositiveOrZero
    @Max(500)
    private Integer stepsTotal;
    @PositiveOrZero
    @Max(500)
    private Integer stepsDone;
    @PositiveOrZero
    @Max(500)
    private Integer stepsSkipped;
}
