package com.dorroo.reward;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface RewardRedemptionRepository extends JpaRepository<RewardRedemption, Integer> {
    @Query("select coalesce(sum(r.cost), 0) from RewardRedemption r where r.user.id = :userId")
    long sumCostByUser(@Param("userId") Integer userId);

    List<RewardRedemption> findTop20ByUser_IdOrderByRedeemedAtDesc(Integer userId);
}
