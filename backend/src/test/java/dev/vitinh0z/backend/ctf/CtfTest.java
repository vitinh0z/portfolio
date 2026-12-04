package dev.vitinh0z.backend.ctf;

import com.jayway.jsonpath.JsonPath;
import dev.vitinh0z.backend.IntegrationTest;
import dev.vitinh0z.backend.shared.Cripto;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Cada desafio é resolvido aqui do jeito que um jogador resolveria.
class CtfTest extends IntegrationTest {

    @Autowired
    Flags flags;

    @Test
    void flagBateComAQueOBuildDoSiteCalcula() {
        // Valor fixo, calculado uma vez com o mesmo comando do build.sh:
        // printf 'desafio-1' | openssl dgst -sha256 -hmac segredo-de-teste-com-pelo-menos-32-chars | cut -c1-20
        assertThat(flags.flag(1)).isEqualTo("vtz{eb1d15f2915b4109f67b}");
    }

    @Test
    void segredoCurto_naoSobe() {
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> new Flags("curto"))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void desafio3_headerFalante() throws Exception {
        mvc.perform(get("/goals"))
                .andExpect(header().string("X-Powered-By", "vitinh0z-api (build " + flags.flag(3) + ")"));
    }

    @Test
    void desafio4_rotaEsquecida() throws Exception {
        mvc.perform(get("/ctf/api/v0/usuarios"))
                .andExpect(jsonPath("$[1].nota_interna").value(flags.flag(4)));
    }

    @Test
    void desafio5_idor() throws Exception {
        mvc.perform(get("/ctf/notas/" + DesafiosController.NOTA_DO_VISITANTE))
                .andExpect(jsonPath("$.dono").value("visitante"));
        mvc.perform(get("/ctf/notas/" + DesafiosController.NOTA_DO_ADMIN))
                .andExpect(jsonPath("$.texto").value(org.hamcrest.Matchers.containsString(flags.flag(5))));
        mvc.perform(get("/ctf/notas/9999")).andExpect(status().isNotFound());
    }

    @Test
    void desafio6_jwtComChaveFraca() throws Exception {
        String convidado = JsonPath.read(json(post("/ctf/login"), "{\"usuario\":\"convidado\",\"senha\":\"convidado\"}")
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(), "$.token");

        mvc.perform(get("/ctf/painel").header("Authorization", "Bearer " + convidado))
                .andExpect(jsonPath("$.flag").doesNotExist());

        // O jogador quebrou a chave e forja um token de admin.
        String forjado = forjar("{\"alg\":\"HS256\",\"typ\":\"JWT\"}", "{\"sub\":\"eu\",\"role\":\"admin\"}", JwtFraco.CHAVE_FRACA);
        mvc.perform(get("/ctf/painel").header("Authorization", "Bearer " + forjado))
                .andExpect(jsonPath("$.flag").value(flags.flag(6)));
    }

    @Test
    void desafio6_naoAceitaOutrasFalhas() throws Exception {
        String chaveErrada = forjar("{\"alg\":\"HS256\"}", "{\"role\":\"admin\"}", "outra-chave");
        String algNone = b64("{\"alg\":\"none\"}") + "." + b64("{\"role\":\"admin\"}") + ".";
        mvc.perform(get("/ctf/painel").header("Authorization", "Bearer " + chaveErrada)).andExpect(status().isUnauthorized());
        mvc.perform(get("/ctf/painel").header("Authorization", "Bearer " + algNone)).andExpect(status().isUnauthorized());
    }

    @Test
    void placar_flagCertaPontuaUmaVezSo() throws Exception {
        String token = entrar("hacker-" + sufixo());
        enviar(token, flags.flag(4)).andExpect(jsonPath("$.desafio").value(4))
                .andExpect(jsonPath("$.pontos").value(200)).andExpect(jsonPath("$.novo").value(true));
        enviar(token, flags.flag(4)).andExpect(jsonPath("$.novo").value(false));

        mvc.perform(get("/ctf/eu").header("X-Jogador", token)).andExpect(jsonPath("$.resolvidos[0]").value(4));
    }

    @Test
    void placar_flagErrada() throws Exception {
        enviar(entrar("erra-" + sufixo()), "vtz{chute}")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("WRONG_FLAG"));
    }

    @Test
    void placar_semJogador401() throws Exception {
        json(post("/ctf/flags"), "{\"flag\":\"%s\"}".formatted(flags.flag(1))).andExpect(status().isUnauthorized());
    }

    @Test
    void placar_apelidoRepetidoOuInvalido() throws Exception {
        String apelido = "dup-" + sufixo();
        entrar(apelido);
        json(post("/ctf/jogadores"), "{\"apelido\":\"%s\"}".formatted(apelido)).andExpect(status().isConflict());
        json(post("/ctf/jogadores"), "{\"apelido\":\"<script>\"}").andExpect(status().isBadRequest());
    }

    @Test
    void placar_rankingPorPontosEDicaMarcada() throws Exception {
        String forte = "forte-" + sufixo();
        String comDica = "dica-" + sufixo();
        String tokenForte = entrar(forte);
        String tokenDica = entrar(comDica);
        enviar(tokenForte, flags.flag(5));
        enviar(tokenForte, flags.flag(6));
        mvc.perform(post("/ctf/dicas/1").header("X-Jogador", tokenDica)).andExpect(status().isNoContent());
        enviar(tokenDica, flags.flag(1));

        String placar = mvc.perform(get("/ctf/placar")).andReturn().getResponse().getContentAsString();
        java.util.List<String> ordem = JsonPath.read(placar, "$[*].apelido");
        assertThat(ordem.indexOf(forte)).isLessThan(ordem.indexOf(comDica));
        assertThat((java.util.List<Boolean>) JsonPath.read(placar, "$[?(@.apelido == '" + comDica + "')].usouDica")).containsExactly(true);
        assertThat((java.util.List<Boolean>) JsonPath.read(placar, "$[?(@.apelido == '" + forte + "')].usouDica")).containsExactly(false);
    }

    private String entrar(String apelido) throws Exception {
        String corpo = json(post("/ctf/jogadores").with(req -> { req.setRemoteAddr("10.9." + sufixoIp()); return req; }),
                "{\"apelido\":\"%s\"}".formatted(apelido))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(corpo, "$.token");
    }

    private ResultActions enviar(String token, String flag) throws Exception {
        return json(post("/ctf/flags").header("X-Jogador", token), "{\"flag\":\"%s\"}".formatted(flag));
    }

    private ResultActions json(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder req, String corpo) throws Exception {
        return mvc.perform(req.contentType(MediaType.APPLICATION_JSON).content(corpo));
    }

    private static String forjar(String cabecalho, String payload, String chave) {
        String corpo = b64(cabecalho) + "." + b64(payload);
        byte[] assinatura = HexFormat.of().parseHex(Cripto.hmacHex(chave, corpo));
        return corpo + "." + Base64.getUrlEncoder().withoutPadding().encodeToString(assinatura);
    }

    private static String b64(String json) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }

    private static String sufixo() {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    private static int contador = 0;

    private static String sufixoIp() {
        contador++;
        return (contador / 250) + "." + (contador % 250);
    }
}
