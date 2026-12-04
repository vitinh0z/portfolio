package dev.vitinh0z.backend.shared;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

// Funções de cripto sem estado nem chave do servidor. O CTF pode usar esta classe;
// o Hasher (que guarda a HASH_KEY) ele não pode — ver CtfIsoladoTest.
public final class Cripto {

    private static final SecureRandom RANDOM = new SecureRandom();

    private Cripto() {
    }

    public static String hmacHex(String chave, String valor) {
        return hmacHex(new SecretKeySpec(chave.getBytes(StandardCharsets.UTF_8), "HmacSHA256"), valor);
    }

    static String hmacHex(SecretKeySpec chave, String valor) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(chave);
            return HexFormat.of().formatHex(mac.doFinal(valor.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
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

    public static boolean iguais(String a, String b) {
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }
}
