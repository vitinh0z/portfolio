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
import java.util.UUID;

@Entity
public class Step {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "goal_id")
    private Goal goal;

    @Column(nullable = false, length = 200)
    private String text;

    @Column(nullable = false)
    private int position;

    private Instant doneAt;

    protected Step() {
    }

    Step(Goal goal, String text, int position) {
        this.goal = goal;
        this.text = text;
        this.position = position;
    }

    public boolean feita() {
        return doneAt != null;
    }

    public void marcar(boolean feita, Instant agora) {
        doneAt = feita ? agora : null;
    }

    public UUID getId() { return id; }
    public String getText() { return text; }
    public Instant getDoneAt() { return doneAt; }
}
