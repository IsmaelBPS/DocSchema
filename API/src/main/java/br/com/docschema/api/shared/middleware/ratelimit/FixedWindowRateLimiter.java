package br.com.docschema.api.shared.middleware.ratelimit;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Rate limit em janela fixa, em memória, por chave (usuário ou IP). Thread-safe.
 *
 * <p>Limitação conhecida: o estado é local à instância. Com várias réplicas, troque a
 * implementação por uma distribuída (ex.: Redis) mantendo o mesmo contrato.
 */
public final class FixedWindowRateLimiter {

    private final int limit;
    private final Duration window;
    private final int maxTrackedKeys;
    private final Clock clock;
    private final Map<String, Window> windows = new ConcurrentHashMap<>();

    public FixedWindowRateLimiter(int limit, Duration window, int maxTrackedKeys, Clock clock) {
        if (limit < 1) {
            throw new IllegalArgumentException("limit deve ser >= 1");
        }
        if (window.isNegative() || window.isZero()) {
            throw new IllegalArgumentException("window deve ser positiva");
        }
        if (maxTrackedKeys < 1) {
            throw new IllegalArgumentException("maxTrackedKeys deve ser >= 1");
        }
        this.limit = limit;
        this.window = window;
        this.maxTrackedKeys = maxTrackedKeys;
        this.clock = clock;
    }

    public RateLimitDecision tryAcquire(String key) {
        Instant now = clock.instant();
        evictExpiredIfFull(now);
        Window current = windows.compute(key, (k, w) ->
                w == null || w.isExpired(now, window) ? new Window(now, 1) : w.increment());
        if (current.count() <= limit) {
            return RateLimitDecision.allow();
        }
        return RateLimitDecision.deny(secondsUntilReset(current, now));
    }

    int trackedKeys() {
        return windows.size();
    }

    private long secondsUntilReset(Window current, Instant now) {
        long millis = Duration.between(now, current.start().plus(window)).toMillis();
        return Math.max(1, (millis + 999) / 1000);
    }

    private void evictExpiredIfFull(Instant now) {
        if (windows.size() >= maxTrackedKeys) {
            windows.values().removeIf(w -> w.isExpired(now, window));
        }
    }

    private record Window(Instant start, long count) {

        boolean isExpired(Instant now, Duration window) {
            return !now.isBefore(start.plus(window));
        }

        Window increment() {
            return new Window(start, count + 1);
        }
    }
}
