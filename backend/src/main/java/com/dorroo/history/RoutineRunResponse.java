package com.dorroo.history;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class RoutineRunResponse {
    private Integer id;
    private Integer routineId;
    private String routineName;
    private String routineColor;
    private String routineIcon;
    private Instant startedAt;
    private Instant finishedAt;
    private Integer plannedSeconds;
    private Integer actualSeconds;
    private Integer stepsTotal;
    private Integer stepsDone;
    private Integer stepsSkipped;
}
