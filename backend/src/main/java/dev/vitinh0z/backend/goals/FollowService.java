package dev.vitinh0z.backend.goals;

import dev.vitinh0z.backend.mail.Avisos;
import dev.vitinh0z.backend.shared.ApiException;
import dev.vitinh0z.backend.shared.Cripto;
import dev.vitinh0z.backend.shared.DepoisDoCommit;
import dev.vitinh0z.backend.shared.Hasher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

// Seguir com confirmação por e-mail. A resposta de seguir() é sempre a mesma,
// então ninguém descobre pela API quem já segue uma meta.
@Service
public class FollowService {

    static final Duration VALIDADE_CONFIRMACAO = Duration.ofHours(48);
    static final Duration INTERVALO_REENVIO = Duration.ofMinutes(10);

    private final GoalRepository goals;
    private final FollowerRepository followers;
    private final Avisos avisos;
    private final Hasher hasher;
    private final Clock clock;

    public FollowService(GoalRepository goals, FollowerRepository followers,
                         Avisos avisos, Hasher hasher, Clock clock) {
        this.goals = goals;
        this.followers = followers;
        this.avisos = avisos;
        this.hasher = hasher;
        this.clock = clock;
    }

    @Transactional
    public void seguir(String slug, String email) {
        Goal goal = goals.porSlug(slug);
        String normalizado = email.trim().toLowerCase(Locale.ROOT);
        Follower follower = followers.findByGoalAndEmail(goal, normalizado)
                .orElseGet(() -> new Follower(goal, normalizado));
        Instant agora = clock.instant();
        if (follower.confirmado() || reenvioCedoDemais(follower, agora)) {
            return;
        }
        String token = Cripto.novoToken();
        follower.aguardarConfirmacao(Cripto.sha256(token), agora);
        followers.save(follower);
        String titulo = goal.getTitle();
        DepoisDoCommit.executar(() -> avisos.confirmarSeguir(normalizado, titulo, token));
    }

    @Transactional
    public void confirmar(String token) {
        Follower follower = followers.findByConfirmTokenHash(Cripto.sha256(token))
                .filter(f -> !f.confirmacaoExpirou(VALIDADE_CONFIRMACAO, clock.instant()))
                .orElseThrow(() -> ApiException.notFound("INVALID_TOKEN"));
        follower.confirmar(clock.instant());
    }

    // O token de descadastro é "id.hmac(id)": não precisa ficar guardado,
    // e vale para sempre, como todo link de descadastro deve valer.
    @Transactional
    public void descadastrar(String token) {
        UUID id = idDoTokenDescadastro(token);
        followers.deleteById(id);
    }

    @Transactional(readOnly = true)
    public List<Avisos.Destinatario> destinatarios(Goal goal) {
        return followers.findByGoalAndConfirmedAtIsNotNull(goal).stream()
                .map(f -> new Avisos.Destinatario(f.getEmail(), tokenDescadastro(f.getId())))
                .toList();
    }

    String tokenDescadastro(UUID id) {
        return id + "." + hasher.hmac("descadastro:" + id);
    }

    private UUID idDoTokenDescadastro(String token) {
        String[] partes = token.split("\\.", 2);
        try {
            UUID id = UUID.fromString(partes[0]);
            if (partes.length == 2 && hasher.confere("descadastro:" + id, partes[1])) {
                return id;
            }
        } catch (IllegalArgumentException ignorado) {
            // cai no erro abaixo
        }
        throw ApiException.notFound("INVALID_TOKEN");
    }

    private boolean reenvioCedoDemais(Follower follower, Instant agora) {
        return follower.getId() != null && follower.enviadoHaMenosDe(INTERVALO_REENVIO, agora);
    }
}
