package br.com.docschema.api.medicamento;

import br.com.docschema.api.medicamento.dto.CriarMedicamentoRequest;
import br.com.docschema.api.medicamento.dto.MedicamentoResponse;
import br.com.docschema.api.shared.middleware.UseMiddleware;
import br.com.docschema.api.shared.middleware.audit.AuditLogMiddleware;
import br.com.docschema.api.shared.middleware.ratelimit.RateLimitMiddleware;
import br.com.docschema.api.shared.web.PaginaResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.net.URI;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping(path = "/api/v1/medicamentos", produces = "application/json")
@Tag(name = "Medicamentos", description = "Medicamentos registrados na ANVISA")
@UseMiddleware(RateLimitMiddleware.class)
@ApiResponse(responseCode = "401", description = "Token ausente ou inválido", content = @Content)
@ApiResponse(responseCode = "403", description = "Token sem o escopo necessário",
        content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
@ApiResponse(responseCode = "429", description = "Limite de requisições excedido (veja Retry-After)",
        content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
public class MedicamentoController {

    private final MedicamentoService service;

    public MedicamentoController(MedicamentoService service) {
        this.service = service;
    }

    @PostMapping(consumes = "application/json")
    @PreAuthorize("hasAuthority('SCOPE_medicamentos:write')")
    @UseMiddleware(AuditLogMiddleware.class)
    @Operation(summary = "Cadastra um medicamento", description = "Requer o escopo `medicamentos:write`.")
    @ApiResponse(responseCode = "201", description = "Cadastrado; a URL do recurso vem no cabeçalho Location")
    @ApiResponse(responseCode = "400", description = "Dados inválidos",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Número de registro já cadastrado",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<MedicamentoResponse> criar(@Valid @RequestBody CriarMedicamentoRequest request) {
        MedicamentoResponse criado = service.criar(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .path("/{id}").buildAndExpand(criado.id()).toUri();
        return ResponseEntity.created(location).body(criado);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('SCOPE_medicamentos:read')")
    @Operation(summary = "Consulta um medicamento pelo id", description = "Requer o escopo `medicamentos:read`.")
    @ApiResponse(responseCode = "200", description = "Encontrado")
    @ApiResponse(responseCode = "404", description = "Não encontrado",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public MedicamentoResponse buscarPorId(@PathVariable UUID id) {
        return service.buscarPorId(id);
    }

    @GetMapping
    @PreAuthorize("hasAuthority('SCOPE_medicamentos:read')")
    @Operation(summary = "Lista medicamentos, com filtro opcional por nome",
            description = "Ordenado por nome. Requer o escopo `medicamentos:read`.")
    @ApiResponse(responseCode = "200", description = "Página de resultados")
    @ApiResponse(responseCode = "400", description = "Parâmetros inválidos",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public PaginaResponse<MedicamentoResponse> listar(
            @Parameter(description = "Parte do nome do produto (sem diferenciar maiúsculas)")
            @RequestParam(required = false) @Size(max = 100) @Nullable String nome,
            @Parameter(description = "Página, começando em 0")
            @RequestParam(defaultValue = "0") @Min(0) int pagina,
            @Parameter(description = "Itens por página (1 a 100)")
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int tamanho) {
        return service.listar(nome, pagina, tamanho);
    }
}
