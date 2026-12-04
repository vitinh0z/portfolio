package dev.vitinh0z.backend.goals;

import com.jayway.jsonpath.JsonPath;
import dev.vitinh0z.backend.CaixaDeEntrada;
import dev.vitinh0z.backend.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oauth2Login;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class MetasTest extends IntegrationTest {

    // Cada chamada sai de um IP diferente, para os limites por IP não vazarem entre testes.
    private static final AtomicInteger PROXIMO_IP = new AtomicInteger(1);

    private String slug;

    @org.springframework.beans.factory.annotation.Autowired
    org.springframework.jdbc.core.JdbcTemplate jdbc;

    @BeforeEach
    void novaMeta() throws Exception {
        caixa.limpar();
        slug = "meta-" + UUID.randomUUID().toString().substring(0, 8);
        comoDono(post("/admin/goals"), """
                {"slug": "%s", "title": "Aprender Rust", "description": "Do zero a um CLI"}
                """.formatted(slug)).andExpect(status().isCreated());
    }

    @Test
    void progressoVemDasEtapas() throws Exception {
        String etapa = novaEtapa("Ler o Rust Book");
        novaEtapa("Escrever um CLI");

        comoDono(patch("/admin/goals/" + slug + "/steps/" + etapa), "{\"done\": true}")
                .andExpect(status().isNoContent());

        mvc.perform(get("/goals/" + slug))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resumo.stepsDone").value(1))
                .andExpect(jsonPath("$.resumo.stepsTotal").value(2))
                .andExpect(jsonPath("$.steps[0].text").value("Ler o Rust Book"));
    }

    @Test
    void seguirConfirmarReceberCheckInEDescadastrar() throws Exception {
        seguir("ana@example.com", ip()).andExpect(status().isAccepted());
        CaixaDeEntrada.Email confirmacao = caixa.proximo();
        assertThat(confirmacao.para()).isEqualTo("ana@example.com");

        publico(post("/followers/confirm"), token(confirmacao.token())).andExpect(status().isNoContent());
        mvc.perform(get("/goals/" + slug)).andExpect(jsonPath("$.resumo.followers").value(1));

        comoDono(post("/admin/goals/" + slug + "/check-ins"), "{\"text\": \"Terminei o capítulo 5\"}")
                .andExpect(status().isCreated());
        CaixaDeEntrada.Email aviso = caixa.proximo();
        assertThat(aviso.texto()).contains("Terminei o capítulo 5").contains("descadastrar.html?token=");

        publico(post("/followers/unsubscribe"), token(aviso.token())).andExpect(status().isNoContent());
        // A linha some de verdade, não só o confirmado_em.
        assertThat(jdbc.queryForObject("select count(*) from follower where email = 'ana@example.com'", Integer.class)).isZero();
    }

    @Test
    void seguirDeNovoDepoisDeConfirmado_respondeIgualESemNovoEmail() throws Exception {
        seguir("bia@example.com", ip());
        publico(post("/followers/confirm"), token(caixa.proximo().token()));

        seguir("BIA@example.com", ip()).andExpect(status().isAccepted());
        caixa.nenhumNovo();
    }

    @Test
    void seguirMuitasVezesDoMesmoIp_eLimitado() throws Exception {
        String ip = ip();
        for (int i = 0; i < 5; i++) {
            seguir("pessoa" + i + "@example.com", ip).andExpect(status().isAccepted());
        }
        seguir("pessoa5@example.com", ip)
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("RATE_LIMITED"));
    }

    @Test
    void confirmarComTokenInvalido_404() throws Exception {
        publico(post("/followers/confirm"), token("nao-existe"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("INVALID_TOKEN"));
    }

    @Test
    void descadastrarComTokenAdulterado_404() throws Exception {
        publico(post("/followers/unsubscribe"), token(UUID.randomUUID() + ".assinatura-falsa"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("INVALID_TOKEN"));
    }

    @Test
    void cobrarDuasVezesNoMesmoDia_soContaUma() throws Exception {
        String ip = ip();
        cobrar(ip).andExpect(status().isNoContent());
        cobrar(ip).andExpect(status().isTooManyRequests()).andExpect(jsonPath("$.code").value("NUDGE_LIMIT"));
        cobrar(ip()).andExpect(status().isNoContent());

        mvc.perform(get("/goals/" + slug)).andExpect(jsonPath("$.resumo.nudges").value(2));
    }

    @Test
    void cobrarSemJson_recusado() throws Exception {
        // Outro site conseguiria mandar um POST simples sem preflight; com JSON obrigatório, não.
        mvc.perform(post("/goals/" + slug + "/nudges").with(deIp(ip()))).andExpect(status().isUnsupportedMediaType());
    }

    @Test
    void reabrirMeta_tiraANotaFinal() throws Exception {
        comoDono(patch("/admin/goals/" + slug), "{\"status\": \"ABANDONADA\", \"finalNote\": \"parei\"}");
        comoDono(patch("/admin/goals/" + slug), "{\"status\": \"EM_ANDAMENTO\"}");
        mvc.perform(get("/goals/" + slug)).andExpect(jsonPath("$.finalNote").doesNotExist());
    }

    @Test
    void cobrarMetaConcluida_conflito() throws Exception {
        comoDono(patch("/admin/goals/" + slug), "{\"status\": \"CONCLUIDA\"}").andExpect(status().isNoContent());

        cobrar(ip()).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("GOAL_CLOSED"));
    }

    @Test
    void metaInexistente_404ComCodigo() throws Exception {
        mvc.perform(get("/goals/nao-existe"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("GOAL_NOT_FOUND"));
    }

    @Test
    void slugRepetido_409() throws Exception {
        comoDono(post("/admin/goals"), "{\"slug\": \"%s\", \"title\": \"De novo\"}".formatted(slug))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("SLUG_TAKEN"));
    }

    @Test
    void emailInvalido_400ComOCampo() throws Exception {
        seguir("isso-nao-e-email", ip())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.fields[0]").value("email"));
    }

    @Test
    void escritaDeAdminSemCsrf_bloqueada() throws Exception {
        mvc.perform(post("/admin/goals/" + slug + "/check-ins")
                        .with(oauth2Login().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\": \"sem csrf\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void escritaDeAdminSemLogin_401() throws Exception {
        // Com CSRF válido, o que barra é a falta de login.
        publico(post("/admin/goals/" + slug + "/check-ins").with(csrf()), "{\"text\": \"intruso\"}")
                .andExpect(status().isUnauthorized());
    }

    private String novaEtapa(String texto) throws Exception {
        String corpo = comoDono(post("/admin/goals/" + slug + "/steps"), "{\"text\": \"%s\"}".formatted(texto))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(corpo, "$.id");
    }

    private ResultActions seguir(String email, String ip) throws Exception {
        return publico(post("/goals/" + slug + "/followers").with(deIp(ip)), "{\"email\": \"%s\"}".formatted(email));
    }

    private ResultActions cobrar(String ip) throws Exception {
        return publico(post("/goals/" + slug + "/nudges").with(deIp(ip)), "{}");
    }

    private ResultActions comoDono(MockHttpServletRequestBuilder req, String json) throws Exception {
        return publico(req.with(oauth2Login().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))).with(csrf()), json);
    }

    private ResultActions publico(MockHttpServletRequestBuilder req, String json) throws Exception {
        return mvc.perform(req.contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private static String token(String valor) {
        return "{\"token\": \"%s\"}".formatted(valor);
    }

    private static String ip() {
        return "10.0.0." + PROXIMO_IP.getAndIncrement();
    }

    private static RequestPostProcessor deIp(String ip) {
        return request -> {
            request.setRemoteAddr(ip);
            return request;
        };
    }
}
