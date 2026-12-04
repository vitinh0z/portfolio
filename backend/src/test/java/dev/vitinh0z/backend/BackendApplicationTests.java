package dev.vitinh0z.backend;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oauth2Login;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class BackendApplicationTests extends IntegrationTest {

    @Test
    void adminSemLogin_responde401() throws Exception {
        mvc.perform(get("/admin/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void adminLogadoSemSerDono_responde403() throws Exception {
        mvc.perform(get("/admin/me").with(oauth2Login()))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminLogadoComoDono_entra() throws Exception {
        mvc.perform(get("/admin/me")
                        .with(oauth2Login().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk());
    }

    @Test
    void respostaBarradaPeloSecurity_aindaTrazCors() throws Exception {
        // Sem o header, o navegador esconde o 401 do site e o admin não mostra o login.
        mvc.perform(get("/admin/me").header("Origin", "https://site.test"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("Access-Control-Allow-Origin", "https://site.test"));
    }

    @Test
    void origemDesconhecida_semCors() throws Exception {
        mvc.perform(get("/goals").header("Origin", "https://outro-site.test"))
                .andExpect(status().isForbidden());
    }

    @Test
    void visitanteAnonimo_naoGanhaCookieDeSessao() throws Exception {
        // A página de privacidade promete "nenhum cookie para visitantes": isto protege a promessa.
        mvc.perform(get("/admin/me")).andExpect(header().doesNotExist("Set-Cookie"));
        // Navegação direta pelo navegador (Accept: text/html) é o caso em que o request cache salvaria a URL.
        mvc.perform(get("/admin/me").accept(org.springframework.http.MediaType.TEXT_HTML))
                .andExpect(header().doesNotExist("Set-Cookie"));
        mvc.perform(get("/goals")).andExpect(header().doesNotExist("Set-Cookie"));
    }

    @Test
    void rotaNaoLiberada_ficaFechada() throws Exception {
        mvc.perform(get("/qualquer-coisa")).andExpect(status().isUnauthorized());
    }
}
