package br.com.docschema.api.e2e;

import br.com.docschema.api.support.E2ESupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = {
    "app.middleware.rate-limit.limit=3",
    "app.middleware.rate-limit.window=1h",
})
class RateLimitE2E extends E2ESupport {

    @Test
    @DisplayName("429 com Retry-After quando o cliente passa do limite configurado")
    void limiteExcedido() {
        String token = JWT.token("cliente-ruidoso", LEITURA);

        for (int i = 0; i < 3; i++) {
            listar(token).expectStatus().isOk();
        }

        listar(token)
                .expectStatus().isEqualTo(429)
                .expectHeader().exists(HttpHeaders.RETRY_AFTER)
                .expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON);
    }

    @Test
    @DisplayName("o limite de um cliente não afeta outro")
    void limitePorCliente() {
        String ruidoso = JWT.token("outro-ruidoso", LEITURA);
        for (int i = 0; i < 4; i++) {
            listar(ruidoso);
        }

        listar(JWT.token("cliente-tranquilo", LEITURA)).expectStatus().isOk();
    }

    private org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec listar(String token) {
        return client.get().uri("/api/v1/medicamentos")
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .exchange();
    }
}
