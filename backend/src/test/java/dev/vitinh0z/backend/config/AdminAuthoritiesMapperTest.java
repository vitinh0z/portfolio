package dev.vitinh0z.backend.config;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.core.user.OAuth2UserAuthority;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class AdminAuthoritiesMapperTest {

    private static final long DONO = 4242L;

    private final AdminAuthoritiesMapper mapper = new AdminAuthoritiesMapper(DONO);

    private List<GrantedAuthority> logar(Object githubId) {
        return List.copyOf(mapper.mapAuthorities(List.of(new OAuth2UserAuthority(Map.of("id", githubId)))));
    }

    @Test
    void dono_recebeAdmin() {
        assertThat(logar(4242)).contains(AdminAuthoritiesMapper.ADMIN);
    }

    @Test
    void outraConta_naoRecebeAdmin() {
        assertThat(logar(7L)).doesNotContain(AdminAuthoritiesMapper.ADMIN);
    }

    @Test
    void idQueNaoEhNumero_naoRecebeAdmin() {
        assertThat(logar("4242")).doesNotContain(AdminAuthoritiesMapper.ADMIN);
    }
}
