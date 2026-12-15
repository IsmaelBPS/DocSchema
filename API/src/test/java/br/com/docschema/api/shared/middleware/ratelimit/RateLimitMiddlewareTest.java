package br.com.docschema.api.shared.middleware.ratelimit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import br.com.docschema.api.support.MutableClock;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class RateLimitMiddlewareTest {

    private final MockHttpServletResponse response = new MockHttpServletResponse();
    private RateLimitMiddleware middleware;

    @BeforeEach
    void setUp() {
        MutableClock clock = new MutableClock(Instant.parse("2026-01-01T00:00:00Z"));
        middleware = new RateLimitMiddleware(new FixedWindowRateLimiter(1, Duration.ofSeconds(30), 100, clock));
    }

    @Test
    @DisplayName("deixa passar enquanto o limite não é atingido")
    void deixaPassar() {
        assertThatNoException().isThrownBy(() -> middleware.before(requestDoUsuario("u1"), response));
    }

    @Test
    @DisplayName("bloqueia com 429 + retry-after quando o limite é excedido")
    void bloqueiaAcimaDoLimite() {
        middleware.before(requestDoUsuario("u1"), response);

        RateLimitExceededException erro = catchThrowableOfType(RateLimitExceededException.class,
                () -> middleware.before(requestDoUsuario("u1"), response));

        assertThat(erro).isNotNull();
        assertThat(erro.retryAfterSeconds()).isEqualTo(30);
    }

    @Test
    @DisplayName("usuário autenticado é limitado pela identidade, não pelo IP")
    void limitaPorUsuario() {
        middleware.before(requestDoUsuario("u1", "10.0.0.1"), response);

        assertThatNoException().isThrownBy(() -> middleware.before(requestDoUsuario("u2", "10.0.0.1"), response));
    }

    @Test
    @DisplayName("requisição anônima é limitada pelo IP")
    void limitaAnonimoPorIp() {
        middleware.before(requestAnonimo("10.0.0.1"), response);

        assertThatNoException().isThrownBy(() -> middleware.before(requestAnonimo("10.0.0.2"), response));
        catchThrowableOfType(RateLimitExceededException.class,
                () -> middleware.before(requestAnonimo("10.0.0.1"), response));
    }

    @Test
    @DisplayName("usuário cujo nome é igual a um IP não compartilha o contador desse IP")
    void chavesDeUsuarioEIpNaoColidem() {
        middleware.before(requestAnonimo("10.0.0.1"), response);

        assertThatNoException().isThrownBy(() -> middleware.before(requestDoUsuario("10.0.0.1"), response));
    }

    private static MockHttpServletRequest requestDoUsuario(String usuario) {
        return requestDoUsuario(usuario, "127.0.0.1");
    }

    private static MockHttpServletRequest requestDoUsuario(String usuario, String ip) {
        MockHttpServletRequest request = requestAnonimo(ip);
        request.setUserPrincipal(() -> usuario);
        return request;
    }

    private static MockHttpServletRequest requestAnonimo(String ip) {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/medicamentos");
        request.setRemoteAddr(ip);
        return request;
    }
}
