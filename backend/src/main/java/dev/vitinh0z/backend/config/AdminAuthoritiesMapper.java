package dev.vitinh0z.backend.config;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.authority.mapping.GrantedAuthoritiesMapper;
import org.springframework.security.oauth2.core.user.OAuth2UserAuthority;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

// Dá ROLE_ADMIN só para a conta do GitHub do dono. Qualquer outra conta
// consegue logar, mas não passa de /admin/**.
public class AdminAuthoritiesMapper implements GrantedAuthoritiesMapper {

    static final GrantedAuthority ADMIN = new SimpleGrantedAuthority("ROLE_ADMIN");

    private final long donoGithubId;

    public AdminAuthoritiesMapper(long donoGithubId) {
        this.donoGithubId = donoGithubId;
    }

    @Override
    public Collection<? extends GrantedAuthority> mapAuthorities(Collection<? extends GrantedAuthority> authorities) {
        List<GrantedAuthority> mapeadas = new ArrayList<>(authorities);
        if (authorities.stream().anyMatch(this::ehDono)) {
            mapeadas.add(ADMIN);
        }
        return mapeadas;
    }

    private boolean ehDono(GrantedAuthority authority) {
        return authority instanceof OAuth2UserAuthority usuario
                && usuario.getAttributes().get("id") instanceof Number id
                && id.longValue() == donoGithubId;
    }
}
