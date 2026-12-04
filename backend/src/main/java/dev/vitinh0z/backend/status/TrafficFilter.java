package dev.vitinh0z.backend.status;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;

// Mede toda requisição, inclusive as barradas pelo Spring Security (por isso roda primeiro).
// Fica de fora o próprio /status: a página que o consulta não conta como tráfego.
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class TrafficFilter extends OncePerRequestFilter {

    private final TrafficStats stats;

    public TrafficFilter(TrafficStats stats) {
        this.stats = stats;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return "/status".equals(request.getRequestURI()) || "OPTIONS".equals(request.getMethod());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        long inicio = System.nanoTime();
        try {
            chain.doFilter(request, response);
        } finally {
            stats.registrar(Duration.ofNanos(System.nanoTime() - inicio));
        }
    }
}
