package com.dorroo.reward;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.List;

@Data
@Builder
public class RewardSummaryResponse {
    /** Verdiente Sterne: ein Stern pro erledigtem Schritt. */
    private long earned;
    private long spent;
    private long balance;
    private List<Redemption> recentRedemptions;

    @Data
    @Builder
    public static class Redemption {
        private Integer id;
        private String rewardName;
        private String rewardIcon;
        private Integer cost;
        private Instant redeemedAt;
    }
}
