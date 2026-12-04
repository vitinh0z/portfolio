package dev.vitinh0z.backend.ctf;

import dev.vitinh0z.backend.shared.ApiException;
import dev.vitinh0z.backend.shared.ClientIp;
import dev.vitinh0z.backend.shared.RateLimiter;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Map;

// Jogador, envio de flag, dicas e placar. O jogador se identifica pelo header X-Jogador.
@RestController
@RequestMapping("/ctf")
public class PlacarController {

    public record Entrada(String apelido) {
    }

    public record Envio(String flag) {
    }

    private final Placar placar;
    private final RateLimiter limiteEntrada;
    private final RateLimiter limiteEnvio;

    public PlacarController(Placar placar, Clock clock) {
        this.placar = placar;
        this.limiteEntrada = new RateLimiter(5, Duration.ofHours(1), clock);
        this.limiteEnvio = new RateLimiter(30, Duration.ofMinutes(1), clock);
    }

    @PostMapping("/jogadores")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, String> entrar(@RequestBody Entrada entrada, HttpServletRequest request) {
        limitar(limiteEntrada, request);
        return Map.of("token", placar.entrar(entrada.apelido()));
    }

    @PostMapping("/flags")
    public Placar.Resultado enviar(@RequestHeader(value = "X-Jogador", required = false) String token,
                                   @RequestBody Envio envio, HttpServletRequest request) {
        limitar(limiteEnvio, request);
        return placar.enviar(token, envio.flag() == null ? "" : envio.flag());
    }

    @PostMapping("/dicas/{desafio}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void dica(@RequestHeader(value = "X-Jogador", required = false) String token, @PathVariable int desafio) {
        placar.usarDica(token, desafio);
    }

    @GetMapping("/eu")
    public Placar.Eu eu(@RequestHeader(value = "X-Jogador", required = false) String token) {
        return placar.eu(token);
    }

    @GetMapping("/placar")
    public List<Placar.Posicao> ranking() {
        return placar.ranking();
    }

    private static void limitar(RateLimiter limite, HttpServletRequest request) {
        if (!limite.tentar(ClientIp.de(request))) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMITED");
        }
    }
}
