package br.com.docschema.api.shared.log;

import org.jspecify.annotations.Nullable;

/**
 * Sanitiza valores controlados pelo cliente antes de irem para o log, contra Log Injection
 * (CWE-117): caracteres de controle viram '_' e valores longos são truncados.
 */
public final class LogSanitizer {

    public static final int MAX_LENGTH = 200;

    private LogSanitizer() {
    }

    public static String sanitize(@Nullable String value) {
        if (value == null) {
            return "-";
        }
        StringBuilder sb = new StringBuilder(Math.min(value.length(), MAX_LENGTH + 3));
        for (int i = 0; i < value.length() && i < MAX_LENGTH; i++) {
            char c = value.charAt(i);
            sb.append(Character.isISOControl(c) ? '_' : c);
        }
        if (value.length() > MAX_LENGTH) {
            sb.append("...");
        }
        return sb.toString();
    }
}
