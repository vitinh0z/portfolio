package dev.vitinh0z.backend.mail;

public interface Mailer {

    void enviar(String para, String assunto, String texto);
}
