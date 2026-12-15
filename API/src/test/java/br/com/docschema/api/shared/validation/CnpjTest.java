package br.com.docschema.api.shared.validation;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Vetores de teste vêm de fontes externas ao código (não foram gerados pela implementação):
 * CNPJs reais presentes no Bulário da ANVISA e o exemplo de CNPJ alfanumérico publicado pela
 * Receita Federal (12.ABC.345/01DE-35, IN RFB nº 2.229/2024).
 */
class CnpjTest {

    @ParameterizedTest
    @ValueSource(strings = {"48113906000149", "61072393000133", "12ABC34501DE35"})
    @DisplayName("aceita CNPJ numérico e alfanumérico com dígitos verificadores corretos")
    void aceitaCnpjValido(String cnpj) {
        assertThat(Cnpj.isValid(cnpj)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"48113906000148", "48113906000159", "61072393000134", "12ABC34501DE36", "12ABC34501DE45"})
    @DisplayName("rejeita CNPJ com dígito verificador incorreto")
    void rejeitaDigitoVerificadorIncorreto(String cnpj) {
        assertThat(Cnpj.isValid(cnpj)).isFalse();
    }

    @Test
    @DisplayName("rejeita 1º dígito errado mesmo quando o 2º é coerente com ele")
    void rejeitaPrimeiroDigitoErradoComSegundoCoerente() {
        // 4811390600015 + 7: o 2º DV (7) foi calculado sobre o 1º DV errado (5; o correto é 4)
        assertThat(Cnpj.isValid("48113906000157")).isFalse();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
        "4811390600014",      // 13 caracteres
        "481139060001490",    // 15 caracteres
        "48.113.906/0001-49", // com máscara: a API recebe apenas os 14 caracteres
        "12abc34501de35",     // letras minúsculas não fazem parte do formato
        "12ABC34501DEA5",     // dígitos verificadores são sempre numéricos
        "12ABC 34501DE3",     // espaço
        "        000149",
    })
    @DisplayName("rejeita formato inválido")
    void rejeitaFormatoInvalido(String cnpj) {
        assertThat(Cnpj.isValid(cnpj)).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {"00000000000000", "11111111111111", "99999999999999"})
    @DisplayName("rejeita sequência de caracteres repetidos mesmo com dígitos que 'fecham' a conta")
    void rejeitaSequenciaRepetida(String cnpj) {
        assertThat(Cnpj.isValid(cnpj)).isFalse();
    }

    @Test
    @DisplayName("dígito verificador é 0 quando o resto da divisão por 11 é menor que 2")
    void digitoZeroQuandoRestoMenorQueDois() {
        // Petrobras, 33.000.167/0001-01: resto 0 no 1º dígito
        assertThat(Cnpj.isValid("33000167000101")).isTrue();
    }

    @Test
    @DisplayName("resto igual a 2 gera dígito 9 (11 - 2), não 0")
    void restoDoisGeraNove() {
        // Banco do Brasil, 00.000.000/0001-91: resto 2 no 1º dígito
        assertThat(Cnpj.isValid("00000000000191")).isTrue();
        assertThat(Cnpj.isValid("00000000000101")).isFalse();
    }
}
