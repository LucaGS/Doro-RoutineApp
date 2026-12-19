package com.dorroo.routine;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RoutineRepository  extends JpaRepository<Routine, Integer> {
    List<Routine> findAllByUser_Id(Integer userId);

    Optional<Routine> findByIdAndUser_Id(Integer id, Integer userId);
}
