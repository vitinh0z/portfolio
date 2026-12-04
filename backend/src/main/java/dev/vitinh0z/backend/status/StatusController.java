package dev.vitinh0z.backend.status;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.sql.DataSource;
import java.lang.management.ManagementFactory;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Arrays;

// Números ao vivo para a página "como este site funciona". Escolhidos a dedo:
// nada de /actuator público, que é uma falha clássica.
@RestController
public class StatusController {

    public record Versao(String commit, String builtAt) {
    }

    public record Testes(Integer count, Double coverage) {
    }

    public record Status(long uptimeSeconds, Versao version, TrafficStats.Latencia latency,
                         long requests24h, long[] requestsPerHour, String database, Testes tests) {
    }

    private final TrafficStats stats;
    private final DataSource dataSource;
    private final Versao versao;
    private final Testes testes;

    // Commit, data, testes e cobertura entram na imagem pelo CI (ver backend.yml).
    public StatusController(TrafficStats stats, DataSource dataSource,
                            @Value("${app.build.commit:dev}") String commit,
                            @Value("${app.build.built-at:}") String builtAt,
                            @Value("${app.build.tests:#{null}}") Integer testes,
                            @Value("${app.build.coverage:#{null}}") Double cobertura) {
        this.stats = stats;
        this.dataSource = dataSource;
        this.versao = new Versao(commit, builtAt.isBlank() ? null : builtAt);
        this.testes = new Testes(testes, cobertura);
    }

    @GetMapping("/status")
    public ResponseEntity<Status> status() {
        long[] porHora = stats.porHora();
        Status status = new Status(
                ManagementFactory.getRuntimeMXBean().getUptime() / 1000,
                versao,
                stats.latencia(),
                Arrays.stream(porHora).sum(),
                porHora,
                banco(),
                testes);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(status);
    }

    private String banco() {
        try (Connection conexao = dataSource.getConnection()) {
            return conexao.isValid(2) ? "ok" : "erro";
        } catch (SQLException e) {
            return "erro";
        }
    }
}
