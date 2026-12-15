package br.com.docschema.api.shared.middleware.audit;

import org.jspecify.annotations.Nullable;

/** Registro de auditoria. Contém apenas valores já sanitizados e nunca dados de corpo/query string. */
public record AuditEntry(String method, String path, int status, String principal, @Nullable String error) {
}
