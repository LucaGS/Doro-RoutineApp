package com.dorroo.history;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface RoutineRunRepository extends JpaRepository<RoutineRun, Integer> {
    List<RoutineRun> findAllByUser_IdAndFinishedAtAfterOrderByFinishedAtDesc(Integer userId, Instant after);

    Optional<RoutineRun> findByIdAndUser_Id(Integer id, Integer userId);

    @Query("select coalesce(sum(r.stepsDone), 0) from RoutineRun r where r.user.id = :userId")
    long sumStepsDoneByUser(@Param("userId") Integer userId);

    long countByUser_Id(Integer userId);
}
