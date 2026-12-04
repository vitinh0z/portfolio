package dev.vitinh0z.backend.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;

@Configuration
public class SecurityConfig {

    // Escritas públicas: sem sessão, então não há o que o CSRF proteger.
    private static final String[] ESCRITAS_PUBLICAS = {
            "/goals/*/followers", "/goals/*/nudges", "/followers/confirm", "/followers/unsubscribe", "/ctf/**"
    };

    // Tudo começa fechado: cada fatia libera os próprios endpoints públicos aqui.
    @Bean
    SecurityFilterChain filterChain(HttpSecurity http,
                                    @Value("${app.admin.github-id}") long donoGithubId,
                                    @Value("${app.admin.redirect-url}") String adminUrl) {
        http
                .cors(Customizer.withDefaults())
                .csrf(csrf -> csrf.ignoringRequestMatchers(ESCRITAS_PUBLICAS))
                .authorizeHttpRequests(rotas -> rotas
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/goals", "/goals/*", "/status", "/ctf/**").permitAll()
                        .requestMatchers(HttpMethod.POST, ESCRITAS_PUBLICAS).permitAll()
                        .requestMatchers("/error").permitAll()
                        .anyRequest().denyAll())
                .oauth2Login(login -> login
                        .userInfoEndpoint(info -> info.userAuthoritiesMapper(new AdminAuthoritiesMapper(donoGithubId)))
                        .defaultSuccessUrl(adminUrl, true))
                .logout(logout -> logout
                        .logoutUrl("/admin/logout")
                        .logoutSuccessHandler((req, res, auth) -> res.setStatus(HttpStatus.NO_CONTENT.value())))
                .exceptionHandling(erros -> erros
                        .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)));
        return http.build();
    }
}
