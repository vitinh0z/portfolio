package dev.vitinh0z.backend.shared;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class RateLimiterTest {

    private static class Relogio extends Clock {
        Instant agora = Instant.parse("2026-12-04T12:00:00Z");

        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return agora; }
    }

    private final Relogio relogio = new Relogio();
    private final RateLimiter limiter = new RateLimiter(2, Duration.ofMinutes(1), relogio);

    @Test
    void passaDoLimite_bloqueia() {
        assertThat(limiter.tentar("ip")).isTrue();
        assertThat(limiter.tentar("ip")).isTrue();
        assertThat(limiter.tentar("ip")).isFalse();
    }

    @Test
    void chavesDiferentes_naoSeMisturam() {
        limiter.tentar("a");
        limiter.tentar("a");
        assertThat(limiter.tentar("b")).isTrue();
    }

    @Test
    void depoisDaJanela_liberaDeNovo() {
        limiter.tentar("ip");
        limiter.tentar("ip");
        relogio.agora = relogio.agora.plus(Duration.ofMinutes(1));
        assertThat(limiter.tentar("ip")).isTrue();
    }

    @Test
    void muitasChavesNovas_recusaEmVezDeCrescer() {
        RateLimiter generoso = new RateLimiter(100, Duration.ofMinutes(1), relogio);
        for (int i = 0; i < RateLimiter.MAX_CHAVES; i++) {
            generoso.tentar("ip-" + i);
        }
        assertThat(generoso.tentar("ip-novo")).isFalse();
        assertThat(generoso.tentar("ip-1")).isTrue(); // quem já estava continua sendo atendido

        relogio.agora = relogio.agora.plus(Duration.ofMinutes(1));
        assertThat(generoso.tentar("ip-novo")).isTrue(); // as janelas venceram e liberaram espaço
    }
}
