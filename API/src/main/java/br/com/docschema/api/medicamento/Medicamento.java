package br.com.docschema.api.medicamento;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;

/**
 * Medicamento registrado na ANVISA. O esquema é definido pelas migrations Flyway
 * ({@code db/migration}); o Hibernate apenas valida ({@code ddl-auto=validate}).
 */
@Entity
@Table(name = "medicamento")
public class Medicamento {

    @Id
    private UUID id;

    @Column(name = "numero_registro", nullable = false, updatable = false, length = 13)
    private String numeroRegistro;

    @Column(name = "nome_produto", nullable = false)
    private String nomeProduto;

    @Column(name = "razao_social", nullable = false)
    private String razaoSocial;

    @Column(name = "cnpj", nullable = false, length = 14)
    private String cnpj;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm;

    /** Locking otimista: evita que uma atualização concorrente sobrescreva outra silenciosamente. */
    @Version
    @Column(name = "versao", nullable = false)
    private Long versao;

    protected Medicamento() {
        // exigido pelo JPA
    }

    private Medicamento(UUID id, String numeroRegistro, String nomeProduto, String razaoSocial, String cnpj,
            Instant criadoEm) {
        this.id = id;
        this.numeroRegistro = numeroRegistro;
        this.nomeProduto = nomeProduto;
        this.razaoSocial = razaoSocial;
        this.cnpj = cnpj;
        this.criadoEm = criadoEm;
    }

    public static Medicamento novo(String numeroRegistro, String nomeProduto, String razaoSocial, String cnpj,
            Instant criadoEm) {
        return new Medicamento(UUID.randomUUID(), numeroRegistro, nomeProduto, razaoSocial, cnpj, criadoEm);
    }

    public UUID getId() {
        return id;
    }

    public String getNumeroRegistro() {
        return numeroRegistro;
    }

    public String getNomeProduto() {
        return nomeProduto;
    }

    public String getRazaoSocial() {
        return razaoSocial;
    }

    public String getCnpj() {
        return cnpj;
    }

    public Instant getCriadoEm() {
        return criadoEm;
    }
}
