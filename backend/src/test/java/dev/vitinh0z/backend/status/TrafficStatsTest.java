package dev.vitinh0z.backend.status;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class TrafficStatsTest {

    private static class Relogio extends Clock {
        Instant agora = Instant.parse("2026-12-04T12:30:00Z");

        void avancar(Duration d) { agora = agora.plus(d); }
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return agora; }
    }

    private final Relogio relogio = new Relogio();
    private final TrafficStats stats = new TrafficStats(relogio);

    @Test
    void semRequisicoes_latenciaVazia() {
        assertThat(stats.latencia()).isEqualTo(new TrafficStats.Latencia(null, null, 0));
        assertThat(stats.porHora()).hasSize(24).containsOnly(0L);
    }

    @Test
    void percentisPorPosicao() {
        for (int ms = 1; ms <= 100; ms++) {
            stats.registrar(Duration.ofMillis(ms));
        }
        assertThat(stats.latencia()).isEqualTo(new TrafficStats.Latencia(50L, 95L, 100));
    }

    @Test
    void latenciaEsqueceAmostrasDeMaisDeUmaHora() {
        stats.registrar(Duration.ofMillis(900));
        relogio.avancar(Duration.ofMinutes(61));
        stats.registrar(Duration.ofMillis(10));

        assertThat(stats.latencia()).isEqualTo(new TrafficStats.Latencia(10L, 10L, 1));
    }

    @Test
    void contaPorHora_daMaisAntigaParaAAtual() {
        stats.registrar(Duration.ZERO);
        relogio.avancar(Duration.ofHours(2));
        stats.registrar(Duration.ZERO);
        stats.registrar(Duration.ZERO);

        long[] serie = stats.porHora();
        assertThat(serie[23]).isEqualTo(2);
        assertThat(serie[22]).isZero();
        assertThat(serie[21]).isEqualTo(1);
    }

    @Test
    void depoisDeUmDia_oBaldeVelhoNaoVolta() {
        stats.registrar(Duration.ZERO);
        relogio.avancar(Duration.ofHours(24));
        stats.registrar(Duration.ZERO);

        // O balde é o mesmo (hora % 24), mas a contagem de ontem foi zerada.
        assertThat(stats.porHora()[23]).isEqualTo(1);
        assertThat(java.util.Arrays.stream(stats.porHora()).sum()).isEqualTo(1);
    }
}
