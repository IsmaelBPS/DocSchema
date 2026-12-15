package br.com.docschema.api.shared.middleware.ratelimit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import br.com.docschema.api.support.MutableClock;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class FixedWindowRateLimiterTest {

    private static final Duration JANELA = Duration.ofSeconds(60);

    private MutableClock clock;
    private FixedWindowRateLimiter limiter;

    @BeforeEach
    void setUp() {
        clock = new MutableClock(Instant.parse("2026-01-01T00:00:00Z"));
        limiter = new FixedWindowRateLimiter(3, JANELA, 100, clock);
    }

    @Test
    @DisplayName("permite exatamente 'limite' requisições dentro da janela")
    void permiteAteOLimite() {
        assertThat(limiter.tryAcquire("cliente").allowed()).isTrue();
        assertThat(limiter.tryAcquire("cliente").allowed()).isTrue();
        assertThat(limiter.tryAcquire("cliente").allowed()).isTrue();
        assertThat(limiter.tryAcquire("cliente").allowed()).isFalse();
    }

    @Test
    @DisplayName("informa em quantos segundos o cliente pode tentar de novo")
    void informaRetryAfter() {
        consumir("cliente", 3);
        clock.advance(Duration.ofSeconds(20));

        RateLimitDecision decisao = limiter.tryAcquire("cliente");

        assertThat(decisao.allowed()).isFalse();
        assertThat(decisao.retryAfterSeconds()).isEqualTo(40);
    }

    @Test
    @DisplayName("arredonda o retry-after para cima e nunca devolve menos de 1 segundo")
    void retryAfterArredondadoParaCima() {
        consumir("cliente", 3);
        clock.advance(Duration.ofMillis(59_500));

        assertThat(limiter.tryAcquire("cliente").retryAfterSeconds()).isEqualTo(1);
    }

    @Test
    @DisplayName("requisição permitida não tem retry-after")
    void permitidaSemRetryAfter() {
        assertThat(limiter.tryAcquire("cliente").retryAfterSeconds()).isZero();
    }

    @Test
    @DisplayName("libera novamente quando a janela termina")
    void liberaAposAJanela() {
        consumir("cliente", 3);
        clock.advance(JANELA.minusMillis(1));
        assertThat(limiter.tryAcquire("cliente").allowed()).isFalse();

        clock.advance(Duration.ofMillis(1));

        assertThat(limiter.tryAcquire("cliente").allowed()).isTrue();
    }

    @Test
    @DisplayName("clientes diferentes têm contadores independentes")
    void contadoresIndependentes() {
        consumir("a", 3);

        assertThat(limiter.tryAcquire("a").allowed()).isFalse();
        assertThat(limiter.tryAcquire("b").allowed()).isTrue();
    }

    @Test
    @DisplayName("descarta janelas expiradas quando o número de chaves passa do máximo")
    void descartaJanelasExpiradas() {
        FixedWindowRateLimiter pequeno = new FixedWindowRateLimiter(1, JANELA, 2, clock);
        pequeno.tryAcquire("a");
        pequeno.tryAcquire("b");
        clock.advance(JANELA);

        pequeno.tryAcquire("c");

        assertThat(pequeno.trackedKeys()).isEqualTo(1);
    }

    @Test
    @DisplayName("não descarta janelas ainda ativas")
    void naoDescartaJanelasAtivas() {
        FixedWindowRateLimiter pequeno = new FixedWindowRateLimiter(1, JANELA, 2, clock);
        pequeno.tryAcquire("a");
        pequeno.tryAcquire("b");

        pequeno.tryAcquire("c");

        assertThat(pequeno.trackedKeys()).isEqualTo(3);
        assertThat(pequeno.tryAcquire("a").allowed()).isFalse();
    }

    @Test
    @DisplayName("não descarta nada enquanto o número de chaves está no máximo")
    void naoDescartaNoMaximo() {
        FixedWindowRateLimiter pequeno = new FixedWindowRateLimiter(1, JANELA, 2, clock);
        pequeno.tryAcquire("a");
        clock.advance(JANELA);

        pequeno.tryAcquire("b");

        assertThat(pequeno.trackedKeys()).isEqualTo(2);
    }

    @Test
    @DisplayName("rejeita configuração inválida")
    void rejeitaConfiguracaoInvalida() {
        assertThatIllegalArgumentException().isThrownBy(() -> new FixedWindowRateLimiter(0, JANELA, 10, clock));
        assertThatIllegalArgumentException().isThrownBy(() -> new FixedWindowRateLimiter(1, Duration.ZERO, 10, clock));
        assertThatIllegalArgumentException().isThrownBy(() -> new FixedWindowRateLimiter(1, Duration.ofSeconds(-1), 10, clock));
        assertThatIllegalArgumentException().isThrownBy(() -> new FixedWindowRateLimiter(1, JANELA, 0, clock));
    }

    @Test
    @DisplayName("aceita os menores valores válidos de configuração")
    void aceitaValoresMinimos() {
        FixedWindowRateLimiter minimo = new FixedWindowRateLimiter(1, Duration.ofMillis(1), 1, clock);

        assertThat(minimo.tryAcquire("a").allowed()).isTrue();
        assertThat(minimo.tryAcquire("a").allowed()).isFalse();
    }

    private void consumir(String chave, int vezes) {
        for (int i = 0; i < vezes; i++) {
            limiter.tryAcquire(chave);
        }
    }
}
