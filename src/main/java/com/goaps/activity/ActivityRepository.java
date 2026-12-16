package com.goaps.activity;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ActivityRepository extends JpaRepository<Activity, Integer> {
    List<Activity> findAllByRoutine_Id( Integer routineId);

    Optional<Activity> findByIdAndRoutine_User_Id(Integer id, Integer userId);
}
