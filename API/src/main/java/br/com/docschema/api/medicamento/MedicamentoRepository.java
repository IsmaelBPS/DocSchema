package br.com.docschema.api.medicamento;

import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Consultas derivadas do Spring Data: o SQL é gerado com parâmetros em bind e os curingas do LIKE
 * vindos do cliente são escapados automaticamente.
 */
public interface MedicamentoRepository extends JpaRepository<Medicamento, UUID> {

    boolean existsByNumeroRegistro(String numeroRegistro);

    Page<Medicamento> findByNomeProdutoContainingIgnoreCase(String nomeProduto, Pageable pageable);
}
