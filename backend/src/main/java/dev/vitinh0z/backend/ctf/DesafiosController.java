package dev.vitinh0z.backend.ctf;

import dev.vitinh0z.backend.shared.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

// As falhas FALSAS do CTF. Nada aqui lê banco, chama rede ou executa o que o visitante manda:
// cada "falha" é uma resposta pronta que imita o erro de verdade.
@RestController
@RequestMapping("/ctf")
public class DesafiosController {

    static final int NOTA_DO_VISITANTE = 1042;
    static final int NOTA_DO_ADMIN = 1007;

    public record Login(String usuario, String senha) {
    }

    private final Flags flags;

    public DesafiosController(Flags flags) {
        this.flags = flags;
    }

    // DESAFIO 4: rota antiga que ficou no ar. O caminho aparece num comentário do JavaScript do site.
    @GetMapping("/api/v0/usuarios")
    public List<Map<String, String>> rotaEsquecida() {
        return List.of(
                Map.of("usuario", "ana", "papel", "editor"),
                Map.of("usuario", "admin", "papel", "admin", "nota_interna", flags.flag(4)));
    }

    // DESAFIO 5: IDOR. A API devolve qualquer nota pelo número, sem conferir de quem é.
    @GetMapping("/notas/{id}")
    public Map<String, Object> nota(@PathVariable int id) {
        if (id == NOTA_DO_ADMIN) {
            return Map.of("id", id, "dono", "admin", "texto", "Lembrete: trocar a senha do painel. " + flags.flag(5));
        }
        if (id == NOTA_DO_VISITANTE) {
            return Map.of("id", id, "dono", "visitante", "texto", "Esta é a sua nota. Será que as outras são só suas?");
        }
        if (id >= 1000 && id < 1050) {
            return Map.of("id", id, "dono", "usuario" + id, "texto", "Lista de compras: café, pão, leite.");
        }
        throw ApiException.notFound("NOTE_NOT_FOUND");
    }

    // DESAFIO 6: login de convidado que devolve um JWT assinado com chave fraca.
    @PostMapping("/login")
    public Map<String, String> login(@RequestBody Login login) {
        if (!"convidado".equals(login.usuario()) || !"convidado".equals(login.senha())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "BAD_LOGIN");
        }
        return Map.of("token", JwtFraco.emitir("convidado", "convidado"));
    }

    @GetMapping("/painel")
    public Map<String, String> painel(@RequestHeader(value = "Authorization", required = false) String autorizacao) {
        String token = autorizacao != null && autorizacao.startsWith("Bearer ") ? autorizacao.substring(7) : "";
        String role = JwtFraco.role(token)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "BAD_TOKEN"));
        if ("admin".equals(role)) {
            return Map.of("mensagem", "Bem-vindo ao painel, admin.", "flag", flags.flag(6));
        }
        return Map.of("mensagem", "Convidados só veem esta tela. Só o admin vê o resto.");
    }
}
