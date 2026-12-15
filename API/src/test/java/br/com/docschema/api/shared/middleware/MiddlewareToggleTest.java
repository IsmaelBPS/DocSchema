package br.com.docschema.api.shared.middleware;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.docschema.api.shared.middleware.audit.AuditLogConfig;
import br.com.docschema.api.shared.middleware.audit.AuditLogMiddleware;
import br.com.docschema.api.shared.middleware.ratelimit.RateLimitConfig;
import br.com.docschema.api.shared.middleware.ratelimit.RateLimitMiddleware;
import java.time.Clock;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

/** Cada middleware pode ser desligado globalmente por configuração, sem mexer no código. */
class MiddlewareToggleTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withBean(Clock.class, Clock::systemUTC)
            .withUserConfiguration(RateLimitConfig.class, AuditLogConfig.class);

    @Test
    @DisplayName("middlewares vêm ligados por padrão")
    void ligadosPorPadrao() {
        runner.run(ctx -> {
            assertThat(ctx).hasSingleBean(RateLimitMiddleware.class);
            assertThat(ctx).hasSingleBean(AuditLogMiddleware.class);
            assertThat(ctx.getBean(RateLimitMiddleware.class)).isNotNull();
            assertThat(ctx.getBean(AuditLogMiddleware.class)).isNotNull();
        });
    }

    @Test
    @DisplayName("app.middleware.rate-limit.enabled=false remove o rate limit")
    void desligaRateLimit() {
        runner.withPropertyValues("app.middleware.rate-limit.enabled=false").run(ctx -> {
            assertThat(ctx).doesNotHaveBean(RateLimitMiddleware.class);
            assertThat(ctx).hasSingleBean(AuditLogMiddleware.class);
        });
    }

    @Test
    @DisplayName("app.middleware.audit-log.enabled=false remove a auditoria")
    void desligaAuditoria() {
        runner.withPropertyValues("app.middleware.audit-log.enabled=false").run(ctx -> {
            assertThat(ctx).doesNotHaveBean(AuditLogMiddleware.class);
            assertThat(ctx).hasSingleBean(RateLimitMiddleware.class);
        });
    }

    @Test
    @DisplayName("configuração inválida do rate limit impede a aplicação de subir")
    void configuracaoInvalida() {
        runner.withPropertyValues("app.middleware.rate-limit.limit=0")
                .run(ctx -> assertThat(ctx).hasFailed());
    }
}
