package dev.vitinh0z.backend.goals;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface NudgeRepository extends JpaRepository<Nudge, UUID> {

    boolean existsByGoalAndIpHashAndDay(Goal goal, String ipHash, LocalDate day);

    long countByGoal(Goal goal);

    record PorMeta(String title, long total) {
    }

    @Query("""
            select new dev.vitinh0z.backend.goals.NudgeRepository$PorMeta(n.goal.title, count(n))
            from Nudge n where n.createdAt >= :desde
            group by n.goal.title order by count(n) desc
            """)
    List<PorMeta> contarDesde(Instant desde);
}
