package dev.vitinh0z.backend.goals;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;

// Guarda dado pessoal só enquanto ele serve para alguma coisa (LGPD, minimização):
// pedido de "seguir" não confirmado some quando o link expira, e o hash do IP
// da cobrança some quando o dia do limite passa.
@Service
@Transactional
public class LimpezaDePrivacidade {

    private final FollowerRepository followers;
    private final NudgeRepository nudges;
    private final Clock clock;

    public LimpezaDePrivacidade(FollowerRepository followers, NudgeRepository nudges, Clock clock) {
        this.followers = followers;
        this.nudges = nudges;
        this.clock = clock;
    }

    @Scheduled(cron = "0 30 3 * * *", zone = "America/Sao_Paulo")
    public void limpar() {
        limpar(clock.instant(), LocalDate.now(clock));
    }

    void limpar(Instant agora, LocalDate hoje) {
        followers.apagarNaoConfirmadosAntesDe(agora.minus(FollowService.VALIDADE_CONFIRMACAO));
        nudges.esquecerIpsAntesDe(hoje);
    }
}
