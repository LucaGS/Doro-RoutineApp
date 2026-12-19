package com.dorroo.reward;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RewardRequest {
    @NotBlank
    @Size(max = 100)
    private String name;
    @Size(max = 16)
    private String icon;
    @NotNull
    @Min(1)
    @Max(10000)
    private Integer cost;
}
