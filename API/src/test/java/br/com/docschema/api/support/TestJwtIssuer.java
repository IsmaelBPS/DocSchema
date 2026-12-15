package br.com.docschema.api.support;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

/**
 * Emissor de JWT apenas para testes. Gera um par de chaves RSA novo a cada execução (nenhuma chave
 * é versionada) e grava a chave pública em arquivo temporário, que a aplicação carrega pela
 * configuração padrão {@code spring.security.oauth2.resourceserver.jwt.public-key-location}.
 * Assim os testes E2E exercitam a validação real de assinatura, expiração e audiência.
 */
public final class TestJwtIssuer {

    public static final String AUDIENCE = "docschema-api";

    private static final TestJwtIssuer INSTANCE = new TestJwtIssuer();

    private final NimbusJwtEncoder encoder;
    private final NimbusJwtEncoder outroEmissor;
    private final Path publicKeyFile;

    private TestJwtIssuer() {
        KeyPair keyPair = novoParDeChaves();
        this.encoder = encoderPara(keyPair);
        this.outroEmissor = encoderPara(novoParDeChaves());
        this.publicKeyFile = gravarChavePublica((RSAPublicKey) keyPair.getPublic());
    }

    public static TestJwtIssuer instance() {
        return INSTANCE;
    }

    public String publicKeyLocation() {
        return publicKeyFile.toUri().toString();
    }

    public String token(String subject, String... scopes) {
        return token(encoder, subject, AUDIENCE, Instant.now().plus(Duration.ofMinutes(5)), scopes);
    }

    public String expiredToken(String subject, String... scopes) {
        return token(encoder, subject, AUDIENCE, Instant.now().minus(Duration.ofMinutes(5)), scopes);
    }

    public String tokenForAudience(String audience, String subject, String... scopes) {
        return token(encoder, subject, audience, Instant.now().plus(Duration.ofMinutes(5)), scopes);
    }

    /** Token bem formado, mas assinado por uma chave que a API não conhece. */
    public String tokenFromUnknownIssuer(String subject, String... scopes) {
        return token(outroEmissor, subject, AUDIENCE, Instant.now().plus(Duration.ofMinutes(5)), scopes);
    }

    private static String token(NimbusJwtEncoder encoder, String subject, String audience, Instant expiresAt,
            String... scopes) {
        Instant issuedAt = expiresAt.minus(Duration.ofMinutes(10));
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("https://issuer.test.local")
                .subject(subject)
                .audience(List.of(audience))
                .issuedAt(issuedAt)
                .notBefore(issuedAt)
                .expiresAt(expiresAt)
                .claim("scope", String.join(" ", scopes))
                .build();
        JwsHeader header = JwsHeader.with(SignatureAlgorithm.RS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    private static NimbusJwtEncoder encoderPara(KeyPair keyPair) {
        RSAKey jwk = new RSAKey.Builder((RSAPublicKey) keyPair.getPublic())
                .privateKey((RSAPrivateKey) keyPair.getPrivate())
                .build();
        return new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(jwk)));
    }

    private static KeyPair novoParDeChaves() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            return generator.generateKeyPair();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Path gravarChavePublica(RSAPublicKey publicKey) {
        String pem = "-----BEGIN PUBLIC KEY-----\n"
                + Base64.getMimeEncoder(64, "\n".getBytes(StandardCharsets.US_ASCII)).encodeToString(publicKey.getEncoded())
                + "\n-----END PUBLIC KEY-----\n";
        try {
            Path file = Files.createTempFile("docschema-test-jwt", ".pem");
            file.toFile().deleteOnExit();
            Files.writeString(file, pem, StandardCharsets.US_ASCII);
            return file;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
