package dev.vitinh0z.backend.ctf;

import dev.vitinh0z.backend.shared.Hasher;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Map;
import java.util.OptionalInt;

// Cada flag é vtz{HMAC(segredo, "desafio-N")}. O build do site calcula as flags 1 e 2
// com o mesmo segredo (openssl), então nenhuma flag fica escrita no repositório.
@Component
public class Flags {

    static final Map<Integer, Integer> PONTOS = Map.of(1, 100, 2, 100, 3, 100, 4, 200, 5, 200, 6, 200);

    private final String segredo;

    public Flags(@Value("${app.ctf.secret}") String segredo) {
        this.segredo = segredo;
    }

    public String flag(int desafio) {
        return "vtz{" + Hasher.hmacHex(segredo, "desafio-" + desafio).substring(0, 20) + "}";
    }

    public OptionalInt desafioDa(String tentativa) {
        byte[] enviada = tentativa.trim().getBytes(StandardCharsets.UTF_8);
        for (int desafio : PONTOS.keySet()) {
            if (MessageDigest.isEqual(enviada, flag(desafio).getBytes(StandardCharsets.UTF_8))) {
                return OptionalInt.of(desafio);
            }
        }
        return OptionalInt.empty();
    }
}
