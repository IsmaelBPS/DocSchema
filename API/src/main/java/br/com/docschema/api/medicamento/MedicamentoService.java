package br.com.docschema.api.medicamento;

import br.com.docschema.api.medicamento.dto.CriarMedicamentoRequest;
import br.com.docschema.api.medicamento.dto.MedicamentoResponse;
import br.com.docschema.api.shared.error.RecursoDuplicadoException;
import br.com.docschema.api.shared.error.RecursoNaoEncontradoException;
import br.com.docschema.api.shared.web.PaginaResponse;
import java.time.Clock;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@Transactional(readOnly = true)
public class MedicamentoService {

    /** Ordenação fixa e determinística: o id desempata nomes iguais, então a paginação não repete itens. */
    private static final Sort ORDENACAO = Sort.by("nomeProduto").ascending().and(Sort.by("id").ascending());

    private final MedicamentoRepository repository;
    private final Clock clock;

    public MedicamentoService(MedicamentoRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Transactional
    public MedicamentoResponse criar(CriarMedicamentoRequest request) {
        if (repository.existsByNumeroRegistro(request.numeroRegistro())) {
            throw new RecursoDuplicadoException(
                    "Já existe medicamento com o registro " + request.numeroRegistro());
        }
        Medicamento medicamento = Medicamento.novo(
                request.numeroRegistro(),
                request.nomeProduto().strip(),
                request.razaoSocial().strip(),
                request.cnpj(),
                clock.instant());
        return MedicamentoResponse.from(repository.save(medicamento));
    }

    public MedicamentoResponse buscarPorId(UUID id) {
        return repository.findById(id)
                .map(MedicamentoResponse::from)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Medicamento", id));
    }

    public PaginaResponse<MedicamentoResponse> listar(@Nullable String nome, int pagina, int tamanho) {
        PageRequest pageable = PageRequest.of(pagina, tamanho, ORDENACAO);
        Page<Medicamento> page = StringUtils.hasText(nome)
                ? repository.findByNomeProdutoContainingIgnoreCase(nome.strip(), pageable)
                : repository.findAll(pageable);
        return PaginaResponse.of(page, MedicamentoResponse::from);
    }
}
