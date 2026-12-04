package dev.vitinh0z.backend.goals;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
public class Nudge {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "goal_id")
    private Goal goal;

    // HMAC do IP, só para o limite diário. A LimpezaDePrivacidade apaga depois que o dia passa.
    @Column(length = 64)
    private String ipHash;

    @Column(nullable = false)
    private LocalDate day;

    @Column(nullable = false)
    private Instant createdAt;

    protected Nudge() {
    }

    public Nudge(Goal goal, String ipHash, LocalDate day, Instant createdAt) {
        this.goal = goal;
        this.ipHash = ipHash;
        this.day = day;
        this.createdAt = createdAt;
    }
}
