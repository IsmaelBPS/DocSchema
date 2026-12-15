package br.com.docschema.api.shared.middleware;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.jspecify.annotations.Nullable;

/**
 * Middleware aplicável a endpoints específicos com {@link UseMiddleware} e removível com
 * {@link SkipMiddleware}. Implementações são beans Spring; para desligar um middleware em toda a
 * aplicação, condicione o bean a uma propriedade {@code app.middleware.<nome>.enabled}.
 *
 * <p>Para interromper a requisição, lance uma exceção em {@link #before}: ela é convertida em
 * resposta HTTP pelo {@code GlobalExceptionHandler}.
 */
public interface EndpointMiddleware {

    /** Executa antes do endpoint, na ordem de declaração. */
    default void before(HttpServletRequest request, HttpServletResponse response) {
    }

    /** Executa depois do endpoint (inclusive em erro), na ordem inversa. {@code ex} é a falha, se houver. */
    default void after(HttpServletRequest request, HttpServletResponse response, @Nullable Exception ex) {
    }
}
