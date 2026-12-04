package dev.vitinh0z.backend.status;

import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;

// Requisições por hora (últimas 24 h) e latência da última hora, só em memória.
// Zera quando a API reinicia; a página avisa isso.
@Component
public class TrafficStats {

    static final int HORAS = 24;
    private static final Duration JANELA_LATENCIA = Duration.ofHours(1);
    private static final int MAX_AMOSTRAS = 20_000;

    public record Latencia(Long p50Ms, Long p95Ms, int amostras) {
    }

    private record Amostra(Instant quando, long ms) {
    }

    private final Clock clock;
    private final long[] contagem = new long[HORAS];
    private final long[] horaDoBalde = new long[HORAS];
    private final Deque<Amostra> amostras = new ArrayDeque<>();

    public TrafficStats(Clock clock) {
        this.clock = clock;
    }

    public synchronized void registrar(Duration duracao) {
        Instant agora = clock.instant();
        long hora = horaDe(agora);
        int balde = (int) (hora % HORAS);
        if (horaDoBalde[balde] != hora) {
            horaDoBalde[balde] = hora;
            contagem[balde] = 0;
        }
        contagem[balde]++;
        amostras.addLast(new Amostra(agora, duracao.toMillis()));
        if (amostras.size() > MAX_AMOSTRAS) {
            amostras.removeFirst();
        }
    }

    // Da hora mais antiga para a atual.
    public synchronized long[] porHora() {
        long agora = horaDe(clock.instant());
        long[] serie = new long[HORAS];
        for (int i = 0; i < HORAS; i++) {
            long hora = agora - (HORAS - 1 - i);
            int balde = (int) (hora % HORAS);
            serie[i] = horaDoBalde[balde] == hora ? contagem[balde] : 0;
        }
        return serie;
    }

    public synchronized Latencia latencia() {
        Instant limite = clock.instant().minus(JANELA_LATENCIA);
        while (!amostras.isEmpty() && amostras.peekFirst().quando().isBefore(limite)) {
            amostras.removeFirst();
        }
        long[] ms = amostras.stream().mapToLong(Amostra::ms).sorted().toArray();
        if (ms.length == 0) {
            return new Latencia(null, null, 0);
        }
        return new Latencia(percentil(ms, 0.50), percentil(ms, 0.95), ms.length);
    }

    // Nearest-rank: o menor valor que cobre p das amostras.
    private static long percentil(long[] ordenados, double p) {
        int posicao = (int) Math.ceil(p * ordenados.length) - 1;
        return ordenados[Math.max(posicao, 0)];
    }

    private static long horaDe(Instant instante) {
        return instante.getEpochSecond() / 3600;
    }
}
