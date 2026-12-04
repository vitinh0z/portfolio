package dev.vitinh0z.backend.goals;

import dev.vitinh0z.backend.shared.ApiException;
import dev.vitinh0z.backend.shared.ClientIp;
import dev.vitinh0z.backend.shared.RateLimiter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;
import java.time.Duration;
import java.util.List;

// Endpoints públicos: ver metas, seguir e cobrar.
@RestController
public class GoalController {

    public record PedidoSeguir(@NotBlank @Email @Size(max = 254) String email) {
    }

    public record Token(@NotBlank @Size(max = 200) String token) {
    }

    private final GoalViews views;
    private final FollowService follows;
    private final NudgeService nudges;
    private final RateLimiter limiteSeguir;

    public GoalController(GoalViews views, FollowService follows, NudgeService nudges, Clock clock) {
        this.views = views;
        this.follows = follows;
        this.nudges = nudges;
        this.limiteSeguir = new RateLimiter(5, Duration.ofHours(1), clock);
    }

    @GetMapping("/goals")
    public List<GoalViews.Resumo> lista() {
        return views.lista();
    }

    @GetMapping("/goals/{slug}")
    public GoalViews.Detalhe detalhe(@PathVariable String slug) {
        return views.detalhe(slug);
    }

    @PostMapping("/goals/{slug}/followers")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void seguir(@PathVariable String slug, @Valid @RequestBody PedidoSeguir pedido,
                       HttpServletRequest request) {
        if (!limiteSeguir.tentar(ClientIp.de(request))) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMITED");
        }
        try {
            follows.seguir(slug, pedido.email());
        } catch (DataIntegrityViolationException pedidoSimultaneo) {
            // Dois pedidos iguais ao mesmo tempo: o outro já foi gravado. Resposta igual, como sempre.
        }
    }

    @PostMapping("/followers/confirm")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void confirmar(@Valid @RequestBody Token token) {
        follows.confirmar(token.token());
    }

    @PostMapping("/followers/unsubscribe")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void descadastrar(@Valid @RequestBody Token token) {
        follows.descadastrar(token.token());
    }

    // Exige JSON: força o preflight de CORS, então outro site não consegue cobrar pelo visitante dele.
    @PostMapping(value = "/goals/{slug}/nudges", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cobrar(@PathVariable String slug, HttpServletRequest request) {
        nudges.cobrar(slug, ClientIp.de(request));
    }
}
