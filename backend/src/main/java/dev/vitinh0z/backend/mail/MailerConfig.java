package dev.vitinh0z.backend.mail;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

@Configuration
public class MailerConfig {

    private static final Logger log = LoggerFactory.getLogger(MailerConfig.class);

    // Com spring.mail.host configurado, envia por SMTP. Sem ele, só registra no log.
    // O corpo tem tokens de confirmação e descadastro: no log vai só o assunto e o e-mail mascarado.
    @Bean
    Mailer mailer(ObjectProvider<JavaMailSender> sender, @Value("${app.mail.from}") String remetente,
                  @Value("${spring.mail.host:}") String host) {
        JavaMailSender smtp = sender.getIfAvailable();
        if (smtp == null || host.isBlank()) {
            return (para, assunto, texto) -> log.warn("E-mail NÃO enviado (sem SMTP) para {}: {}", mascarar(para), assunto);
        }
        return (para, assunto, texto) -> {
            SimpleMailMessage mensagem = new SimpleMailMessage();
            mensagem.setFrom(remetente);
            mensagem.setTo(para);
            mensagem.setSubject(assunto);
            mensagem.setText(texto);
            smtp.send(mensagem);
        };
    }

    static String mascarar(String email) {
        int arroba = email.indexOf('@');
        return arroba <= 1 ? "***" : email.charAt(0) + "***" + email.substring(arroba);
    }
}
