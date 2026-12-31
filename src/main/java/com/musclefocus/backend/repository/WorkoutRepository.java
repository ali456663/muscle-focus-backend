package com.musclefocus.backend.repository;

import com.musclefocus.backend.model.Workout;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface WorkoutRepository extends JpaRepository<Workout, Long> {
    List<Workout> findByClientIdOrderByDate(Long clientId);
}
