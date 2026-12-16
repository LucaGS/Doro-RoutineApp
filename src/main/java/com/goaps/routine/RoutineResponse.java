package com.goaps.routine;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
@Builder
@Data
@AllArgsConstructor
public class RoutineResponse {
    private Integer id;
    private String name;
    private String description;
    private String color;
    private String icon;
    private Integer scheduleDays;
    private String scheduleTime;
    private Boolean reminderEnabled;
}
