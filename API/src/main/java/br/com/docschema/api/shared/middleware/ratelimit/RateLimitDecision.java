package br.com.docschema.api.shared.middleware.ratelimit;

/** Resultado de uma tentativa de consumo: se foi permitida e, se não, em quantos segundos tentar de novo. */
public record RateLimitDecision(boolean allowed, long retryAfterSeconds) {

    static RateLimitDecision allow() {
        return new RateLimitDecision(true, 0);
    }

    static RateLimitDecision deny(long retryAfterSeconds) {
        return new RateLimitDecision(false, retryAfterSeconds);
    }
}
