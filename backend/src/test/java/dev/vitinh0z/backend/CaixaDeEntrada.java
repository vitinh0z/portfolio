package dev.vitinh0z.backend;

import dev.vitinh0z.backend.mail.Mailer;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

// Guarda os e-mails em memória. Eles saem em outra thread (@Async), por isso o poll com espera.
public class CaixaDeEntrada implements Mailer {

    public record Email(String para, String assunto, String texto) {

        public String token() {
            Matcher m = Pattern.compile("token=([\\w.-]+)").matcher(texto);
            assertThat(m.find()).as("e-mail sem token: %s", texto).isTrue();
            return m.group(1);
        }
    }

    private final BlockingQueue<Email> emails = new LinkedBlockingQueue<>();

    @Override
    public void enviar(String para, String assunto, String texto) {
        emails.add(new Email(para, assunto, texto));
    }

    public Email proximo() throws InterruptedException {
        Email email = emails.poll(5, TimeUnit.SECONDS);
        assertThat(email).as("nenhum e-mail chegou").isNotNull();
        return email;
    }

    public void nenhumNovo() throws InterruptedException {
        assertThat(emails.poll(500, TimeUnit.MILLISECONDS)).isNull();
    }

    public void limpar() {
        emails.clear();
    }

    @TestConfiguration
    public static class Config {

        @Bean
        @Primary
        CaixaDeEntrada caixaDeEntrada() {
            return new CaixaDeEntrada();
        }
    }
}
