package br.com.docschema.api.medicamento;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.com.docschema.api.medicamento.dto.CriarMedicamentoRequest;
import br.com.docschema.api.medicamento.dto.MedicamentoResponse;
import br.com.docschema.api.shared.error.RecursoDuplicadoException;
import br.com.docschema.api.shared.error.RecursoNaoEncontradoException;
import br.com.docschema.api.shared.web.PaginaResponse;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

@ExtendWith(MockitoExtension.class)
class MedicamentoServiceTest {

    private static final Instant AGORA = Instant.parse("2026-12-01T10:15:30Z");

    @Mock
    private MedicamentoRepository repository;

    private MedicamentoService service;

    @BeforeEach
    void setUp() {
        service = new MedicamentoService(repository, Clock.fixed(AGORA, ZoneOffset.UTC));
    }

    @Nested
    class Criar {

        private final CriarMedicamentoRequest request = new CriarMedicamentoRequest(
                "104810122", "  SUALIV  ", " 1FARMA INDUSTRIA FARMACEUTICA LTDA ", "48113906000149");

        @Test
        @DisplayName("persiste e devolve o medicamento com id e data de criação")
        void persiste() {
            when(repository.existsByNumeroRegistro("104810122")).thenReturn(false);
            when(repository.save(any(Medicamento.class))).thenAnswer(inv -> inv.getArgument(0));

            MedicamentoResponse criado = service.criar(request);

            assertThat(criado.id()).isNotNull();
            assertThat(criado.numeroRegistro()).isEqualTo("104810122");
            assertThat(criado.cnpj()).isEqualTo("48113906000149");
            assertThat(criado.criadoEm()).isEqualTo(AGORA);
        }

        @Test
        @DisplayName("remove espaços nas bordas dos textos livres")
        void normalizaTextos() {
            when(repository.existsByNumeroRegistro("104810122")).thenReturn(false);
            when(repository.save(any(Medicamento.class))).thenAnswer(inv -> inv.getArgument(0));

            MedicamentoResponse criado = service.criar(request);

            assertThat(criado.nomeProduto()).isEqualTo("SUALIV");
            assertThat(criado.razaoSocial()).isEqualTo("1FARMA INDUSTRIA FARMACEUTICA LTDA");
        }

        @Test
        @DisplayName("gera ids diferentes para medicamentos diferentes")
        void idsUnicos() {
            when(repository.existsByNumeroRegistro(any())).thenReturn(false);
            when(repository.save(any(Medicamento.class))).thenAnswer(inv -> inv.getArgument(0));

            UUID primeiro = service.criar(request).id();
            UUID segundo = service.criar(new CriarMedicamentoRequest("121100367", "DEPO-PROVERA",
                    "PFIZER BRASIL LTDA", "61072393000133")).id();

            assertThat(primeiro).isNotEqualTo(segundo);
        }

        @Test
        @DisplayName("recusa número de registro já cadastrado sem tentar persistir")
        void recusaDuplicado() {
            when(repository.existsByNumeroRegistro("104810122")).thenReturn(true);

            assertThatThrownBy(() -> service.criar(request))
                    .isInstanceOf(RecursoDuplicadoException.class)
                    .hasMessageContaining("104810122");
            verify(repository, never()).save(any());
        }
    }

    @Nested
    class BuscarPorId {

        @Test
        @DisplayName("devolve o medicamento encontrado")
        void encontrado() {
            Medicamento medicamento = Medicamento.novo("104810122", "SUALIV", "1FARMA", "48113906000149", AGORA);
            when(repository.findById(medicamento.getId())).thenReturn(Optional.of(medicamento));

            MedicamentoResponse resposta = service.buscarPorId(medicamento.getId());

            assertThat(resposta.id()).isEqualTo(medicamento.getId());
            assertThat(resposta.nomeProduto()).isEqualTo("SUALIV");
        }

        @Test
        @DisplayName("lança 'não encontrado' quando o id não existe")
        void naoEncontrado() {
            UUID id = UUID.randomUUID();
            when(repository.findById(id)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.buscarPorId(id))
                    .isInstanceOf(RecursoNaoEncontradoException.class)
                    .hasMessageContaining(id.toString());
        }
    }

    @Nested
    class Listar {

        private final Medicamento sualiv = Medicamento.novo("104810122", "SUALIV", "1FARMA", "48113906000149", AGORA);

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {"   "})
        @DisplayName("sem filtro de nome lista todos")
        void semFiltro(String nome) {
            when(repository.findAll(any(Pageable.class))).thenReturn(pagina(List.of(sualiv), 2, 10, 21));

            PaginaResponse<MedicamentoResponse> resultado = service.listar(nome, 2, 10);

            assertThat(resultado.itens()).extracting(MedicamentoResponse::nomeProduto).containsExactly("SUALIV");
            assertThat(resultado.pagina()).isEqualTo(2);
            assertThat(resultado.tamanho()).isEqualTo(10);
            assertThat(resultado.totalItens()).isEqualTo(21);
            assertThat(resultado.totalPaginas()).isEqualTo(3);
        }

        @Test
        @DisplayName("com filtro busca por parte do nome, sem espaços nas bordas")
        void comFiltro() {
            when(repository.findByNomeProdutoContainingIgnoreCase(any(), any()))
                    .thenReturn(pagina(List.of(sualiv), 0, 20, 1));

            service.listar("  sua ", 0, 20);

            verify(repository).findByNomeProdutoContainingIgnoreCase(org.mockito.ArgumentMatchers.eq("sua"), any());
        }

        @Test
        @DisplayName("ordena por nome e depois por id, para a paginação ser estável")
        void ordenacaoEstavel() {
            ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
            when(repository.findAll(pageable.capture())).thenReturn(Page.empty());

            service.listar(null, 3, 15);

            assertThat(pageable.getValue()).isEqualTo(
                    PageRequest.of(3, 15, Sort.by("nomeProduto").ascending().and(Sort.by("id").ascending())));
        }

        private static Page<Medicamento> pagina(List<Medicamento> itens, int pagina, int tamanho, long total) {
            return new PageImpl<>(itens, PageRequest.of(pagina, tamanho), total);
        }
    }
}
