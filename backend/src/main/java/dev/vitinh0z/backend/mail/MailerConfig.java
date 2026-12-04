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
    @Bean
    Mailer mailer(ObjectProvider<JavaMailSender> sender, @Value("${app.mail.from}") String remetente) {
        JavaMailSender smtp = sender.getIfAvailable();
        if (smtp == null) {
            return (para, assunto, texto) -> log.info("E-mail (sem SMTP) para {}: {}\n{}", para, assunto, texto);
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
}
