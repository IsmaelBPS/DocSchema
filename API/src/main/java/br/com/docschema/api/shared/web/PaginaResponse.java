package br.com.docschema.api.shared.web;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.function.Function;
import org.springframework.data.domain.Page;

/** Envelope de paginação estável do contrato da API (não expõe o {@code Page} do Spring Data). */
@Schema(description = "Página de resultados")
public record PaginaResponse<T>(
        @Schema(description = "Itens desta página") List<T> itens,
        @Schema(description = "Número da página (começa em 0)", example = "0") int pagina,
        @Schema(description = "Tamanho da página solicitado", example = "20") int tamanho,
        @Schema(description = "Total de itens em todas as páginas", example = "137") long totalItens,
        @Schema(description = "Total de páginas", example = "7") int totalPaginas) {

    public PaginaResponse {
        itens = List.copyOf(itens);
    }

    public static <E, T> PaginaResponse<T> of(Page<E> page, Function<E, T> mapper) {
        return new PaginaResponse<>(page.getContent().stream().map(mapper).toList(),
                page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
    }
}
