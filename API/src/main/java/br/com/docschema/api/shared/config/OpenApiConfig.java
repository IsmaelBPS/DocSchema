package br.com.docschema.api.shared.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.info.License;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

/**
 * Metadados da especificação OpenAPI. Os endpoints são documentados automaticamente pelo
 * springdoc a partir dos controllers; detalhe-os com @Operation/@ApiResponse/@Schema.
 * Especificação: /v3/api-docs — UI: /swagger-ui.html
 */
@Configuration(proxyBeanMethods = false)
@OpenAPIDefinition(
        info = @Info(
                title = "DocSchema API",
                version = "${app.version}",
                description = "API do DocSchema. Autenticação via token JWT (OAuth2 Bearer).",
                license = @License(name = "AGPL-3.0", url = "https://www.gnu.org/licenses/agpl-3.0.html")),
        security = @SecurityRequirement(name = OpenApiConfig.BEARER_JWT))
@SecurityScheme(
        name = OpenApiConfig.BEARER_JWT,
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT")
public class OpenApiConfig {

    public static final String BEARER_JWT = "bearer-jwt";
}
