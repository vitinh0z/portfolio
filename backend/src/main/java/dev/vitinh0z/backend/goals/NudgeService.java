package dev.vitinh0z.backend.goals;

import dev.vitinh0z.backend.mail.Avisos;
import dev.vitinh0z.backend.shared.ApiException;
import dev.vitinh0z.backend.shared.Hasher;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class NudgeService {

    private final GoalRepository goals;
    private final NudgeRepository nudges;
    private final Avisos avisos;
    private final Hasher hasher;
    private final Clock clock;
    private final String emailDono;

    public NudgeService(GoalRepository goals, NudgeRepository nudges, Avisos avisos, Hasher hasher,
                        Clock clock, @Value("${app.owner-email:}") String emailDono) {
        this.goals = goals;
        this.nudges = nudges;
        this.avisos = avisos;
        this.hasher = hasher;
        this.clock = clock;
        this.emailDono = emailDono;
    }

    // Uma cobrança por IP, por meta, por dia. O unique da tabela segura cliques simultâneos.
    @Transactional
    public void cobrar(String slug, String ip) {
        Goal goal = goals.porSlug(slug);
        if (!goal.aberta()) {
            throw new ApiException(HttpStatus.CONFLICT, "GOAL_CLOSED");
        }
        LocalDate hoje = LocalDate.now(clock);
        String ipHash = hasher.hmac("cobranca:" + ip);
        if (nudges.existsByGoalAndIpHashAndDay(goal, ipHash, hoje)) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "NUDGE_LIMIT");
        }
        try {
            nudges.saveAndFlush(new Nudge(goal, ipHash, hoje, clock.instant()));
        } catch (DataIntegrityViolationException cliqueSimultaneo) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "NUDGE_LIMIT");
        }
    }

    // Segunda às 9h: um e-mail só com as cobranças da semana, em vez de um aviso por clique.
    @Scheduled(cron = "0 0 9 * * MON", zone = "America/Sao_Paulo")
    @Transactional(readOnly = true)
    public void resumoSemanal() {
        List<NudgeRepository.PorMeta> semana = nudges.contarDesde(clock.instant().minus(Duration.ofDays(7)));
        if (emailDono.isBlank() || semana.isEmpty()) {
            return;
        }
        String linhas = semana.stream()
                .map(m -> m.total() + " × " + m.title())
                .collect(Collectors.joining("\n"));
        avisos.resumoDeCobrancas(emailDono, "Cobranças dos últimos 7 dias:\n\n" + linhas + "\n");
    }
}
