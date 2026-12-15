# DocSchema

Reúne as bulas de medicamentos do **Bulário Eletrônico da ANVISA**, extrai delas o conteúdo em
formato estruturado e o disponibiliza por meio de uma **API REST**. O padrão das bulas (RDC nº
47/2009) e a proposta de schema estão em [`docs/padrao-bulas-anvisa.md`](docs/padrao-bulas-anvisa.md).

| Parte | Local | Tecnologia |
|-------|-------|------------|
| Coletor de bulas | [`scripts/`](scripts/) | Node.js + Playwright |
| API | [`API/`](API/) | Java 25 + Spring Boot 4.2 + PostgreSQL |

> Regras de desenvolvimento (para pessoas e agentes de IA): [`AGENTS.md`](AGENTS.md) e
> [`API/AGENTS.md`](API/AGENTS.md).

## API

Pré-requisitos: **JDK 25** e **Docker** (para o PostgreSQL local e os testes de integração/E2E).

```bash
cd API
cp .env.example .env              # ajuste DB_PASSWORD e a configuração JWT_*
docker compose up -d              # PostgreSQL 19 em 127.0.0.1:5432
./mvnw spring-boot:run            # API em http://localhost:8080
```

- Documentação interativa (Swagger UI): http://localhost:8080/swagger-ui.html
- Especificação OpenAPI: http://localhost:8080/v3/api-docs
- Health check: http://localhost:8080/actuator/health

Os endpoints de `/api/**` exigem um token JWT (OAuth2 Bearer) com os escopos indicados na
documentação. O provedor de identidade ainda será definido: configure `JWT_ISSUER_URI`,
`JWT_JWK_SET_URI` ou `JWT_PUBLIC_KEY_LOCATION` (veja `API/.env.example`).

### Testes

```bash
./mvnw test                  # unitários, de fatia e de arquitetura
./mvnw verify                # + integração e E2E (Testcontainers) + cobertura mínima
./mvnw -Pmutation verify     # + testes de mutação (PIT)
./mvnw -Psecurity verify     # + análise estática de segurança e dependências vulneráveis
```

## Coletor de bulas

```bash
npm install
npm run bulario              # lista os itens -> data/bulario/<data>/items.ndjson
node scripts/anvisa-bulario.mjs --download   # também baixa os PDFs (BULAS_DIR no .env)
```

Detalhes e opções no cabeçalho de [`scripts/anvisa-bulario.mjs`](scripts/anvisa-bulario.mjs).

## Licença

[AGPL-3.0](LICENSE)
