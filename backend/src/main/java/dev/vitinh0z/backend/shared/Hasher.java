package dev.vitinh0z.backend.shared;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

// HMAC com a chave do servidor (IP, link de descadastro) e tokens aleatórios.
@Component
public class Hasher {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final SecretKeySpec chave;

    public Hasher(@Value("${app.hash-key}") String chave) {
        if (chave.length() < 32) {
            throw new IllegalStateException("app.hash-key precisa de pelo menos 32 caracteres");
        }
        this.chave = new SecretKeySpec(chave.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    public String hmac(String valor) {
        return hmacHex(chave, valor);
    }

    public static String hmacHex(String chave, String valor) {
        return hmacHex(new SecretKeySpec(chave.getBytes(StandardCharsets.UTF_8), "HmacSHA256"), valor);
    }

    private static String hmacHex(SecretKeySpec chave, String valor) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(chave);
            return HexFormat.of().formatHex(mac.doFinal(valor.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    public boolean confere(String valor, String hmacEsperado) {
        byte[] calculado = hmac(valor).getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(calculado, hmacEsperado.getBytes(StandardCharsets.UTF_8));
    }

    public static String sha256(String valor) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(valor.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    public static String novoToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
