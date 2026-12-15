package br.com.docschema.api.medicamento;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.docschema.api.medicamento.dto.MedicamentoResponse;
import br.com.docschema.api.shared.config.SecurityConfig;
import br.com.docschema.api.shared.error.RecursoDuplicadoException;
import br.com.docschema.api.shared.error.RecursoNaoEncontradoException;
import br.com.docschema.api.shared.web.PaginaResponse;
import org.springframework.dao.DataIntegrityViolationException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(MedicamentoController.class)
@Import(SecurityConfig.class)
class MedicamentoControllerTest {

    private static final String URL = "/api/v1/medicamentos";
    private static final UUID ID = UUID.fromString("0b5a8d2e-3c8f-4e0a-9f55-6d1c9f0e7a11");
    private static final MedicamentoResponse SUALIV = new MedicamentoResponse(ID, "104810122", "SUALIV",
            "1FARMA INDUSTRIA FARMACEUTICA LTDA", "48113906000149", Instant.parse("2026-12-01T10:15:30Z"));
    private static final String CORPO_VALIDO = """
            {"numeroRegistro":"104810122","nomeProduto":"SUALIV",
             "razaoSocial":"1FARMA INDUSTRIA FARMACEUTICA LTDA","cnpj":"48113906000149"}
            """;

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private MedicamentoService service;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Nested
    class Criar {

        @Test
        @DisplayName("201 com Location e corpo quando o token tem escopo de escrita")
        void cria() throws Exception {
            when(service.criar(any())).thenReturn(SUALIV);

            mvc.perform(post(URL).with(escrita()).contentType(MediaType.APPLICATION_JSON).content(CORPO_VALIDO))
                    .andExpect(status().isCreated())
                    .andExpect(header().string("Location", "http://localhost" + URL + "/" + ID))
                    .andExpect(jsonPath("$.id").value(ID.toString()))
                    .andExpect(jsonPath("$.nomeProduto").value("SUALIV"))
                    .andExpect(jsonPath("$.criadoEm").value("2026-12-01T10:15:30Z"));
        }

        @Test
        @DisplayName("401 sem token")
        void semToken() throws Exception {
            mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(CORPO_VALIDO))
                    .andExpect(status().isUnauthorized());
            verifyNoInteractions(service);
        }

        @Test
        @DisplayName("403 com token só de leitura")
        void soLeitura() throws Exception {
            mvc.perform(post(URL).with(leitura()).contentType(MediaType.APPLICATION_JSON).content(CORPO_VALIDO))
                    .andExpect(status().isForbidden());
            verifyNoInteractions(service);
        }

        @Test
        @DisplayName("400 com a lista de campos inválidos, sem ecoar os valores enviados")
        void validacao() throws Exception {
            String invalido = """
                    {"numeroRegistro":"12AB","nomeProduto":" ","razaoSocial":"X","cnpj":"48113906000148"}
                    """;

            mvc.perform(post(URL).with(escrita()).contentType(MediaType.APPLICATION_JSON).content(invalido))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.title").value("Dados inválidos"))
                    .andExpect(jsonPath("$.erros[?(@.campo == 'cnpj')].mensagem").value("CNPJ inválido"))
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.erros[*].campo",
                            containsInAnyOrder("numeroRegistro", "nomeProduto", "cnpj")))
                    .andExpect(content().string(not(containsString("48113906000148"))));
            verifyNoInteractions(service);
        }

        @Test
        @DisplayName("400 com campos obrigatórios ausentes")
        void camposAusentes() throws Exception {
            mvc.perform(post(URL).with(escrita()).contentType(MediaType.APPLICATION_JSON).content("{}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.erros[*].campo",
                            containsInAnyOrder("numeroRegistro", "nomeProduto", "razaoSocial", "cnpj")));
        }

        @Test
        @DisplayName("400 com textos acima do tamanho máximo")
        void tamanhoMaximo() throws Exception {
            String longo = "x".repeat(256);
            String corpo = """
                    {"numeroRegistro":"104810122","nomeProduto":"%s","razaoSocial":"%s","cnpj":"48113906000149"}
                    """.formatted(longo, longo);

            mvc.perform(post(URL).with(escrita()).contentType(MediaType.APPLICATION_JSON).content(corpo))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.erros[*].campo", containsInAnyOrder("nomeProduto", "razaoSocial")));
        }

        @Test
        @DisplayName("400 com JSON malformado, sem detalhes internos do parser")
        void jsonMalformado() throws Exception {
            mvc.perform(post(URL).with(escrita()).contentType(MediaType.APPLICATION_JSON).content("{\"nomeProduto\":"))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().string(not(containsString("tools.jackson"))))
                    .andExpect(content().string(not(containsString("Exception"))));
        }

        @Test
        @DisplayName("409 quando o número de registro já existe")
        void duplicado() throws Exception {
            when(service.criar(any())).thenThrow(new RecursoDuplicadoException("Já existe medicamento com o registro 104810122"));

            mvc.perform(post(URL).with(escrita()).contentType(MediaType.APPLICATION_JSON).content(CORPO_VALIDO))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.detail").value("Já existe medicamento com o registro 104810122"));
        }

        @Test
        @DisplayName("409 genérico, sem detalhes do banco, quando uma restrição de integridade é violada")
        void violacaoDeIntegridade() throws Exception {
            when(service.criar(any())).thenThrow(new DataIntegrityViolationException(
                    "duplicate key value violates unique constraint uk_medicamento_numero_registro"));

            mvc.perform(post(URL).with(escrita()).contentType(MediaType.APPLICATION_JSON).content(CORPO_VALIDO))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.title").value("Conflito"))
                    .andExpect(content().string(not(containsString("uk_medicamento"))));
        }

        @Test
        @DisplayName("415 com content-type diferente de JSON")
        void contentTypeInvalido() throws Exception {
            mvc.perform(post(URL).with(escrita()).contentType(MediaType.TEXT_PLAIN).content("x"))
                    .andExpect(status().isUnsupportedMediaType());
        }
    }

    @Nested
    class BuscarPorId {

        @Test
        @DisplayName("200 com o medicamento")
        void encontrado() throws Exception {
            when(service.buscarPorId(ID)).thenReturn(SUALIV);

            mvc.perform(get(URL + "/" + ID).with(leitura()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.numeroRegistro").value("104810122"));
        }

        @Test
        @DisplayName("404 em formato problem+json quando não existe")
        void naoEncontrado() throws Exception {
            when(service.buscarPorId(ID)).thenThrow(new RecursoNaoEncontradoException("Medicamento", ID));

            mvc.perform(get(URL + "/" + ID).with(leitura()))
                    .andExpect(status().isNotFound())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.status").value(404))
                    .andExpect(jsonPath("$.title").value("Recurso não encontrado"));
        }

        @Test
        @DisplayName("400 quando o id não é um UUID")
        void idInvalido() throws Exception {
            mvc.perform(get(URL + "/nao-e-uuid").with(leitura()))
                    .andExpect(status().isBadRequest());
            verifyNoInteractions(service);
        }

        @Test
        @DisplayName("403 com token sem escopo de leitura")
        void semEscopo() throws Exception {
            mvc.perform(get(URL + "/" + ID).with(jwt()))
                    .andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("500 genérico sem vazar a mensagem da exceção interna")
        void erroInterno() throws Exception {
            when(service.buscarPorId(ID)).thenThrow(new IllegalStateException("conexão jdbc:postgresql://db senha=x"));

            mvc.perform(get(URL + "/" + ID).with(leitura()))
                    .andExpect(status().isInternalServerError())
                    .andExpect(jsonPath("$.status").value(500))
                    .andExpect(content().string(not(containsString("jdbc"))))
                    .andExpect(content().string(not(containsString("senha"))));
        }
    }

    @Nested
    class Listar {

        @Test
        @DisplayName("200 com página de resultados e parâmetros repassados ao serviço")
        void lista() throws Exception {
            when(service.listar(eq("sua"), eq(1), eq(5)))
                    .thenReturn(new PaginaResponse<>(List.of(SUALIV), 1, 5, 6, 2));

            mvc.perform(get(URL).param("nome", "sua").param("pagina", "1").param("tamanho", "5").with(leitura()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.itens[0].nomeProduto").value("SUALIV"))
                    .andExpect(jsonPath("$.totalItens").value(6))
                    .andExpect(jsonPath("$.totalPaginas").value(2));
        }

        @Test
        @DisplayName("usa página 0 e tamanho 20 por padrão")
        void padroes() throws Exception {
            when(service.listar(null, 0, 20)).thenReturn(new PaginaResponse<>(List.of(), 0, 20, 0, 0));

            mvc.perform(get(URL).with(leitura()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.tamanho").value(20));
        }

        @Test
        @DisplayName("400 com tamanho de página acima do máximo (proteção contra consumo excessivo)")
        void tamanhoAcimaDoMaximo() throws Exception {
            mvc.perform(get(URL).param("tamanho", "101").with(leitura()))
                    .andExpect(status().isBadRequest());
            verifyNoInteractions(service);
        }

        @Test
        @DisplayName("aceita o tamanho máximo e o mínimo")
        void limitesAceitos() throws Exception {
            when(service.listar(any(), eq(0), any(Integer.class)))
                    .thenReturn(new PaginaResponse<>(List.of(), 0, 1, 0, 0));

            mvc.perform(get(URL).param("tamanho", "100").with(leitura())).andExpect(status().isOk());
            mvc.perform(get(URL).param("tamanho", "1").with(leitura())).andExpect(status().isOk());
        }

        @Test
        @DisplayName("400 com página negativa, tamanho zero ou filtro longo demais, apontando o parâmetro")
        void parametrosInvalidos() throws Exception {
            mvc.perform(get(URL).param("pagina", "-1").with(leitura()))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.erros[0].campo").value("pagina"))
                    .andExpect(jsonPath("$.erros[0].mensagem").isNotEmpty());
            mvc.perform(get(URL).param("tamanho", "0").with(leitura()))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.erros[0].campo").value("tamanho"));
            mvc.perform(get(URL).param("nome", "x".repeat(101)).with(leitura()))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.erros[0].campo").value("nome"));
            verifyNoInteractions(service);
        }
    }

    @Test
    @DisplayName("respostas da API trazem cabeçalhos de segurança (OWASP Secure Headers)")
    void cabecalhosDeSeguranca() throws Exception {
        when(service.buscarPorId(ID)).thenReturn(SUALIV);

        mvc.perform(get(URL + "/" + ID).with(leitura()))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().string("Content-Security-Policy", "default-src 'none'; frame-ancestors 'none'"))
                .andExpect(header().string("Referrer-Policy", "no-referrer"))
                .andExpect(header().string("Cache-Control", containsString("no-store")));
    }

    private static JwtRequestPostProcessor leitura() {
        return jwt().authorities(new SimpleGrantedAuthority("SCOPE_medicamentos:read"));
    }

    private static JwtRequestPostProcessor escrita() {
        return jwt().authorities(new SimpleGrantedAuthority("SCOPE_medicamentos:write"));
    }
}
