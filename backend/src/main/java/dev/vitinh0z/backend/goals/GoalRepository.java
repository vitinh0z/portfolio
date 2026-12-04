package dev.vitinh0z.backend.goals;

import dev.vitinh0z.backend.shared.ApiException;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface GoalRepository extends JpaRepository<Goal, UUID> {

    Optional<Goal> findBySlug(String slug);

    boolean existsBySlug(String slug);

    default Goal porSlug(String slug) {
        return findBySlug(slug).orElseThrow(() -> ApiException.notFound("GOAL_NOT_FOUND"));
    }
}
