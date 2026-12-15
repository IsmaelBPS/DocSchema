package br.com.docschema.api.shared.middleware;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.docschema.api.medicamento.MedicamentoController;
import br.com.docschema.api.medicamento.MedicamentoService;
import br.com.docschema.api.medicamento.dto.MedicamentoResponse;
import br.com.docschema.api.shared.config.ClockConfig;
import br.com.docschema.api.shared.config.SecurityConfig;
import br.com.docschema.api.shared.middleware.audit.AuditEntry;
import br.com.docschema.api.shared.middleware.audit.AuditLogConfig;
import br.com.docschema.api.shared.middleware.audit.AuditSink;
import br.com.docschema.api.shared.middleware.ratelimit.RateLimitConfig;
import br.com.docschema.api.shared.web.PaginaResponse;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Os middlewares declarados com @UseMiddleware realmente executam nos endpoints do Spring MVC. */
@WebMvcTest(controllers = MedicamentoController.class, properties = {
    "app.middleware.rate-limit.limit=2",
    "app.middleware.rate-limit.window=1h",
})
@Import({SecurityConfig.class, ClockConfig.class, RateLimitConfig.class, AuditLogConfig.class,
    MiddlewareWiringTest.CapturingAuditSink.class})
class MiddlewareWiringTest {

    private static final MedicamentoResponse SUALIV = new MedicamentoResponse(UUID.randomUUID(), "104810122",
            "SUALIV", "1FARMA", "48113906000149", Instant.parse("2026-12-01T10:15:30Z"));

    @Autowired
    private MockMvc mvc;

    @Autowired
    private CapturingAuditSink auditoria;

    @MockitoBean
    private MedicamentoService service;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @BeforeEach
    void setUp() {
        auditoria.entries.clear();
        when(service.listar(any(), anyInt(), anyInt())).thenReturn(new PaginaResponse<>(List.of(), 0, 20, 0, 0));
        when(service.criar(any())).thenReturn(SUALIV);
    }

    @Test
    @DisplayName("rate limit aplicado no controller responde 429 + Retry-After ao passar do limite")
    void rateLimitNoController() throws Exception {
        var usuario = jwt().jwt(j -> j.subject("rate-limit-wiring"))
                .authorities(new SimpleGrantedAuthority("SCOPE_medicamentos:read"));

        mvc.perform(get("/api/v1/medicamentos").with(usuario)).andExpect(status().isOk());
        mvc.perform(get("/api/v1/medicamentos").with(usuario)).andExpect(status().isOk());
        mvc.perform(get("/api/v1/medicamentos").with(usuario))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().string(HttpHeaders.RETRY_AFTER, "3600"))
                .andExpect(jsonPath("$.title").value("Muitas requisições"));
    }

    @Test
    @DisplayName("auditoria aplicada só no POST registra a escrita e não registra a leitura")
    void auditoriaSoNoEndpointDeEscrita() throws Exception {
        mvc.perform(get("/api/v1/medicamentos").with(jwt().jwt(j -> j.subject("auditado"))
                        .authorities(new SimpleGrantedAuthority("SCOPE_medicamentos:read"))))
                .andExpect(status().isOk());
        mvc.perform(post("/api/v1/medicamentos")
                        .with(jwt().jwt(j -> j.subject("auditado"))
                                .authorities(new SimpleGrantedAuthority("SCOPE_medicamentos:write")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"numeroRegistro":"104810122","nomeProduto":"SUALIV",
                                 "razaoSocial":"1FARMA","cnpj":"48113906000149"}
                                """))
                .andExpect(status().isCreated());

        assertThat(auditoria.entries).containsExactly(
                new AuditEntry("POST", "/api/v1/medicamentos", 201, "auditado", null));
    }

    /** Substitui o destino padrão (log) para o teste ler o que foi auditado. */
    static class CapturingAuditSink implements AuditSink {

        final List<AuditEntry> entries = new CopyOnWriteArrayList<>();

        @Override
        public void record(AuditEntry entry) {
            entries.add(entry);
        }
    }
}
