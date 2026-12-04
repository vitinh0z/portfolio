package dev.vitinh0z.backend.ctf;

import dev.vitinh0z.backend.shared.Cripto;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// DESAFIO 6, de propósito: um JWT HS256 assinado com uma senha de dicionário.
// Quem quebrar a chave (hashcat, john) forja um token com "role":"admin".
// Esta chave não protege nada de verdade: só o painel falso do CTF.
final class JwtFraco {

    static final String CHAVE_FRACA = "dragon";

    private static final String CABECALHO = "{\"alg\":\"HS256\",\"typ\":\"JWT\"}";
    private static final Pattern ROLE = Pattern.compile("\"role\"\\s*:\\s*\"([^\"]*)\"");
    private static final Base64.Encoder B64 = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder B64D = Base64.getUrlDecoder();

    private JwtFraco() {
    }

    static String emitir(String usuario, String role) {
        String payload = "{\"sub\":\"%s\",\"role\":\"%s\"}".formatted(usuario, role);
        String corpo = b64(CABECALHO) + "." + b64(payload);
        return corpo + "." + assinar(corpo);
    }

    // Devolve a role se a assinatura bate e o algoritmo é HS256. "alg":"none" não passa:
    // o desafio é a chave fraca, não outra falha.
    static Optional<String> role(String token) {
        String[] partes = token.split("\\.");
        if (partes.length != 3) {
            return Optional.empty();
        }
        try {
            String cabecalho = new String(B64D.decode(partes[0]), StandardCharsets.UTF_8);
            byte[] esperada = assinar(partes[0] + "." + partes[1]).getBytes(StandardCharsets.UTF_8);
            if (!cabecalho.contains("\"HS256\"") || !MessageDigest.isEqual(esperada, partes[2].getBytes(StandardCharsets.UTF_8))) {
                return Optional.empty();
            }
            Matcher m = ROLE.matcher(new String(B64D.decode(partes[1]), StandardCharsets.UTF_8));
            return m.find() ? Optional.of(m.group(1)) : Optional.empty();
        } catch (IllegalArgumentException base64Invalido) {
            return Optional.empty();
        }
    }

    private static String assinar(String corpo) {
        byte[] hmac = HexFormat.of().parseHex(Cripto.hmacHex(CHAVE_FRACA, corpo));
        return B64.encodeToString(hmac);
    }

    private static String b64(String json) {
        return B64.encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }
}
