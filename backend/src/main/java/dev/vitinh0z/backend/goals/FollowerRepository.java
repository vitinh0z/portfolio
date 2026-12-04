package dev.vitinh0z.backend.goals;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FollowerRepository extends JpaRepository<Follower, UUID> {

    Optional<Follower> findByGoalAndEmail(Goal goal, String email);

    Optional<Follower> findByConfirmTokenHash(String confirmTokenHash);

    List<Follower> findByGoalAndConfirmedAtIsNotNull(Goal goal);

    long countByGoalAndConfirmedAtIsNotNull(Goal goal);

    @Modifying
    @Query("delete from Follower f where f.confirmedAt is null and f.confirmationSentAt < :limite")
    int apagarNaoConfirmadosAntesDe(Instant limite);
}
