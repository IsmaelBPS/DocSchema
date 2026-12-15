package br.com.docschema.api.medicamento;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.docschema.api.support.PostgresContainerConfig;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;

/**
 * Repositório + migrations Flyway contra PostgreSQL real. Com {@code ddl-auto=validate} o
 * Hibernate só valida: se a migration e a entidade divergirem, o contexto nem sobe.
 */
@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=validate")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(PostgresContainerConfig.class)
@ActiveProfiles("test")
class MedicamentoRepositoryIT {

    private static final Instant AGORA = Instant.parse("2026-12-01T10:15:30.123456Z");

    @Autowired
    private MedicamentoRepository repository;

    @Autowired
    private JdbcClient jdbc;

    @BeforeEach
    void limpar() {
        repository.deleteAllInBatch();
    }

    @Test
    @DisplayName("persiste e recupera todos os campos")
    void idaEVolta() {
        Medicamento salvo = repository.saveAndFlush(
                Medicamento.novo("104810122", "SUALIV", "1FARMA INDUSTRIA FARMACEUTICA LTDA", "48113906000149", AGORA));

        Medicamento lido = repository.findById(salvo.getId()).orElseThrow();

        assertThat(lido.getNumeroRegistro()).isEqualTo("104810122");
        assertThat(lido.getNomeProduto()).isEqualTo("SUALIV");
        assertThat(lido.getRazaoSocial()).isEqualTo("1FARMA INDUSTRIA FARMACEUTICA LTDA");
        assertThat(lido.getCnpj()).isEqualTo("48113906000149");
        assertThat(lido.getCriadoEm()).isEqualTo(AGORA.truncatedTo(ChronoUnit.MICROS));
    }

    @Test
    @DisplayName("o banco garante unicidade do número de registro (mesmo sob concorrência)")
    void unicidadeNoBanco() {
        repository.saveAndFlush(Medicamento.novo("104810122", "A", "X", "48113906000149", AGORA));

        assertThatThrownBy(() -> repository.saveAndFlush(
                Medicamento.novo("104810122", "B", "Y", "61072393000133", AGORA)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("existsByNumeroRegistro reflete o que está gravado")
    void existe() {
        repository.saveAndFlush(Medicamento.novo("104810122", "A", "X", "48113906000149", AGORA));

        assertThat(repository.existsByNumeroRegistro("104810122")).isTrue();
        assertThat(repository.existsByNumeroRegistro("121100367")).isFalse();
    }

    @Test
    @DisplayName("busca por parte do nome ignorando maiúsculas e minúsculas, ordenada")
    void buscaPorNome() {
        repository.saveAndFlush(Medicamento.novo("104810122", "SUALIV", "X", "48113906000149", AGORA));
        repository.saveAndFlush(Medicamento.novo("121100367", "DEPO-PROVERA", "Y", "61072393000133", AGORA));
        repository.saveAndFlush(Medicamento.novo("112780075", "Suavitrat", "Z", "33000167000101", AGORA));

        var pagina = repository.findByNomeProdutoContainingIgnoreCase("sua",
                PageRequest.of(0, 10, Sort.by("nomeProduto")));

        assertThat(pagina.getContent()).extracting(Medicamento::getNomeProduto).containsExactly("SUALIV", "Suavitrat");
    }

    @Test
    @DisplayName("curingas do LIKE enviados pelo cliente são tratados como texto literal")
    void curingasSaoLiterais() {
        repository.saveAndFlush(Medicamento.novo("104810122", "SUALIV", "X", "48113906000149", AGORA));

        assertThat(repository.findByNomeProdutoContainingIgnoreCase("%", PageRequest.of(0, 10))).isEmpty();
        assertThat(repository.findByNomeProdutoContainingIgnoreCase("_", PageRequest.of(0, 10))).isEmpty();
    }

    @Test
    @DisplayName("tentativa de SQL injection no filtro é tratada como texto (bind de parâmetro)")
    void sqlInjection() {
        repository.saveAndFlush(Medicamento.novo("104810122", "SUALIV", "X", "48113906000149", AGORA));

        assertThat(repository.findByNomeProdutoContainingIgnoreCase("' OR '1'='1", PageRequest.of(0, 10))).isEmpty();
        assertThat(repository.count()).isEqualTo(1);
    }

    // Um teste por restrição: no PostgreSQL, um erro aborta a transação do teste inteira.
    private static final String INSERT_MANUAL = """
            insert into medicamento (id, numero_registro, nome_produto, razao_social, cnpj, criado_em, versao)
            values (:id, :registro, 'X', 'Y', :cnpj, now(), 0)
            """;

    @Test
    @DisplayName("restrição CHECK do banco barra número de registro inválido que escape da aplicação")
    void restricaoNumeroRegistro() {
        assertThatThrownBy(() -> jdbc.sql(INSERT_MANUAL).param("id", UUID.randomUUID()).param("registro", "12AB")
                .param("cnpj", "48113906000149").update())
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("restrição CHECK do banco barra CNPJ em formato inválido que escape da aplicação")
    void restricaoCnpj() {
        assertThatThrownBy(() -> jdbc.sql(INSERT_MANUAL).param("id", UUID.randomUUID()).param("registro", "104810122")
                .param("cnpj", "481139060001-9").update())
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
