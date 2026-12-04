package dev.vitinh0z.backend.mail;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.util.List;

// Monta e envia os e-mails fora da requisição. Assim a resposta da API
// leva o mesmo tempo com ou sem e-mail, e não revela quem já segue a meta.
@Component
public class Avisos {

    private static final Logger log = LoggerFactory.getLogger(Avisos.class);

    private final Mailer mailer;
    private final String siteUrl;

    public Avisos(Mailer mailer, @Value("${app.site-url}") String siteUrl) {
        this.mailer = mailer;
        this.siteUrl = siteUrl;
    }

    public record Destinatario(String email, String tokenDescadastro) {
    }

    @Async
    public void confirmarSeguir(String email, String tituloMeta, String token) {
        enviar(email, "Confirme: seguir \"" + tituloMeta + "\"", """
                Você pediu para acompanhar a meta "%s".

                Para confirmar, abra:
                %s/confirmar.html?token=%s

                Se não foi você, ignore este e-mail.
                """.formatted(tituloMeta, siteUrl, token));
    }

    @Async
    public void novoCheckIn(String tituloMeta, String slug, String texto, List<Destinatario> destinatarios) {
        for (Destinatario d : destinatarios) {
            enviar(d.email(), "Novo check-in: " + tituloMeta, """
                    %s

                    Ver a meta: %s/meta.html?m=%s

                    Parar de receber: %s/descadastrar.html?token=%s
                    """.formatted(texto, siteUrl, slug, siteUrl, d.tokenDescadastro()));
        }
    }

    @Async
    public void resumoDeCobrancas(String dono, String resumo) {
        enviar(dono, "Cobranças da semana", resumo);
    }

    private void enviar(String para, String assunto, String texto) {
        try {
            mailer.enviar(para, assunto, texto);
        } catch (RuntimeException e) {
            // Só a classe da exceção: a mensagem do SMTP costuma trazer o endereço.
            log.warn("Falha ao enviar e-mail \"{}\": {}", assunto, e.getClass().getSimpleName());
        }
    }
}
