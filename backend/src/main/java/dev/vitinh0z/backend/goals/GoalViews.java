package dev.vitinh0z.backend.goals;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

// O que o visitante vê. Só leitura.
@Service
@Transactional(readOnly = true)
public class GoalViews {

    public record Resumo(String slug, String title, GoalStatus status, LocalDate dueDate,
                         int stepsDone, int stepsTotal, long followers, long nudges) {
    }

    public record Etapa(UUID id, String text, Instant doneAt) {
    }

    public record Registro(String text, Instant createdAt) {
    }

    public record Detalhe(Resumo resumo, String description, String finalNote,
                          List<Etapa> steps, List<Registro> checkIns) {
    }

    // Abertas primeiro; dentro de cada grupo, as mais novas primeiro.
    private static final Comparator<Goal> ORDEM = Comparator
            .comparing((Goal g) -> !g.aberta())
            .thenComparing(Goal::getCreatedAt, Comparator.reverseOrder());

    private final GoalRepository goals;
    private final CheckInRepository checkIns;
    private final FollowerRepository followers;
    private final NudgeRepository nudges;

    public GoalViews(GoalRepository goals, CheckInRepository checkIns,
                     FollowerRepository followers, NudgeRepository nudges) {
        this.goals = goals;
        this.checkIns = checkIns;
        this.followers = followers;
        this.nudges = nudges;
    }

    public List<Resumo> lista() {
        return goals.findAll().stream().sorted(ORDEM).map(this::resumo).toList();
    }

    public Detalhe detalhe(String slug) {
        Goal goal = goals.porSlug(slug);
        List<Etapa> etapas = goal.getSteps().stream()
                .map(s -> new Etapa(s.getId(), s.getText(), s.getDoneAt()))
                .toList();
        List<Registro> registros = checkIns.findTop50ByGoalOrderByCreatedAtDesc(goal).stream()
                .map(c -> new Registro(c.getText(), c.getCreatedAt()))
                .toList();
        return new Detalhe(resumo(goal), goal.getDescription(), goal.getFinalNote(), etapas, registros);
    }

    private Resumo resumo(Goal goal) {
        return new Resumo(goal.getSlug(), goal.getTitle(), goal.getStatus(), goal.getDueDate(),
                goal.etapasFeitas(), goal.getSteps().size(),
                followers.countByGoalAndConfirmedAtIsNotNull(goal), nudges.countByGoal(goal));
    }
}
