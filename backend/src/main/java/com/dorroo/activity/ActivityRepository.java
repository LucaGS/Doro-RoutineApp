package com.dorroo.activity;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ActivityRepository extends JpaRepository<Activity, Integer> {
    List<Activity> findAllByRoutine_Id( Integer routineId);

    /** Je Routine des Benutzers: [routineId, Anzahl Schritte, Summe Dauer]. */
    @Query("select a.routine.id, count(a), coalesce(sum(a.duration), 0) from Activity a "
            + "where a.routine.user.id = :userId group by a.routine.id")
    List<Object[]> summarizeByRoutineForUser(@Param("userId") Integer userId);

    Optional<Activity> findByIdAndRoutine_User_Id(Integer id, Integer userId);
}
