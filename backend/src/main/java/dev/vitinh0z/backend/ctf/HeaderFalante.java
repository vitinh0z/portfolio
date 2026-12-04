package dev.vitinh0z.backend.ctf;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

// DESAFIO 3: o servidor "fala demais" num header, como um X-Powered-By com a versão do build.
// Aparece em toda resposta da API; quem abrir a aba Rede do navegador acha.
@Component
public class HeaderFalante extends OncePerRequestFilter {

    private final String valor;

    public HeaderFalante(Flags flags) {
        this.valor = "vitinh0z-api (build " + flags.flag(3) + ")";
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        response.setHeader("X-Powered-By", valor);
        chain.doFilter(request, response);
    }
}
