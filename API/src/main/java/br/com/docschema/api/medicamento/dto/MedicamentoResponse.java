package br.com.docschema.api.medicamento.dto;

import br.com.docschema.api.medicamento.Medicamento;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;

@Schema(description = "Medicamento cadastrado")
public record MedicamentoResponse(
        @Schema(description = "Identificador interno", example = "0b5a8d2e-3c8f-4e0a-9f55-6d1c9f0e7a11") UUID id,
        @Schema(description = "Número de registro na ANVISA", example = "104810122") String numeroRegistro,
        @Schema(description = "Nome comercial do produto", example = "SUALIV") String nomeProduto,
        @Schema(description = "Razão social do detentor do registro", example = "1FARMA INDUSTRIA FARMACEUTICA LTDA")
        String razaoSocial,
        @Schema(description = "CNPJ do detentor (14 caracteres, sem máscara)", example = "48113906000149") String cnpj,
        @Schema(description = "Momento do cadastro (UTC)", example = "2026-12-01T10:15:30Z") Instant criadoEm) {

    public static MedicamentoResponse from(Medicamento medicamento) {
        return new MedicamentoResponse(medicamento.getId(), medicamento.getNumeroRegistro(),
                medicamento.getNomeProduto(), medicamento.getRazaoSocial(), medicamento.getCnpj(),
                medicamento.getCriadoEm());
    }
}
