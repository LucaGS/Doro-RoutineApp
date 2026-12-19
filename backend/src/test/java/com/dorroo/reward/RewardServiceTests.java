package com.dorroo.reward;

import com.dorroo.history.RoutineRunRepository;
import com.dorroo.user.Role;
import com.dorroo.user.User;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RewardServiceTests {
    @Mock
    private RewardRepository rewardRepository;
    @Mock
    private RewardRedemptionRepository redemptionRepository;
    @Mock
    private RoutineRunRepository runRepository;
    @InjectMocks
    private RewardService service;

    private User user;
    private Reward reward;

    @BeforeEach
    void setUp() {
        user = User.builder().id(1).email("a@example.com").role(Role.USER).build();
        reward = Reward.builder().id(7).user(user).name("Serienfolge").cost(20).build();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities()));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void redeem_WithEnoughStars_ShouldStoreRedemption() {
        when(rewardRepository.findByIdAndUser_Id(7, 1)).thenReturn(Optional.of(reward));
        when(runRepository.sumStepsDoneByUser(1)).thenReturn(30L);
        when(redemptionRepository.sumCostByUser(1)).thenReturn(0L, 20L);
        when(redemptionRepository.findTop20ByUser_IdOrderByRedeemedAtDesc(1)).thenReturn(List.of());

        RewardSummaryResponse summary = service.redeem(7);

        verify(redemptionRepository).save(any(RewardRedemption.class));
        assertEquals(10, summary.getBalance());
    }

    @Test
    void redeem_WithoutEnoughStars_ShouldFail() {
        when(rewardRepository.findByIdAndUser_Id(7, 1)).thenReturn(Optional.of(reward));
        when(runRepository.sumStepsDoneByUser(1)).thenReturn(25L);
        when(redemptionRepository.sumCostByUser(1)).thenReturn(10L);

        assertThrows(NotEnoughStarsException.class, () -> service.redeem(7));
        verify(redemptionRepository, never()).save(any());
    }

    @Test
    void redeem_OtherUsersReward_ShouldThrowNotFound() {
        when(rewardRepository.findByIdAndUser_Id(7, 1)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> service.redeem(7));
        verify(redemptionRepository, never()).save(any());
    }

    @Test
    void create_ShouldTrimNameAndDropBlankIcon() {
        when(rewardRepository.countByUser_Id(1)).thenReturn(0L);
        when(rewardRepository.save(any(Reward.class))).thenAnswer(inv -> inv.getArgument(0));

        RewardResponse response = service.create(RewardRequest.builder().name("  Eis  ").icon(" ").cost(15).build());

        assertEquals("Eis", response.getName());
        assertNull(response.getIcon());
        assertEquals(15, response.getCost());
    }
}
