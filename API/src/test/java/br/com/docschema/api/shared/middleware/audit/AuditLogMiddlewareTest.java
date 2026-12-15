package br.com.docschema.api.shared.middleware.audit;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class AuditLogMiddlewareTest {

    private final List<AuditEntry> registros = new ArrayList<>();
    private final AuditLogMiddleware middleware = new AuditLogMiddleware(registros::add);
    private final MockHttpServletResponse response = new MockHttpServletResponse();

    @Test
    @DisplayName("registra quem fez o quê e o resultado, ao final da requisição")
    void registraAoFinal() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/medicamentos");
        request.setUserPrincipal(() -> "usuario-123");
        response.setStatus(201);

        middleware.before(request, response);
        assertThat(registros).isEmpty();
        middleware.after(request, response, null);

        assertThat(registros).containsExactly(
                new AuditEntry("POST", "/api/v1/medicamentos", 201, "usuario-123", null));
    }

    @Test
    @DisplayName("requisição sem usuário autenticado é registrada como anônima")
    void anonimo() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/medicamentos");

        middleware.after(request, response, null);

        assertThat(registros.getFirst().principal()).isEqualTo(AuditLogMiddleware.ANONYMOUS);
    }

    @Test
    @DisplayName("registra o tipo da exceção (nunca a mensagem, que pode conter dados sensíveis)")
    void registraTipoDaExcecao() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/medicamentos");

        middleware.after(request, response, new IllegalStateException("senha=123"));

        assertThat(registros.getFirst().error()).isEqualTo("IllegalStateException");
        assertThat(registros.getFirst().toString()).doesNotContain("senha");
    }

    @Test
    @DisplayName("não registra query string, que pode conter dados pessoais")
    void naoRegistraQueryString() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/medicamentos");
        request.setQueryString("cpf=12345678900");

        middleware.after(request, response, null);

        assertThat(registros.getFirst().path()).isEqualTo("/api/v1/medicamentos");
    }

    @Test
    @DisplayName("sanitiza valores controlados pelo cliente contra log injection")
    void sanitiza() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/x\r\nFAKE");
        request.setUserPrincipal(() -> "user\nadmin");

        middleware.after(request, response, null);

        assertThat(registros.getFirst().path()).isEqualTo("/api/v1/x__FAKE");
        assertThat(registros.getFirst().principal()).isEqualTo("user_admin");
    }
}
