package br.com.docschema.api.support;

import java.util.concurrent.ThreadLocalRandom;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.client.RestTestClient;

/**
 * Base dos testes E2E: sobe a aplicação inteira numa porta real, com PostgreSQL real
 * (Testcontainers) e validação real de JWT. Os testes falam com a API só por HTTP (caixa-preta):
 * não injetam serviços nem repositórios.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(PostgresContainerConfig.class)
@ActiveProfiles("test")
public abstract class E2ESupport {

    protected static final TestJwtIssuer JWT = TestJwtIssuer.instance();
    protected static final String LEITURA = "medicamentos:read";
    protected static final String ESCRITA = "medicamentos:write";

    @LocalServerPort
    private int port;

    protected RestTestClient client;

    @DynamicPropertySource
    static void jwtProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.security.oauth2.resourceserver.jwt.public-key-location", JWT::publicKeyLocation);
        registry.add("spring.security.oauth2.resourceserver.jwt.audiences", () -> TestJwtIssuer.AUDIENCE);
    }

    @BeforeEach
    void createClient() {
        client = RestTestClient.bindToServer().baseUrl("http://localhost:" + port).build();
    }

    protected static String bearer(String token) {
        return "Bearer " + token;
    }

    /** Número de registro ANVISA (9 dígitos) aleatório, para os testes não dependerem uns dos outros. */
    protected static String numeroRegistroAleatorio() {
        return String.valueOf(ThreadLocalRandom.current().nextLong(100_000_000L, 1_000_000_000L));
    }
}
