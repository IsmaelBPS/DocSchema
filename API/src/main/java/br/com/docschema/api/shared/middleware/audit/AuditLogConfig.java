package br.com.docschema.api.shared.middleware.audit;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Liga/desliga com {@code app.middleware.audit-log.enabled} (padrão: ligado). Para mandar a
 * auditoria para outro destino, basta declarar um bean {@link AuditSink}; sem ele, vai para o log.
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnBooleanProperty(name = "app.middleware.audit-log.enabled", matchIfMissing = true)
public class AuditLogConfig {

    @Bean
    AuditLogMiddleware auditLogMiddleware(ObjectProvider<AuditSink> sink) {
        return new AuditLogMiddleware(sink.getIfAvailable(Slf4jAuditSink::new));
    }
}
