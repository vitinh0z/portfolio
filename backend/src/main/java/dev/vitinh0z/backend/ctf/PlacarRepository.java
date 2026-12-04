package dev.vitinh0z.backend.ctf;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

// Jogadores, flags resolvidas e dicas usadas. SQL direto nas duas tabelas
// de ligação: são só pares (jogador, desafio), não merecem entidade.
public interface PlacarRepository extends JpaRepository<Jogador, UUID> {

    Optional<Jogador> findByTokenHash(String tokenHash);

    boolean existsByNickname(String nickname);

    @Modifying
    @NativeQuery("""
            insert into ctf_solve (player_id, challenge, solved_at) values (:jogador, :desafio, :quando)
            on conflict do nothing
            """)
    int resolver(UUID jogador, int desafio, Instant quando);

    @Modifying
    @NativeQuery("insert into ctf_hint (player_id, challenge) values (:jogador, :desafio) on conflict do nothing")
    void registrarDica(UUID jogador, int desafio);

    @NativeQuery("select challenge from ctf_solve where player_id = :jogador")
    Set<Integer> resolvidos(UUID jogador);

    interface Linha {
        String getNickname();
        Integer getChallenge();
        Instant getSolvedAt();
        Boolean getUsedHint();
    }

    @NativeQuery("""
            select p.nickname, s.challenge, s.solved_at as "solvedAt",
                   exists (select 1 from ctf_hint h where h.player_id = p.id) as "usedHint"
            from ctf_solve s join ctf_player p on p.id = s.player_id
            """)
    List<Linha> todasAsResolucoes();
}
