package br.com.docschema.api.e2e;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.docschema.api.support.E2ESupport;
import java.net.URI;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

class MedicamentoE2E extends E2ESupport {

    private static final String URL = "/api/v1/medicamentos";

    @Test
    @DisplayName("fluxo completo: cadastra, consulta pelo Location e encontra na listagem")
    void fluxoCompleto() {
        String registro = numeroRegistroAleatorio();
        String nome = "PRODUTO E2E " + registro;

        URI location = client.post().uri(URL)
                .header(HttpHeaders.AUTHORIZATION, bearer(JWT.token("usuario-e2e", ESCRITA)))
                .contentType(MediaType.APPLICATION_JSON)
                .body(corpo(registro, nome))
                .exchange()
                .expectStatus().isCreated()
                .expectBody().jsonPath("$.id").isNotEmpty()
                .returnResult().getResponseHeaders().getLocation();

        assertThat(location).isNotNull();

        client.get().uri(location)
                .header(HttpHeaders.AUTHORIZATION, bearer(JWT.token("usuario-e2e", LEITURA)))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.numeroRegistro").isEqualTo(registro)
                .jsonPath("$.nomeProduto").isEqualTo(nome)
                .jsonPath("$.cnpj").isEqualTo("48113906000149");

        client.get().uri(URL + "?nome={nome}", registro)
                .header(HttpHeaders.AUTHORIZATION, bearer(JWT.token("usuario-e2e", LEITURA)))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.totalItens").isEqualTo(1)
                .jsonPath("$.itens[0].numeroRegistro").isEqualTo(registro);
    }

    @Test
    @DisplayName("409 ao cadastrar o mesmo número de registro duas vezes")
    void duplicado() {
        String registro = numeroRegistroAleatorio();
        String token = JWT.token("usuario-e2e", ESCRITA);

        criar(registro, token).expectStatus().isCreated();

        criar(registro, token).expectStatus().isEqualTo(409)
                .expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON);
    }

    @Test
    @DisplayName("400 em formato problem+json com dados inválidos")
    void dadosInvalidos() {
        client.post().uri(URL)
                .header(HttpHeaders.AUTHORIZATION, bearer(JWT.token("usuario-e2e", ESCRITA)))
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("numeroRegistro", "1", "nomeProduto", "X", "razaoSocial", "Y", "cnpj", "00000000000000"))
                .exchange()
                .expectStatus().isBadRequest()
                .expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody().jsonPath("$.erros.length()").isEqualTo(2);
    }

    @Test
    @DisplayName("404 para medicamento inexistente")
    void inexistente() {
        client.get().uri(URL + "/00000000-0000-0000-0000-000000000000")
                .header(HttpHeaders.AUTHORIZATION, bearer(JWT.token("usuario-e2e", LEITURA)))
                .exchange()
                .expectStatus().isNotFound();
    }

    @Test
    @DisplayName("404 para rota inexistente da API (usuário autenticado)")
    void rotaInexistente() {
        client.get().uri("/api/v1/nao-existe")
                .header(HttpHeaders.AUTHORIZATION, bearer(JWT.token("usuario-e2e", LEITURA)))
                .exchange()
                .expectStatus().isNotFound();
    }

    @Nested
    class Autenticacao {

        @Test
        @DisplayName("401 sem token, com desafio Bearer")
        void semToken() {
            client.get().uri(URL).exchange()
                    .expectStatus().isUnauthorized()
                    .expectHeader().value(HttpHeaders.WWW_AUTHENTICATE, v -> assertThat(v).startsWith("Bearer"));
        }

        @Test
        @DisplayName("401 com token expirado")
        void tokenExpirado() {
            client.get().uri(URL)
                    .header(HttpHeaders.AUTHORIZATION, bearer(JWT.expiredToken("usuario-e2e", LEITURA)))
                    .exchange()
                    .expectStatus().isUnauthorized();
        }

        @Test
        @DisplayName("401 com token assinado por chave desconhecida")
        void assinaturaInvalida() {
            client.get().uri(URL)
                    .header(HttpHeaders.AUTHORIZATION, bearer(JWT.tokenFromUnknownIssuer("usuario-e2e", LEITURA)))
                    .exchange()
                    .expectStatus().isUnauthorized();
        }

        @Test
        @DisplayName("401 com token emitido para outra API (audiência errada)")
        void audienciaErrada() {
            client.get().uri(URL)
                    .header(HttpHeaders.AUTHORIZATION, bearer(JWT.tokenForAudience("outra-api", "usuario-e2e", LEITURA)))
                    .exchange()
                    .expectStatus().isUnauthorized();
        }

        @Test
        @DisplayName("401 com token malformado")
        void tokenMalformado() {
            client.get().uri(URL)
                    .header(HttpHeaders.AUTHORIZATION, bearer("abc.def.ghi"))
                    .exchange()
                    .expectStatus().isUnauthorized();
        }

        @Test
        @DisplayName("403 ao escrever com token só de leitura")
        void escopoInsuficiente() {
            criar(numeroRegistroAleatorio(), JWT.token("usuario-e2e", LEITURA)).expectStatus().isForbidden();
        }
    }

    private org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec criar(String registro, String token) {
        return client.post().uri(URL)
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .body(corpo(registro, "PRODUTO " + registro))
                .exchange();
    }

    private static Map<String, String> corpo(String registro, String nome) {
        return Map.of(
                "numeroRegistro", registro,
                "nomeProduto", nome,
                "razaoSocial", "1FARMA INDUSTRIA FARMACEUTICA LTDA",
                "cnpj", "48113906000149");
    }
}
