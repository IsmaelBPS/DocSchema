package br.com.docschema.api.shared.middleware;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Executa os {@link EndpointMiddleware} declarados com {@link UseMiddleware} no controller e no
 * endpoint (menos os removidos com {@link SkipMiddleware}). {@code before} roda na ordem de
 * declaração e {@code after} na ordem inversa, mesmo quando o endpoint ou um middleware falha.
 */
public class MiddlewareInterceptor implements HandlerInterceptor {

    private static final Logger LOG = LoggerFactory.getLogger(MiddlewareInterceptor.class);
    private static final String EXECUTED = MiddlewareInterceptor.class.getName() + ".EXECUTED";

    private final MiddlewareLookup lookup;
    private final Map<Method, List<Class<? extends EndpointMiddleware>>> cache = new ConcurrentHashMap<>();

    public MiddlewareInterceptor(MiddlewareLookup lookup) {
        this.lookup = lookup;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }
        List<EndpointMiddleware> executed = new ArrayList<>();
        request.setAttribute(EXECUTED, executed);
        for (Class<? extends EndpointMiddleware> type : resolve(handlerMethod)) {
            Optional<EndpointMiddleware> middleware = lookup.find(type);
            if (middleware.isEmpty()) {
                LOG.debug("Middleware {} desligado por configuração; ignorado", type.getSimpleName());
                continue;
            }
            executed.add(middleware.get());
            try {
                middleware.get().before(request, response);
            } catch (RuntimeException ex) {
                executed.removeLast();
                runAfter(request, response, ex);
                throw ex;
            }
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler,
            @Nullable Exception ex) {
        runAfter(request, response, ex);
    }

    private void runAfter(HttpServletRequest request, HttpServletResponse response, @Nullable Exception ex) {
        if (!(request.getAttribute(EXECUTED) instanceof List<?> executed)) {
            return;
        }
        request.removeAttribute(EXECUTED);
        for (Object middleware : executed.reversed()) {
            try {
                ((EndpointMiddleware) middleware).after(request, response, ex);
            } catch (RuntimeException afterFailure) {
                LOG.error("Falha no after() do middleware {}", middleware.getClass().getSimpleName(), afterFailure);
            }
        }
    }

    private List<Class<? extends EndpointMiddleware>> resolve(HandlerMethod handlerMethod) {
        return cache.computeIfAbsent(handlerMethod.getMethod(), method -> {
            Set<Class<? extends EndpointMiddleware>> ordered = new LinkedHashSet<>();
            UseMiddleware onClass = AnnotatedElementUtils.findMergedAnnotation(handlerMethod.getBeanType(), UseMiddleware.class);
            UseMiddleware onMethod = AnnotatedElementUtils.findMergedAnnotation(method, UseMiddleware.class);
            SkipMiddleware skip = AnnotatedElementUtils.findMergedAnnotation(method, SkipMiddleware.class);
            if (onClass != null) {
                ordered.addAll(List.of(onClass.value()));
            }
            if (onMethod != null) {
                ordered.addAll(List.of(onMethod.value()));
            }
            if (skip != null) {
                List.of(skip.value()).forEach(ordered::remove);
            }
            return List.copyOf(ordered);
        });
    }
}
