package com.dorroo.reward;

import com.dorroo.common.InvalidRequestException;
import com.dorroo.history.RoutineRunRepository;
import com.dorroo.user.CurrentUser;
import com.dorroo.user.User;
import jakarta.persistence.EntityNotFoundException;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@AllArgsConstructor
@Service
public class RewardService {
    static final int MAX_REWARDS = 50;

    private final RewardRepository rewardRepository;
    private final RewardRedemptionRepository redemptionRepository;
    private final RoutineRunRepository runRepository;

    public List<RewardResponse> list() {
        return rewardRepository.findAllByUser_IdOrderByCostAsc(CurrentUser.get().getId()).stream()
                .map(RewardService::toResponse)
                .toList();
    }

    public RewardResponse create(RewardRequest request) {
        User user = CurrentUser.get();
        if (rewardRepository.countByUser_Id(user.getId()) >= MAX_REWARDS) {
            throw new InvalidRequestException("Zu viele Belohnungen");
        }
        Reward reward = Reward.builder()
                .user(user)
                .name(request.getName().trim())
                .icon(blankToNull(request.getIcon()))
                .cost(request.getCost())
                .build();
        return toResponse(rewardRepository.save(reward));
    }

    public RewardResponse update(int id, RewardRequest request) {
        Reward reward = getOwned(id);
        reward.setName(request.getName().trim());
        reward.setIcon(blankToNull(request.getIcon()));
        reward.setCost(request.getCost());
        return toResponse(rewardRepository.save(reward));
    }

    public void delete(int id) {
        rewardRepository.delete(getOwned(id));
    }

    @Transactional
    public RewardSummaryResponse redeem(int id) {
        User user = CurrentUser.get();
        Reward reward = getOwned(id);
        if (balance(user.getId()) < reward.getCost()) {
            throw new NotEnoughStarsException();
        }
        redemptionRepository.save(RewardRedemption.builder()
                .user(user)
                .rewardName(reward.getName())
                .rewardIcon(reward.getIcon())
                .cost(reward.getCost())
                .redeemedAt(Instant.now())
                .build());
        return summary();
    }

    public RewardSummaryResponse summary() {
        Integer userId = CurrentUser.get().getId();
        long earned = runRepository.sumStepsDoneByUser(userId);
        long spent = redemptionRepository.sumCostByUser(userId);
        return RewardSummaryResponse.builder()
                .earned(earned)
                .spent(spent)
                .balance(Math.max(0, earned - spent))
                .recentRedemptions(redemptionRepository.findTop20ByUser_IdOrderByRedeemedAtDesc(userId).stream()
                        .map(r -> RewardSummaryResponse.Redemption.builder()
                                .id(r.getId())
                                .rewardName(r.getRewardName())
                                .rewardIcon(r.getRewardIcon())
                                .cost(r.getCost())
                                .redeemedAt(r.getRedeemedAt())
                                .build())
                        .toList())
                .build();
    }

    private long balance(Integer userId) {
        return runRepository.sumStepsDoneByUser(userId) - redemptionRepository.sumCostByUser(userId);
    }

    private Reward getOwned(int id) {
        return rewardRepository.findByIdAndUser_Id(id, CurrentUser.get().getId())
                .orElseThrow(() -> new EntityNotFoundException("Reward not found"));
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    static RewardResponse toResponse(Reward reward) {
        return RewardResponse.builder()
                .id(reward.getId())
                .name(reward.getName())
                .icon(reward.getIcon())
                .cost(reward.getCost())
                .build();
    }
}
