package dev.vitinh0z.backend.goals;

import dev.vitinh0z.backend.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oauth2Login;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

class LimpezaDePrivacidadeTest extends IntegrationTest {

    @Autowired
    LimpezaDePrivacidade limpeza;

    @Autowired
    JdbcTemplate jdbc;

    @Test
    void apagaPedidoNaoConfirmadoVencidoEOHashDoIpDeOntem() throws Exception {
        String slug = "limpeza-" + UUID.randomUUID().toString().substring(0, 8);
        mvc.perform(post("/admin/goals").with(oauth2Login().authorities(() -> "ROLE_ADMIN")).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"slug\":\"%s\",\"title\":\"Limpeza\"}".formatted(slug)));
        mvc.perform(post("/goals/" + slug + "/followers").with(r -> { r.setRemoteAddr("10.77.0.1"); return r; })
                .contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"esqueceu@example.com\"}"));
        mvc.perform(post("/goals/" + slug + "/nudges").with(r -> { r.setRemoteAddr("10.77.0.2"); return r; })
                .contentType(MediaType.APPLICATION_JSON).content("{}"));

        assertThat(pendentes(slug)).isEqualTo(1);
        assertThat(ipsGuardados(slug)).isEqualTo(1);

        // Antes do link vencer e no mesmo dia: nada some.
        limpeza.limpar(Instant.now(), LocalDate.now(ZoneId.of("America/Sao_Paulo")));
        assertThat(pendentes(slug)).isEqualTo(1);
        assertThat(ipsGuardados(slug)).isEqualTo(1);

        // No dia seguinte, depois de 48 h do pedido: o pedido vencido some e o hash do IP vira null,
        // mas a cobrança continua contando.
        limpeza.limpar(Instant.now().plus(Duration.ofHours(49)), LocalDate.now(ZoneId.of("America/Sao_Paulo")).plusDays(1));
        assertThat(pendentes(slug)).isZero();
        assertThat(ipsGuardados(slug)).isZero();
        assertThat(jdbc.queryForObject("select count(*) from nudge n join goal g on g.id = n.goal_id where g.slug = ?",
                Integer.class, slug)).isEqualTo(1);
    }

    private int pendentes(String slug) {
        return jdbc.queryForObject("select count(*) from follower f join goal g on g.id = f.goal_id where g.slug = ?",
                Integer.class, slug);
    }

    private int ipsGuardados(String slug) {
        return jdbc.queryForObject("select count(*) from nudge n join goal g on g.id = n.goal_id where g.slug = ? and n.ip_hash is not null",
                Integer.class, slug);
    }
}
