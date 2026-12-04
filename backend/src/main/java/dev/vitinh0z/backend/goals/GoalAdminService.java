package dev.vitinh0z.backend.goals;

import dev.vitinh0z.backend.mail.Avisos;
import dev.vitinh0z.backend.shared.ApiException;
import dev.vitinh0z.backend.shared.DepoisDoCommit;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.UUID;

// O que só o dono faz: criar e editar metas, etapas e check-ins.
@Service
@Transactional
public class GoalAdminService {

    public record NovaMeta(String slug, String title, String description, LocalDate dueDate) {
    }

    // Campo nulo = não mexe.
    public record Edicao(String title, String description, GoalStatus status,
                         LocalDate dueDate, String finalNote) {
    }

    private final GoalRepository goals;
    private final CheckInRepository checkIns;
    private final FollowService follows;
    private final Avisos avisos;
    private final Clock clock;

    public GoalAdminService(GoalRepository goals, CheckInRepository checkIns,
                            FollowService follows, Avisos avisos, Clock clock) {
        this.goals = goals;
        this.checkIns = checkIns;
        this.follows = follows;
        this.avisos = avisos;
        this.clock = clock;
    }

    public void criar(NovaMeta nova) {
        if (goals.existsBySlug(nova.slug())) {
            throw new ApiException(HttpStatus.CONFLICT, "SLUG_TAKEN");
        }
        String descricao = nova.description() == null ? "" : nova.description();
        goals.save(new Goal(nova.slug(), nova.title(), descricao, nova.dueDate(), clock.instant()));
    }

    public void editar(String slug, Edicao edicao) {
        Goal goal = goals.porSlug(slug);
        if (edicao.title() != null) goal.setTitle(edicao.title());
        if (edicao.description() != null) goal.setDescription(edicao.description());
        if (edicao.status() != null) goal.setStatus(edicao.status());
        if (edicao.status() == GoalStatus.EM_ANDAMENTO) goal.setFinalNote(null); // reaberta: a nota de encerramento sai
        if (edicao.dueDate() != null) goal.setDueDate(edicao.dueDate());
        if (edicao.finalNote() != null) goal.setFinalNote(edicao.finalNote());
    }

    public UUID novaEtapa(String slug, String texto) {
        Step step = goals.porSlug(slug).novaEtapa(texto);
        goals.flush();
        return step.getId();
    }

    public void marcarEtapa(String slug, UUID stepId, boolean feita) {
        goals.porSlug(slug).getSteps().stream()
                .filter(s -> s.getId().equals(stepId))
                .findFirst()
                .orElseThrow(() -> ApiException.notFound("STEP_NOT_FOUND"))
                .marcar(feita, clock.instant());
    }

    public void checkIn(String slug, String texto) {
        Goal goal = goals.porSlug(slug);
        checkIns.save(new CheckIn(goal, texto, clock.instant()));
        var destinatarios = follows.destinatarios(goal);
        String titulo = goal.getTitle();
        String slugDaMeta = goal.getSlug();
        DepoisDoCommit.executar(() -> avisos.novoCheckIn(titulo, slugDaMeta, texto, destinatarios));
    }
}
