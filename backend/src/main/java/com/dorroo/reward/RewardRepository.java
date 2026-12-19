package com.dorroo.reward;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RewardRepository extends JpaRepository<Reward, Integer> {
    List<Reward> findAllByUser_IdOrderByCostAsc(Integer userId);

    Optional<Reward> findByIdAndUser_Id(Integer id, Integer userId);

    long countByUser_Id(Integer userId);
}
