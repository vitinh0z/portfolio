package dev.vitinh0z.backend.goals;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

// Só o dono chega aqui (ROLE_ADMIN, ver SecurityConfig). Toda escrita exige o header CSRF.
@RestController
@RequestMapping("/admin")
public class GoalAdminController {

    public record NovaMeta(@NotBlank @Pattern(regexp = "[a-z0-9-]{3,80}") String slug,
                           @NotBlank @Size(max = 120) String title,
                           @Size(max = 2000) String description,
                           LocalDate dueDate) {
    }

    public record Edicao(@Size(min = 1, max = 120) String title,
                         @Size(max = 2000) String description,
                         GoalStatus status,
                         LocalDate dueDate,
                         @Size(max = 1000) String finalNote) {
    }

    public record Texto(@NotBlank @Size(max = 500) String text) {
    }

    public record NovaEtapa(@NotBlank @Size(max = 200) String text) {
    }

    public record Marcacao(@NotNull Boolean done) {
    }

    private final GoalAdminService admin;

    public GoalAdminController(GoalAdminService admin) {
        this.admin = admin;
    }

    // O site está em outra origem e não lê o cookie da API: pega o token CSRF por aqui.
    @GetMapping("/csrf")
    public Map<String, String> csrf(CsrfToken token) {
        return Map.of("header", token.getHeaderName(), "token", token.getToken());
    }

    @GetMapping("/me")
    public Map<String, String> me(@AuthenticationPrincipal OAuth2User usuario) {
        return Map.of("login", String.valueOf(usuario.<String>getAttribute("login")));
    }

    @PostMapping("/goals")
    @ResponseStatus(HttpStatus.CREATED)
    public void criar(@Valid @RequestBody NovaMeta nova) {
        admin.criar(new GoalAdminService.NovaMeta(nova.slug(), nova.title(), nova.description(), nova.dueDate()));
    }

    @PatchMapping("/goals/{slug}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void editar(@PathVariable String slug, @Valid @RequestBody Edicao e) {
        admin.editar(slug, new GoalAdminService.Edicao(e.title(), e.description(), e.status(), e.dueDate(), e.finalNote()));
    }

    @PostMapping("/goals/{slug}/steps")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, UUID> novaEtapa(@PathVariable String slug, @Valid @RequestBody NovaEtapa etapa) {
        return Map.of("id", admin.novaEtapa(slug, etapa.text()));
    }

    @PatchMapping("/goals/{slug}/steps/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void marcarEtapa(@PathVariable String slug, @PathVariable UUID id, @Valid @RequestBody Marcacao m) {
        admin.marcarEtapa(slug, id, m.done());
    }

    @PostMapping("/goals/{slug}/check-ins")
    @ResponseStatus(HttpStatus.CREATED)
    public void checkIn(@PathVariable String slug, @Valid @RequestBody Texto texto) {
        admin.checkIn(slug, texto.text());
    }
}
