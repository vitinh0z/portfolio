package dev.vitinh0z.backend.shared;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;

// HMAC com a chave do servidor (HASH_KEY): IP da cobrança e link de descadastro.
@Component
public class Hasher {

    private final SecretKeySpec chave;

    public Hasher(@Value("${app.hash-key}") String chave) {
        if (chave.length() < 32) {
            throw new IllegalStateException("app.hash-key precisa de pelo menos 32 caracteres");
        }
        this.chave = new SecretKeySpec(chave.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    public String hmac(String valor) {
        return Cripto.hmacHex(chave, valor);
    }

    public boolean confere(String valor, String hmacEsperado) {
        return Cripto.iguais(hmac(valor), hmacEsperado);
    }
}
