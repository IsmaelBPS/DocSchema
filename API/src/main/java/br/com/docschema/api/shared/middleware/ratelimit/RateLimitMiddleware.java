package br.com.docschema.api.shared.middleware.ratelimit;

import br.com.docschema.api.shared.middleware.EndpointMiddleware;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.security.Principal;

/**
 * Limita requisições por cliente (OWASP API4: Unrestricted Resource Consumption). Usuários
 * autenticados são identificados pelo {@code sub} do token; anônimos, pelo IP de origem.
 *
 * <p>O IP vem de {@code request.getRemoteAddr()}. Atrás de proxy/load balancer, configure
 * {@code server.forward-headers-strategy} — nunca leia X-Forwarded-For direto (é forjável).
 */
public class RateLimitMiddleware implements EndpointMiddleware {

    private final FixedWindowRateLimiter limiter;

    public RateLimitMiddleware(FixedWindowRateLimiter limiter) {
        this.limiter = limiter;
    }

    @Override
    public void before(HttpServletRequest request, HttpServletResponse response) {
        RateLimitDecision decision = limiter.tryAcquire(clientKey(request));
        if (!decision.allowed()) {
            throw new RateLimitExceededException(decision.retryAfterSeconds());
        }
    }

    private static String clientKey(HttpServletRequest request) {
        Principal principal = request.getUserPrincipal();
        return principal != null ? "user:" + principal.getName() : "ip:" + request.getRemoteAddr();
    }
}
