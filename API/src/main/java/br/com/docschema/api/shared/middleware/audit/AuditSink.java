package br.com.docschema.api.shared.middleware.audit;

/** Destino dos registros de auditoria (log hoje; pode virar tabela/fila sem mudar o middleware). */
@FunctionalInterface
public interface AuditSink {

    void record(AuditEntry entry);
}
