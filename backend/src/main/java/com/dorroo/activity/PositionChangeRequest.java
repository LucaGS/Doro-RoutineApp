package com.dorroo.activity;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Jackson braucht den leeren Konstruktor, um den Request-Body zu lesen. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PositionChangeRequest {
    private int activityId;
    @PositiveOrZero
    @Max(10000)
    private int position;
}
