package dev.vitinh0z.backend;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oauth2Login;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.security.oauth2.client.registration.github.client-id=teste",
        "spring.security.oauth2.client.registration.github.client-secret=teste",
        "app.admin.github-id=1"
})
@AutoConfigureMockMvc
@Testcontainers
class BackendApplicationTests {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:15-alpine");

    @Autowired
    MockMvc mvc;

    @Test
    void adminSemLogin_responde401() throws Exception {
        mvc.perform(get("/admin/qualquer")).andExpect(status().isUnauthorized());
    }

    @Test
    void adminLogadoSemSerDono_responde403() throws Exception {
        mvc.perform(get("/admin/qualquer").with(oauth2Login()))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminLogadoComoDono_passaDaSeguranca() throws Exception {
        // Não existe endpoint ainda: 404 prova que a segurança deixou passar.
        mvc.perform(get("/admin/qualquer")
                        .with(oauth2Login().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isNotFound());
    }

    @Test
    void rotaNaoLiberada_ficaFechada() throws Exception {
        mvc.perform(get("/qualquer-coisa")).andExpect(status().isUnauthorized());
    }
}
