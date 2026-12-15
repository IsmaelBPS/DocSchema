package br.com.docschema.api.medicamento.dto;

import br.com.docschema.api.shared.validation.CnpjValido;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Dados aceitos no cadastro. Só os campos listados aqui são aceitos (sem mass assignment). */
@Schema(description = "Dados para cadastrar um medicamento")
public record CriarMedicamentoRequest(
        @Schema(description = "Número de registro na ANVISA: 9 dígitos (produto) ou 13 (apresentação)",
                example = "104810122", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull @Pattern(regexp = "\\d{9}|\\d{13}", message = "deve ter 9 ou 13 dígitos")
        String numeroRegistro,

        @Schema(description = "Nome comercial do produto", example = "SUALIV", maxLength = 255,
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank @Size(max = 255)
        String nomeProduto,

        @Schema(description = "Razão social do detentor do registro", example = "1FARMA INDUSTRIA FARMACEUTICA LTDA",
                maxLength = 255, requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank @Size(max = 255)
        String razaoSocial,

        @Schema(description = "CNPJ do detentor, 14 caracteres sem máscara (numérico ou alfanumérico)",
                example = "48113906000149", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull @CnpjValido
        String cnpj) {
}
