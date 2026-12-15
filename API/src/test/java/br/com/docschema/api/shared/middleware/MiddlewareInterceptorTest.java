package br.com.docschema.api.shared.middleware;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.method.HandlerMethod;

class MiddlewareInterceptorTest {

    private final List<String> chamadas = new ArrayList<>();
    private final Map<Class<?>, EndpointMiddleware> registrados = new HashMap<>();
    private final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/x");
    private final MockHttpServletResponse response = new MockHttpServletResponse();

    private MiddlewareInterceptor interceptor;

    @BeforeEach
    void setUp() {
        registrados.put(A.class, new A(chamadas));
        registrados.put(B.class, new B(chamadas));
        registrados.put(C.class, new C(chamadas));
        registrados.put(Falha.class, new Falha(chamadas));
        registrados.put(FalhaNoAfter.class, new FalhaNoAfter(chamadas));
        interceptor = new MiddlewareInterceptor(tipo -> Optional.ofNullable(registrados.get(tipo)));
    }

    @Test
    @DisplayName("aplica primeiro os middlewares da classe e depois os do método, na ordem declarada")
    void ordemClasseDepoisMetodo() throws Exception {
        executar("comExtra", null);

        assertThat(chamadas).containsExactly(
                "A.before", "B.before", "C.before",
                "C.after", "B.after", "A.after");
    }

    @Test
    @DisplayName("método sem anotação herda os middlewares da classe")
    void herdaDaClasse() throws Exception {
        executar("semAnotacao", null);

        assertThat(chamadas).containsExactly("A.before", "B.before", "B.after", "A.after");
    }

    @Test
    @DisplayName("@SkipMiddleware remove um middleware da classe para um endpoint específico")
    void skipRemoveDaClasse() throws Exception {
        executar("semA", null);

        assertThat(chamadas).containsExactly("B.before", "B.after");
    }

    @Test
    @DisplayName("middleware declarado na classe e no método executa uma única vez")
    void semDuplicidade() throws Exception {
        executar("duplicado", null);

        assertThat(chamadas).containsExactly("A.before", "B.before", "B.after", "A.after");
    }

    @Test
    @DisplayName("middleware desabilitado por configuração (sem bean) é ignorado sem afetar os demais")
    void ignoraMiddlewareDesabilitado() throws Exception {
        registrados.remove(A.class);

        executar("semAnotacao", null);

        assertThat(chamadas).containsExactly("B.before", "B.after");
    }

    @Test
    @DisplayName("endpoint de controller sem middlewares não executa nada")
    void controllerSemMiddleware() throws Exception {
        HandlerMethod handler = handler(new SemMiddlewareController(), "metodo");

        assertThat(interceptor.preHandle(request, response, handler)).isTrue();
        interceptor.afterCompletion(request, response, handler, null);

        assertThat(chamadas).isEmpty();
    }

    @Test
    @DisplayName("handler que não é método de controller (ex.: recurso estático) passa direto")
    void handlerQueNaoEhMetodo() throws Exception {
        Object handlerEstatico = new Object();

        assertThat(interceptor.preHandle(request, response, handlerEstatico)).isTrue();
        interceptor.afterCompletion(request, response, handlerEstatico, null);

        assertThat(chamadas).isEmpty();
    }

    @Test
    @DisplayName("se um before falha, os já executados recebem after com o erro e o erro propaga")
    void falhaNoBefore() {
        HandlerMethod handler = handler(new FakeController(), "comFalha");

        assertThatThrownBy(() -> interceptor.preHandle(request, response, handler))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("bloqueado");

        assertThat(chamadas).containsExactly(
                "A.before", "B.before", "Falha.before",
                "B.after(IllegalStateException)", "A.after(IllegalStateException)");
    }

    @Test
    @DisplayName("after não executa duas vezes quando o container chama afterCompletion depois de uma falha no before")
    void afterNaoDuplicaAposFalhaNoBefore() {
        HandlerMethod handler = handler(new FakeController(), "comFalha");
        assertThatThrownBy(() -> interceptor.preHandle(request, response, handler));
        chamadas.clear();

        try {
            interceptor.afterCompletion(request, response, handler, null);
        } catch (Exception e) {
            throw new AssertionError(e);
        }

        assertThat(chamadas).isEmpty();
    }

    @Test
    @DisplayName("erro no after de um middleware não impede o after dos demais")
    void falhaNoAfter() throws Exception {
        executar("comFalhaNoAfter", null);

        assertThat(chamadas).containsExactly(
                "A.before", "B.before", "FalhaNoAfter.before",
                "FalhaNoAfter.after", "B.after", "A.after");
    }

    @Test
    @DisplayName("after recebe a exceção lançada pelo endpoint")
    void afterRecebeExcecaoDoEndpoint() throws Exception {
        executar("semAnotacao", new IllegalArgumentException("x"));

        assertThat(chamadas).containsExactly(
                "A.before", "B.before",
                "B.after(IllegalArgumentException)", "A.after(IllegalArgumentException)");
    }

    @Test
    @DisplayName("afterCompletion sem preHandle prévio não falha")
    void afterSemPreHandle() throws Exception {
        interceptor.afterCompletion(request, response, handler(new FakeController(), "semAnotacao"), null);

        assertThat(chamadas).isEmpty();
    }

    private void executar(String metodo, Exception excecaoDoEndpoint) throws Exception {
        HandlerMethod handler = handler(new FakeController(), metodo);
        assertThat(interceptor.preHandle(request, response, handler)).isTrue();
        interceptor.afterCompletion(request, response, handler, excecaoDoEndpoint);
    }

    private static HandlerMethod handler(Object controller, String metodo) {
        try {
            return new HandlerMethod(controller, controller.getClass().getMethod(metodo));
        } catch (NoSuchMethodException e) {
            throw new IllegalArgumentException(e);
        }
    }

    // ----------------------------------------------------------------- fixtures

    @UseMiddleware({A.class, B.class})
    public static class FakeController {
        public void semAnotacao() {}

        @UseMiddleware(C.class)
        public void comExtra() {}

        @SkipMiddleware(A.class)
        public void semA() {}

        @UseMiddleware(A.class)
        public void duplicado() {}

        @UseMiddleware({Falha.class, C.class})
        public void comFalha() {}

        @UseMiddleware(FalhaNoAfter.class)
        public void comFalhaNoAfter() {}
    }

    public static class SemMiddlewareController {
        public void metodo() {}
    }

    abstract static class Gravador implements EndpointMiddleware {
        private final List<String> chamadas;

        Gravador(List<String> chamadas) {
            this.chamadas = chamadas;
        }

        @Override
        public void before(HttpServletRequest request, HttpServletResponse response) {
            chamadas.add(getClass().getSimpleName() + ".before");
        }

        @Override
        public void after(HttpServletRequest request, HttpServletResponse response, Exception ex) {
            String sufixo = ex == null ? "" : "(" + ex.getClass().getSimpleName() + ")";
            chamadas.add(getClass().getSimpleName() + ".after" + sufixo);
        }
    }

    static final class A extends Gravador {
        A(List<String> c) { super(c); }
    }

    static final class B extends Gravador {
        B(List<String> c) { super(c); }
    }

    static final class C extends Gravador {
        C(List<String> c) { super(c); }
    }

    static final class Falha extends Gravador {
        Falha(List<String> c) { super(c); }

        @Override
        public void before(HttpServletRequest request, HttpServletResponse response) {
            super.before(request, response);
            throw new IllegalStateException("bloqueado");
        }
    }

    static final class FalhaNoAfter extends Gravador {
        FalhaNoAfter(List<String> c) { super(c); }

        @Override
        public void after(HttpServletRequest request, HttpServletResponse response, Exception ex) {
            super.after(request, response, ex);
            throw new IllegalStateException("falha no after");
        }
    }
}
