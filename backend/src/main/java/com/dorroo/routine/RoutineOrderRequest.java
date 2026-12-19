package com.dorroo.routine;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/** Routinen-IDs in der gewünschten Reihenfolge, oberste zuerst. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoutineOrderRequest {
    @NotNull
    @Size(max = 500)
    private List<@NotNull Integer> routineIds;
}
