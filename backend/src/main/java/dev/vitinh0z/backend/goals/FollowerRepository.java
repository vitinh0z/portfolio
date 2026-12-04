package dev.vitinh0z.backend.goals;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FollowerRepository extends JpaRepository<Follower, UUID> {

    Optional<Follower> findByGoalAndEmail(Goal goal, String email);

    Optional<Follower> findByConfirmTokenHash(String confirmTokenHash);

    List<Follower> findByGoalAndConfirmedAtIsNotNull(Goal goal);

    long countByGoalAndConfirmedAtIsNotNull(Goal goal);
}
