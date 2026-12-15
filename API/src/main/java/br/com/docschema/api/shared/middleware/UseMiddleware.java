package br.com.docschema.api.shared.middleware;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Aplica middlewares a um controller (todos os endpoints) ou a um endpoint. Os da classe executam
 * antes dos do método; cada middleware executa uma única vez por requisição.
 *
 * <pre>{@code
 * @UseMiddleware(RateLimitMiddleware.class)          // todos os endpoints do controller
 * class XController {
 *     @UseMiddleware(AuditLogMiddleware.class)        // só neste endpoint
 *     @PostMapping ...
 * }
 * }</pre>
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.METHOD})
public @interface UseMiddleware {

    Class<? extends EndpointMiddleware>[] value();
}
