package dev.vitinh0z.backend.goals;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CheckInRepository extends JpaRepository<CheckIn, UUID> {

    List<CheckIn> findTop50ByGoalOrderByCreatedAtDesc(Goal goal);
}
