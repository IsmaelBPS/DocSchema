package br.com.docschema.api.shared.middleware.audit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Envia a auditoria para o logger "AUDIT" (separável por configuração de log). */
public class Slf4jAuditSink implements AuditSink {

    private static final Logger AUDIT = LoggerFactory.getLogger("AUDIT");

    @Override
    public void record(AuditEntry entry) {
        AUDIT.atInfo()
                .addKeyValue("audit.method", entry.method())
                .addKeyValue("audit.path", entry.path())
                .addKeyValue("audit.status", entry.status())
                .addKeyValue("audit.principal", entry.principal())
                .addKeyValue("audit.error", entry.error())
                .log("audit {} {} -> {} by {}", entry.method(), entry.path(), entry.status(), entry.principal());
    }
}
