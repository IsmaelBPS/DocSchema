package br.com.docschema.api.shared.validation;

import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;

/**
 * Validação de CNPJ numérico e alfanumérico (IN RFB nº 2.229/2024, vigente desde jul/2026).
 * Formato aceito: 12 caracteres [0-9A-Z] + 2 dígitos verificadores, sem máscara. O valor de cada
 * caractere é seu código ASCII menos 48, o que mantém o cálculo idêntico para CNPJs só numéricos.
 */
public final class Cnpj {

    private static final Pattern FORMATO = Pattern.compile("[0-9A-Z]{12}[0-9]{2}");
    private static final int[] PESOS_DV1 = {5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};
    private static final int[] PESOS_DV2 = {6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};

    private Cnpj() {
    }

    public static boolean isValid(@Nullable String cnpj) {
        if (cnpj == null || !FORMATO.matcher(cnpj).matches() || todosIguais(cnpj)) {
            return false;
        }
        int dv1 = digitoVerificador(cnpj, PESOS_DV1);
        int dv2 = digitoVerificador(cnpj, PESOS_DV2);
        return valor(cnpj.charAt(12)) == dv1 && valor(cnpj.charAt(13)) == dv2;
    }

    private static int digitoVerificador(String cnpj, int[] pesos) {
        int soma = 0;
        for (int i = 0; i < pesos.length; i++) {
            soma += valor(cnpj.charAt(i)) * pesos[i];
        }
        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }

    private static int valor(char c) {
        return c - '0';
    }

    private static boolean todosIguais(String cnpj) {
        return cnpj.chars().allMatch(c -> c == cnpj.charAt(0));
    }
}
