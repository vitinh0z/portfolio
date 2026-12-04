package dev.vitinh0z.backend.goals;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
public class Goal {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true, length = 80)
    private String slug;

    @Column(nullable = false, length = 120)
    private String title;

    @Column(nullable = false, length = 2000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private GoalStatus status = GoalStatus.EM_ANDAMENTO;

    private LocalDate dueDate;

    @Column(length = 1000)
    private String finalNote;

    @Column(nullable = false)
    private Instant createdAt;

    @OneToMany(mappedBy = "goal", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position")
    private List<Step> steps = new ArrayList<>();

    protected Goal() {
    }

    public Goal(String slug, String title, String description, LocalDate dueDate, Instant createdAt) {
        this.slug = slug;
        this.title = title;
        this.description = description;
        this.dueDate = dueDate;
        this.createdAt = createdAt;
    }

    public Step novaEtapa(String texto) {
        Step step = new Step(this, texto, steps.size());
        steps.add(step);
        return step;
    }

    public int etapasFeitas() {
        return (int) steps.stream().filter(Step::feita).count();
    }

    public boolean aberta() {
        return status == GoalStatus.EM_ANDAMENTO;
    }

    public UUID getId() { return id; }
    public String getSlug() { return slug; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public GoalStatus getStatus() { return status; }
    public LocalDate getDueDate() { return dueDate; }
    public String getFinalNote() { return finalNote; }
    public Instant getCreatedAt() { return createdAt; }
    public List<Step> getSteps() { return steps; }

    public void setTitle(String title) { this.title = title; }
    public void setDescription(String description) { this.description = description; }
    public void setStatus(GoalStatus status) { this.status = status; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }
    public void setFinalNote(String finalNote) { this.finalNote = finalNote; }
}
