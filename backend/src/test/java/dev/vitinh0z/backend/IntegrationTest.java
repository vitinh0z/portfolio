package dev.vitinh0z.backend;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.postgresql.PostgreSQLContainer;

// Um Postgres só para todas as classes de teste: o contexto do Spring é
// reaproveitado entre elas, então o container não pode parar no meio.
@SpringBootTest(properties = {
        "spring.security.oauth2.client.registration.github.client-id=teste",
        "spring.security.oauth2.client.registration.github.client-secret=teste",
        "app.admin.github-id=1",
        "app.hash-key=chave-de-teste-com-mais-de-32-caracteres",
        "app.site-url=https://site.test",
        "app.cors.allowed-origins=https://site.test",
        "app.ctf.secret=segredo-de-teste-com-pelo-menos-32-chars"
})
@AutoConfigureMockMvc
@Import(CaixaDeEntrada.Config.class)
public abstract class IntegrationTest {

    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:15-alpine");

    static {
        POSTGRES.start();
    }

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected CaixaDeEntrada caixa;
}
