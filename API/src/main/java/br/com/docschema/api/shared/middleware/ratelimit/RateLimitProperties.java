package br.com.docschema.api.shared.middleware.ratelimit;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

/** Configuração do rate limit ({@code app.middleware.rate-limit.*} no application.yml). */
@Validated
@ConfigurationProperties("app.middleware.rate-limit")
public record RateLimitProperties(
        @DefaultValue("true") boolean enabled,
        @DefaultValue("100") @Min(1) int limit,
        @DefaultValue("1m") @NotNull Duration window,
        @DefaultValue("10000") @Min(1) int maxTrackedKeys) {
}
