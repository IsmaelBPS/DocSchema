# AGENTS.md — API (Java / Spring Boot)

Regras para qualquer agente ou pessoa que altere o código em `API/`. Complementa o
[`AGENTS.md` da raiz](../AGENTS.md), que traz o objetivo do projeto e as regras gerais.

**Antes de encerrar qualquer tarefa aqui, rode `./mvnw verify` e veja o build passar.** Se não
conseguir rodar (sem Docker, por exemplo), diga isso explicitamente.

---

## 1. Stack

| Item | Versão | Observação |
|------|--------|------------|
| Java | **25** (LTS) | Mínimo exigido pelo Maven Enforcer. |
| Spring Boot | **4.2.x** | Spring Framework 7, Spring Security 7, Jackson 3, Hibernate 7. |
| Build | Maven 3.9 via wrapper (`./mvnw`) | Nunca dependa de um Maven instalado. |
| Banco | PostgreSQL **19** | Mesma versão no `compose.yaml` e nos testes (Testcontainers). O Flyway do BOM do Boot avisa (WARN) que só foi verificado até o PG 18; funciona, mas acompanhe as atualizações. |
| Pool de conexões | HikariCP | Configurado em `application.yml` (`spring.datasource.hikari.*`). |
| ORM / Migrations | Spring Data JPA (Hibernate) / Flyway | `ddl-auto=validate`: o esquema vem das migrations. |
| Documentação | springdoc-openapi 3 | Spec em `/v3/api-docs`, UI em `/swagger-ui.html`. |
| Segurança | Spring Security, OAuth2 Resource Server (JWT) | |
| Observabilidade | `spring-boot-starter-opentelemetry` + Actuator | OTLP. |
| Testes | JUnit 6, AssertJ, Mockito, Spring Test (MockMvc, RestTestClient), Testcontainers 2, ArchUnit, PIT, JaCoCo | |

**Política de versões:** use sempre a última versão **estável** (GA). Dependências gerenciadas pelo
BOM do Spring Boot **não** levam `<version>` no `pom.xml`. As de fora do BOM ficam em
`<properties>`. Antes de atualizar, confira a versão no Maven Central, rode `./mvnw verify` e o
profile `mutation`. LTS do Java só muda quando sair a próxima LTS e o Spring Boot a suportar.

## 2. Comandos

```bash
./mvnw test                     # unitários + fatias (*Test) — rápido, sem Docker
./mvnw verify                   # + integração (*IT) e E2E (*E2E) com Testcontainers + cobertura mínima
./mvnw -Pmutation verify        # + testes de mutação (PIT); relatório em target/pit-reports/
./mvnw -Psecurity verify        # + SpotBugs/FindSecBugs + OWASP Dependency-Check (env NVD_API_KEY)
./mvnw spring-boot:run          # roda localmente (precisa de PostgreSQL e das variáveis JWT_*)
docker compose up -d            # PostgreSQL local (crie API/.env a partir de .env.example)
```

Relatórios: cobertura em `target/site/jacoco-merged/index.html`, mutação em
`target/pit-reports/index.html`.

## 3. Arquitetura e organização

```
br.com.docschema.api
├── DocSchemaApiApplication
├── shared/                     # reutilizável; NÃO conhece as funcionalidades
│   ├── config/                 # SecurityConfig, OpenApiConfig, ClockConfig
│   ├── error/                  # GlobalExceptionHandler (RFC 9457) + exceções de negócio
│   ├── log/                    # LogSanitizer
│   ├── middleware/             # mecanismo de middlewares + implementações (ratelimit/, audit/)
│   ├── validation/             # validadores reutilizáveis (ex.: @CnpjValido)
│   └── web/                    # tipos do contrato HTTP (ex.: PaginaResponse)
└── <funcionalidade>/           # pacote por funcionalidade (ex.: medicamento/)
    ├── <Entidade>.java         # entidade JPA
    ├── <Entidade>Repository    # Spring Data
    ├── <Entidade>Service       # regras de negócio e transações
    ├── <Entidade>Controller    # HTTP: validação, autorização, documentação
    └── dto/                    # records de request/response
```

Regras (verificadas pelo `ArchitectureTest`, que **não deve ser afrouxado**):

- Controller → Service → Repository. Controller nunca acessa repositório.
- Controllers recebem e devolvem **DTOs (records)**, nunca entidades (evita mass assignment e vazamento).
- `shared` não depende de pacotes de funcionalidade; sem ciclos entre pacotes.
- Injeção **por construtor**; nada de `@Autowired` em campo.
- Sem `System.out`/`printStackTrace`/`java.util.logging`: use SLF4J.
- Tempo via `Clock` injetado (nunca `Instant.now()` direto na lógica), para ser testável.
- `@Transactional(readOnly = true)` no service por padrão; `@Transactional` nos métodos de escrita.
- `spring.jpa.open-in-view=false`: o service devolve DTOs já montados.

**Idioma no código:** domínio e contrato da API em português (`Medicamento`, `numeroRegistro`,
`PaginaResponse`, mensagens de erro). Infraestrutura técnica pode usar termos em inglês
(`SecurityConfig`, `RateLimitMiddleware`, `LogSanitizer`).

## 4. TDD — como escrever código aqui

Todo comportamento novo ou corrigido segue **Red → Green → Refactor**:

1. **Red:** escreva o teste a partir do **requisito** (história, regra de negócio, RFC, norma), não da
   implementação. Rode e **veja falhar pelo motivo certo** (falha de asserção, não erro de compilação
   esquecido). Se o teste passa sem código novo, ele não testa o requisito.
2. **Green:** escreva o mínimo de código de produção para passar.
3. **Refactor:** melhore o código com os testes verdes.
4. Rode `./mvnw verify` e, para lógica não trivial, `./mvnw -Pmutation verify`.

### Contra testes viciados (o teste se adapta ao código)

- **Nunca altere uma asserção só para o teste passar.** Se o teste falhou, primeiro decida quem
  está errado (o código ou o requisito descrito no teste). Mudar o esperado exige justificativa
  baseada no requisito, registrada no PR ou na mensagem de commit.
- **Valores esperados vêm de fora do código:** documentação, normas, exemplos oficiais, cálculo
  feito à mão. Ex.: `CnpjTest` usa CNPJs reais e o exemplo oficial da Receita Federal, não valores
  gerados pela própria implementação.
- Teste **comportamento observável** (entradas/saídas, efeitos, contrato HTTP), não detalhes internos.
  Não use reflexão para ler campos privados nem verifique chamadas internas sem necessidade.
- Nunca faça mock da classe sob teste. Mock só nas fronteiras (repositório no teste de service etc.).
- Cubra os **limites** (valor mínimo, máximo, logo acima/abaixo), nulos, vazios e caminhos de erro.
- Sem `Thread.sleep`: use `Clock` controlável (`support/MutableClock`).
- Teste desabilitado (`@Disabled`) só com motivo e issue/TODO associados; nunca para "passar o build".
- **Testes de mutação** são a prova de que os testes detectam erros: um mutante sobrevivente indica
  teste fraco. Reforce o **teste** (com um cenário que o requisito exige), não o limite do PIT.

### Camadas de teste e convenções

| Tipo | Sufixo | Ferramentas | Roda em | Escopo |
|------|--------|-------------|---------|--------|
| Unitário | `*Test` | JUnit, AssertJ, Mockito | `mvn test` + PIT | Classe isolada, sem Spring. |
| Fatia (slice) | `*Test` | `@WebMvcTest` + `spring-security-test` | `mvn test` + PIT | Controller + segurança + validação + erros. |
| Arquitetura | `*Test` | ArchUnit | `mvn test` | Regras de camadas e de segurança do código. |
| Integração | `*IT` | `@DataJpaTest`/`@SpringBootTest` + Testcontainers | `mvn verify` | Repositório, migrations, pool, banco real. |
| E2E | `*E2E` | App inteira em porta real + `RestTestClient` + JWT real | `mvn verify` | Caixa-preta via HTTP (estenda `support/E2ESupport`). |
| Mutação | — | PIT (`-Pmutation`) | sob demanda/CI | Avalia a força dos testes unitários e de fatia. |

- **Nada de H2** ou banco em memória: integração e E2E usam PostgreSQL real (`support/PostgresContainerConfig`).
- E2E **não** injeta beans da aplicação; fala só por HTTP.
- Nomes de teste e `@DisplayName` em português, descrevendo o comportamento esperado.
- E2E independentes entre si: gere dados únicos (ex.: `numeroRegistroAleatorio()`).

### Limites de qualidade (o build quebra abaixo deles)

| Métrica | Mínimo | Onde |
|---------|--------|------|
| Cobertura de linhas (unit + IT + E2E) | 85% | `coverage.line.minimum` no `pom.xml` |
| Cobertura de branches | 75% | `coverage.branch.minimum` |
| Mutation score (PIT) | 80% | `mutation.threshold` |

Esses números só podem **subir**. Situação atual de referência: ~99% linhas, ~94% branches e 100%
de mutantes mortos.

## 5. Banco de dados

- **Conexões:** vêm **somente** do pool HikariCP gerenciado pelo Spring, configurado em
  `application.yml` / variáveis `DB_POOL_*`. Nunca chame `DataSource.getConnection()` nem
  `DriverManager` (o ArchUnit barra isso). Use repositórios Spring Data, `JdbcClient` ou `JdbcTemplate`.
- **ORM primeiro:** use Spring Data JPA (métodos derivados, `@Query` JPQL com parâmetros nomeados).
- **SQL nativo só quando estritamente necessário** (recurso específico do PostgreSQL, desempenho
  comprovado). Justifique em comentário. **Sempre com parâmetros em bind** (`:nome` / `?`);
  **nunca** concatene ou interpole valores em SQL, nem em `ORDER BY` (use whitelist de colunas).
  `java.sql.Statement` é proibido pelo ArchUnit.
- **Migrations (Flyway)** em `src/main/resources/db/migration`, nome `V<n>__<descricao_em_snake_case>.sql`.
  - Migration aplicada é **imutável**: para mudar o esquema, crie uma nova versão.
  - O Hibernate só valida (`ddl-auto=validate`). Nunca use `update`/`create` fora de teste.
  - Coloque restrições no banco também (NOT NULL, UNIQUE, CHECK, FK): defesa em profundidade.
  - Toda migration nova precisa de teste de integração que a exercite.
- Entidades: id `UUID` atribuído pela aplicação, `@Version` para locking otimista, construtor
  protegido para o JPA e fábrica estática para o domínio.

## 6. Middlewares (aplicar e remover por endpoint)

Mecanismo em `shared/middleware`. Um middleware implementa `EndpointMiddleware` (`before`/`after`)
e é um bean Spring.

```java
@UseMiddleware(RateLimitMiddleware.class)          // todos os endpoints do controller
public class XController {

    @UseMiddleware(AuditLogMiddleware.class)        // acrescenta só neste endpoint
    @PostMapping ...

    @SkipMiddleware(RateLimitMiddleware.class)      // remove o da classe só neste endpoint
    @GetMapping ...
}
```

- Ordem: os da classe, depois os do método; `after` roda na ordem inversa, inclusive em erro.
- **Desligar globalmente:** `app.middleware.<nome>.enabled=false` (o bean não é criado e o
  middleware é ignorado em todos os endpoints).
- Para interromper a requisição, lance uma exceção no `before` e trate-a no `GlobalExceptionHandler`.
- **Criar um novo:** (1) teste unitário do comportamento; (2) classe que implementa
  `EndpointMiddleware`; (3) `@Configuration` com `@ConditionalOnBooleanProperty("app.middleware.<nome>.enabled", matchIfMissing = true)`;
  (4) propriedades em `application.yml`; (5) teste de ligação no `MiddlewareWiringTest` e no `MiddlewareToggleTest`.
- Disponíveis: `RateLimitMiddleware` (429 + Retry-After; em memória, por instância) e
  `AuditLogMiddleware` (trilha de auditoria sanitizada).
- Preocupações globais de segurança (autenticação, cabeçalhos) **não** são middlewares opcionais:
  ficam no `SecurityConfig`.

## 7. Segurança (OWASP)

Referências: OWASP Top 10, OWASP API Security Top 10 (2023), OWASP ASVS, cheat sheets da OWASP.

| Regra | Como está implementado |
|-------|------------------------|
| **Autenticação** obrigatória em `/api/**` (API2) | `SecurityConfig`: OAuth2 Resource Server com JWT (assinatura, expiração, audiência). |
| **Autorização** explícita em todo endpoint (API1/API5) | `@PreAuthorize` com escopo (`SCOPE_<recurso>:read/write`), obrigatório pelo ArchUnit. Verifique a posse do recurso (BOLA) quando houver dados por usuário. |
| **Validação** de toda entrada (ASVS V5) | Bean Validation nos DTOs (`@Valid` obrigatório no `@RequestBody`) e nos parâmetros; tamanhos máximos sempre definidos. |
| **Sem mass assignment** (API3) | Request DTO só com campos permitidos; entidades nunca expostas. |
| **Consumo de recursos** (API4) | Paginação com tamanho máximo de 100; rate limit; timeouts do pool. |
| **Erros sem vazamento** | `GlobalExceptionHandler`: RFC 9457, sem stack trace, sem mensagem interna, sem eco de valores rejeitados. |
| **Injeção** (A03) | ORM/consultas parametrizadas; LIKE escapado pelo Spring Data; `LogSanitizer` contra log injection. |
| **Cabeçalhos de segurança** | CSP restritiva, `nosniff`, `X-Frame-Options: DENY`, `Cache-Control: no-store`, `Referrer-Policy: no-referrer`, HSTS em HTTPS. |
| **Sessão/CSRF** | Stateless; CSRF desligado só na API porque o token vai em header, não em cookie. |
| **CORS** | Desligado (mesma origem). Ao liberar, liste origens explícitas; nunca `*` com credenciais. |
| **Segredos** | Só por variáveis de ambiente; nada sensível em `application*.yml`, testes ou logs. |
| **Logs e auditoria** (A09) | Sem dados pessoais, tokens ou corpo de requisição em log. Valores do cliente passam pelo `LogSanitizer`. |
| **Actuator** | Só `health` e `info` expostos; o resto bloqueado. Health sem detalhes. |
| **Swagger em produção** | Desligado no profile `prod`. |
| **Dependências** (A06) | `./mvnw -Psecurity verify` (Dependency-Check, falha com CVSS ≥ 7) + versões estáveis atualizadas. |
| **SAST** | SpotBugs + FindSecBugs no profile `security`. Exclusões só com justificativa em `spotbugs-exclude.xml`. |
| **Container** | Usuário não-root, imagem JRE, filesystem read-only no compose, portas só em 127.0.0.1. |

Ao criar um endpoint, siga o checklist: escopo no `@PreAuthorize`, `@Valid` + limites nos DTOs,
resposta em DTO, erros pelo `GlobalExceptionHandler`, teste de 401/403/400 no `*ControllerTest`,
documentação OpenAPI e E2E do fluxo principal.

## 8. Documentação da API (OpenAPI / Swagger)

- A especificação é **gerada automaticamente** pelo springdoc a partir do código; não escreva YAML à mão.
- Todo endpoint tem `@Operation` (resumo e escopo exigido) e `@ApiResponse` para cada status
  possível; DTOs têm `@Schema` com descrição e exemplo.
- UI: `http://localhost:8080/swagger-ui.html` · JSON: `/v3/api-docs` (desligados em `prod`).
- Versione a API no caminho (`/api/v1/...`). Mudança incompatível gera nova versão (`/api/v2`).
- O `PlataformaE2E` garante que a spec é gerada e contém os endpoints.

## 9. Observabilidade (OpenTelemetry)

- `spring-boot-starter-opentelemetry` instrumenta traces (HTTP, JDBC) e métricas; os logs já saem
  com `traceId`/`spanId`. Em `prod` os logs são JSON (ECS).
- **Exportação OTLP desligada por padrão.** Ligue com o profile `otel` e
  `OTEL_EXPORTER_OTLP_ENDPOINT` (de preferência um OpenTelemetry Collector).
- **Pendente:** o que coletar além do padrão e qual ferramenta recebe os dados. Não adicione SDKs
  ou agentes de fornecedores específicos sem essa decisão.
- Ao instrumentar algo manualmente, use as APIs do Micrometer Observation/OpenTelemetry e nunca
  coloque dados pessoais em atributos de span ou labels de métrica.

## 10. Configuração

- `application.yml`: base, com padrões seguros para desenvolvimento local.
- `application-prod.yml`: produção (sem padrões para credenciais, Swagger desligado, logs JSON).
- `application-otel.yml`: liga a exportação OTLP.
- Toda variável nova vai para `.env.example` com comentário. Propriedades da aplicação ficam em
  `app.*` com `@ConfigurationProperties` + `@Validated` (configuração inválida impede a subida).
- A aplicação **não sobe sem configuração de JWT** (falha segura): defina `JWT_ISSUER_URI`,
  `JWT_JWK_SET_URI` ou `JWT_PUBLIC_KEY_LOCATION`.

## 11. Definição de pronto (checklist final)

- [ ] Testes escritos antes do código e vistos falhando pelo motivo certo.
- [ ] `./mvnw verify` passando (unit, IT, E2E, cobertura).
- [ ] `./mvnw -Pmutation verify` passando quando houve lógica nova.
- [ ] Endpoint novo: `@PreAuthorize`, validação, DTOs, OpenAPI, testes de 400/401/403/404 e E2E.
- [ ] Mudança de esquema: nova migration Flyway + teste de integração.
- [ ] Sem segredos, dados pessoais ou valores do cliente sem sanitizar em logs.
- [ ] `.env.example`, `application*.yml` e esta documentação atualizados se algo mudou.
- [ ] Resumo honesto do que foi verificado e do que ficou pendente.
