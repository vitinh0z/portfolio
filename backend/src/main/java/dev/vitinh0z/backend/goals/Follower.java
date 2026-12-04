package dev.vitinh0z.backend.goals;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Entity
public class Follower {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "goal_id")
    private Goal goal;

    @Column(nullable = false, length = 254)
    private String email;

    // Guardamos só o hash: quem lê o banco não consegue confirmar por ninguém.
    @Column(length = 64)
    private String confirmTokenHash;

    @Column(nullable = false)
    private Instant confirmationSentAt;

    private Instant confirmedAt;

    protected Follower() {
    }

    public Follower(Goal goal, String email) {
        this.goal = goal;
        this.email = email;
    }

    public void aguardarConfirmacao(String tokenHash, Instant agora) {
        confirmTokenHash = tokenHash;
        confirmationSentAt = agora;
    }

    public boolean confirmacaoExpirou(Duration validade, Instant agora) {
        return confirmationSentAt.plus(validade).isBefore(agora);
    }

    public boolean enviadoHaMenosDe(Duration intervalo, Instant agora) {
        return confirmationSentAt.plus(intervalo).isAfter(agora);
    }

    public void confirmar(Instant agora) {
        confirmedAt = agora;
        confirmTokenHash = null;
    }

    public boolean confirmado() {
        return confirmedAt != null;
    }

    public UUID getId() { return id; }
    public Goal getGoal() { return goal; }
    public String getEmail() { return email; }
}
