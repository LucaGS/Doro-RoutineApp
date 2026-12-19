package com.dorroo.reward;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class RewardResponse {
    private Integer id;
    private String name;
    private String icon;
    private Integer cost;
}
