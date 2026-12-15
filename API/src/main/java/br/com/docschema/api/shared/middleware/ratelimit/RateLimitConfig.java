package br.com.docschema.api.shared.middleware.ratelimit;

import java.time.Clock;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Liga/desliga com {@code app.middleware.rate-limit.enabled} (padrão: ligado). */
@Configuration(proxyBeanMethods = false)
@ConditionalOnBooleanProperty(name = "app.middleware.rate-limit.enabled", matchIfMissing = true)
@EnableConfigurationProperties(RateLimitProperties.class)
public class RateLimitConfig {

    @Bean
    RateLimitMiddleware rateLimitMiddleware(RateLimitProperties properties, Clock clock) {
        return new RateLimitMiddleware(new FixedWindowRateLimiter(
                properties.limit(), properties.window(), properties.maxTrackedKeys(), clock));
    }
}
