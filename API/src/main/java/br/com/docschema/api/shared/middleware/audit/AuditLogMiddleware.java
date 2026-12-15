package br.com.docschema.api.shared.middleware.audit;

import br.com.docschema.api.shared.log.LogSanitizer;
import br.com.docschema.api.shared.middleware.EndpointMiddleware;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.security.Principal;
import org.jspecify.annotations.Nullable;

/**
 * Trilha de auditoria de quem fez o quê (OWASP A09: Security Logging and Monitoring Failures).
 * Registra método, caminho (sem query string), status, usuário e tipo do erro — nunca corpo,
 * query string ou mensagem de exceção, que podem conter dados pessoais ou segredos.
 */
public class AuditLogMiddleware implements EndpointMiddleware {

    public static final String ANONYMOUS = "anonymous";

    private final AuditSink sink;

    public AuditLogMiddleware(AuditSink sink) {
        this.sink = sink;
    }

    @Override
    public void after(HttpServletRequest request, HttpServletResponse response, @Nullable Exception ex) {
        Principal principal = request.getUserPrincipal();
        sink.record(new AuditEntry(
                LogSanitizer.sanitize(request.getMethod()),
                LogSanitizer.sanitize(request.getRequestURI()),
                response.getStatus(),
                principal == null ? ANONYMOUS : LogSanitizer.sanitize(principal.getName()),
                ex == null ? null : ex.getClass().getSimpleName()));
    }
}
