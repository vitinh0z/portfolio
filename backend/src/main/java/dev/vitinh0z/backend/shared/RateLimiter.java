package dev.vitinh0z.backend.shared;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// Janela fixa em memória, por chave (normalmente o IP). Zera no reinício,
// e tudo bem: serve para segurar abuso, não para contabilidade.
public class RateLimiter {

    private static final int MAX_CHAVES = 10_000;

    private final int limite;
    private final Duration janela;
    private final Clock clock;
    private final Map<String, Janela> janelas = new ConcurrentHashMap<>();

    public RateLimiter(int limite, Duration janela, Clock clock) {
        this.limite = limite;
        this.janela = janela;
        this.clock = clock;
    }

    public boolean tentar(String chave) {
        Instant agora = clock.instant();
        Janela atual = janelas.compute(chave, (k, j) -> j == null || j.expirou(agora)
                ? new Janela(agora.plus(janela), 1)
                : new Janela(j.expiraEm(), j.usos() + 1));
        if (janelas.size() > MAX_CHAVES) {
            janelas.values().removeIf(j -> j.expirou(agora));
        }
        return atual.usos() <= limite;
    }

    private record Janela(Instant expiraEm, int usos) {
        boolean expirou(Instant agora) {
            return !agora.isBefore(expiraEm);
        }
    }
}
