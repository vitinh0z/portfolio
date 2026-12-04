package dev.vitinh0z.backend.ctf;

import dev.vitinh0z.backend.shared.ApiException;
import dev.vitinh0z.backend.shared.Cripto;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class Placar {

    private static final Pattern APELIDO = Pattern.compile("[A-Za-z0-9_-]{3,20}");

    public record Resultado(int desafio, int pontos, boolean novo) {
    }

    public record Eu(String apelido, Set<Integer> resolvidos) {
    }

    public record Posicao(String apelido, int pontos, int resolvidos, boolean usouDica, Instant ultimo) {
    }

    // Mais pontos primeiro; no empate, quem chegou antes.
    private static final Comparator<Posicao> RANKING = Comparator
            .comparingInt(Posicao::pontos).reversed()
            .thenComparing(Posicao::ultimo);

    private final PlacarRepository repo;
    private final Flags flags;
    private final Clock clock;

    public Placar(PlacarRepository repo, Flags flags, Clock clock) {
        this.repo = repo;
        this.flags = flags;
        this.clock = clock;
    }

    @Transactional
    public String entrar(String apelido) {
        if (apelido == null || !APELIDO.matcher(apelido).matches()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_NICKNAME");
        }
        if (repo.existsByNickname(apelido)) {
            throw new ApiException(HttpStatus.CONFLICT, "NICKNAME_TAKEN");
        }
        String token = Cripto.novoToken();
        repo.save(new Jogador(apelido, Cripto.sha256(token), clock.instant()));
        return token;
    }

    @Transactional
    public Resultado enviar(String token, String flag) {
        Jogador jogador = jogador(token);
        int desafio = flags.desafioDa(flag)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "WRONG_FLAG"));
        boolean novo = repo.resolver(jogador.getId(), desafio, clock.instant()) == 1;
        return new Resultado(desafio, Flags.PONTOS.get(desafio), novo);
    }

    @Transactional
    public void usarDica(String token, int desafio) {
        if (!Flags.PONTOS.containsKey(desafio)) {
            throw ApiException.notFound("CHALLENGE_NOT_FOUND");
        }
        repo.registrarDica(jogador(token).getId(), desafio);
    }

    @Transactional(readOnly = true)
    public Eu eu(String token) {
        Jogador jogador = jogador(token);
        return new Eu(jogador.getNickname(), repo.resolvidos(jogador.getId()));
    }

    @Transactional(readOnly = true)
    public List<Posicao> ranking() {
        Map<String, List<PlacarRepository.Linha>> porJogador = repo.todasAsResolucoes().stream()
                .collect(Collectors.groupingBy(PlacarRepository.Linha::getNickname));
        return porJogador.values().stream().map(Placar::posicao).sorted(RANKING).toList();
    }

    private static Posicao posicao(List<PlacarRepository.Linha> linhas) {
        int pontos = linhas.stream().mapToInt(l -> Flags.PONTOS.get(l.getChallenge())).sum();
        Instant ultimo = linhas.stream().map(PlacarRepository.Linha::getSolvedAt).max(Instant::compareTo).orElseThrow();
        PlacarRepository.Linha primeira = linhas.getFirst();
        return new Posicao(primeira.getNickname(), pontos, linhas.size(), primeira.getUsedHint(), ultimo);
    }

    private Jogador jogador(String token) {
        if (token == null || token.isBlank()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "UNKNOWN_PLAYER");
        }
        return repo.findByTokenHash(Cripto.sha256(token))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "UNKNOWN_PLAYER"));
    }
}
