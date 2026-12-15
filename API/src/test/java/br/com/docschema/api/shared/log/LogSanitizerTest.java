package br.com.docschema.api.shared.log;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Evita Log Injection / Log Forging (OWASP: CWE-117). */
class LogSanitizerTest {

    @Test
    @DisplayName("valor nulo vira um marcador fixo")
    void nuloViraMarcador() {
        assertThat(LogSanitizer.sanitize(null)).isEqualTo("-");
    }

    @Test
    @DisplayName("mantém texto comum intacto")
    void mantemTextoComum() {
        assertThat(LogSanitizer.sanitize("/api/v1/medicamentos?nome=dipirona"))
                .isEqualTo("/api/v1/medicamentos?nome=dipirona");
    }

    @Test
    @DisplayName("neutraliza quebras de linha e tabulação usadas para forjar linhas de log")
    void neutralizaQuebrasDeLinha() {
        assertThat(LogSanitizer.sanitize("a\r\nINFO forjado\tb")).isEqualTo("a__INFO forjado_b");
    }

    @Test
    @DisplayName("neutraliza demais caracteres de controle")
    void neutralizaCaracteresDeControle() {
        assertThat(LogSanitizer.sanitize("a\u0000b\u001Bc\u007Fd")).isEqualTo("a_b_c_d");
    }

    @Test
    @DisplayName("trunca valores longos para limitar o volume de log controlado pelo cliente")
    void truncaValoresLongos() {
        String longo = "x".repeat(LogSanitizer.MAX_LENGTH + 50);

        String resultado = LogSanitizer.sanitize(longo);

        assertThat(resultado).hasSize(LogSanitizer.MAX_LENGTH + 3).endsWith("...");
    }

    @Test
    @DisplayName("não trunca valor exatamente no limite")
    void naoTruncaNoLimite() {
        String noLimite = "y".repeat(LogSanitizer.MAX_LENGTH);

        assertThat(LogSanitizer.sanitize(noLimite)).isEqualTo(noLimite);
    }
}
