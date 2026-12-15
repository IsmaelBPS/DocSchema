package br.com.docschema.api;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.docschema.api.support.E2ESupport;
import com.zaxxer.hikari.HikariDataSource;
import javax.sql.DataSource;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

/** Verifica a infraestrutura compartilhada: pool de conexões e migrations. */
class InfraestruturaIT extends E2ESupport {

    @Autowired
    private DataSource dataSource;

    @Autowired
    private JdbcClient jdbc;

    @Test
    @DisplayName("conexões vêm de um pool HikariCP configurado pelo application.yml")
    void poolDeConexoes() {
        assertThat(dataSource).isInstanceOf(HikariDataSource.class);
        HikariDataSource hikari = (HikariDataSource) dataSource;

        assertThat(hikari.getPoolName()).isEqualTo("docschema-pool");
        assertThat(hikari.getMaximumPoolSize()).isEqualTo(10);
        assertThat(hikari.getMinimumIdle()).isEqualTo(2);
        assertThat(hikari.getConnectionTimeout()).isEqualTo(5_000);
    }

    @Test
    @DisplayName("todas as migrations Flyway foram aplicadas com sucesso")
    void migrations() {
        Integer falhas = jdbc.sql("select count(*) from flyway_schema_history where success = false")
                .query(Integer.class).single();
        Integer aplicadas = jdbc.sql("select count(*) from flyway_schema_history where success = true and version is not null")
                .query(Integer.class).single();

        assertThat(falhas).isZero();
        assertThat(aplicadas).isPositive();
    }
}
