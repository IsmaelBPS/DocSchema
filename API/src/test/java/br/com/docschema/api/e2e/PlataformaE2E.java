package br.com.docschema.api.e2e;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.docschema.api.support.E2ESupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

/** Documentação OpenAPI/Swagger UI e endpoints operacionais (Actuator). */
class PlataformaE2E extends E2ESupport {

    @Test
    @DisplayName("especificação OpenAPI é gerada automaticamente com os endpoints e o esquema de segurança")
    void especificacaoOpenApi() {
        client.get().uri("/v3/api-docs").exchange()
                .expectStatus().isOk()
                .expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_JSON)
                .expectBody()
                .jsonPath("$.openapi").value(v -> assertThat((String) v).startsWith("3."))
                .jsonPath("$.info.title").isEqualTo("DocSchema API")
                .jsonPath("$.paths['/api/v1/medicamentos'].post").exists()
                .jsonPath("$.paths['/api/v1/medicamentos'].get").exists()
                .jsonPath("$.paths['/api/v1/medicamentos/{id}'].get").exists()
                .jsonPath("$.components.securitySchemes.bearer-jwt.scheme").isEqualTo("bearer")
                .jsonPath("$.components.securitySchemes.bearer-jwt.bearerFormat").isEqualTo("JWT");
    }

    @Test
    @DisplayName("Swagger UI fica disponível para consulta da documentação")
    void swaggerUi() {
        client.get().uri("/swagger-ui/index.html").exchange()
                .expectStatus().isOk()
                .expectHeader().contentTypeCompatibleWith(MediaType.TEXT_HTML);
    }

    @Test
    @DisplayName("health check público, sem expor detalhes internos")
    void health() {
        client.get().uri("/actuator/health").exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.status").isEqualTo("UP")
                .jsonPath("$.components").doesNotExist();
    }

    @Test
    @DisplayName("probes de liveness e readiness para orquestradores")
    void probes() {
        client.get().uri("/actuator/health/liveness").exchange().expectStatus().isOk();
        client.get().uri("/actuator/health/readiness").exchange().expectStatus().isOk();
    }

    @ParameterizedTest
    @ValueSource(strings = {"/actuator/env", "/actuator/heapdump", "/actuator/configprops", "/actuator/beans",
        "/actuator/loggers", "/actuator/threaddump", "/actuator/metrics"})
    @DisplayName("endpoints sensíveis do Actuator não ficam acessíveis, nem com token válido")
    void actuatorSensivelBloqueado(String endpoint) {
        client.get().uri(endpoint).exchange()
                .expectStatus().value(status -> assertThat(status).isIn(401, 403));
        client.get().uri(endpoint)
                .header(HttpHeaders.AUTHORIZATION, bearer(JWT.token("usuario-e2e", LEITURA, ESCRITA)))
                .exchange()
                .expectStatus().value(status -> assertThat(status).isIn(401, 403));
    }
}
