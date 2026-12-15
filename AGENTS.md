# AGENTS.md — DocSchema

Instruções para **qualquer agente de IA** (Claude Code, Codex, Copilot, Cursor, Gemini etc.) e para
pessoas que trabalham neste repositório. Segue a convenção aberta [AGENTS.md](https://agents.md):
este arquivo vale para o repositório inteiro, e cada subdiretório pode ter um `AGENTS.md` próprio
com regras mais específicas. **O arquivo mais próximo do código que você está alterando tem
prioridade**, e um pedido explícito do usuário prevalece sobre os dois.

> Leia também: [`API/AGENTS.md`](API/AGENTS.md) antes de tocar em qualquer coisa dentro de `API/`.

---

## 1. Objetivo do projeto

O **DocSchema** reúne as **bulas de medicamentos publicadas no Bulário Eletrônico da ANVISA**,
extrai delas o conteúdo em um **formato estruturado (schema)** e o disponibiliza por meio de uma
**API REST**.

As bulas seguem um padrão normativo (**RDC nº 47/2009**): toda bula de paciente tem identificação,
as 9 perguntas fixas e os dizeres legais; a de profissional tem 10 itens técnicos fixos. Esse padrão,
o que as bulas reais mostram (variações de grafia, tabela de histórico, PDF e DOCX) e uma
**proposta de schema** estão em [`docs/padrao-bulas-anvisa.md`](docs/padrao-bulas-anvisa.md).
**Leia esse documento antes de modelar qualquer coisa relacionada a bulas.**

- **Coleta** (`scripts/`, Node.js): percorre o Bulário Eletrônico, grava os metadados de cada item
  (produto, número de registro, empresa, CNPJ, expediente, datas) e baixa os arquivos das bulas
  (versões paciente e profissional).
- **API** (`API/`, Java + Spring Boot): fonte oficial dos dados estruturados para os consumidores,
  com autenticação, documentação OpenAPI e persistência em PostgreSQL.

> **Ainda em aberto** (pergunte ao responsável antes de assumir): o schema final das bulas (a
> proposta em `docs/` é um ponto de partida), onde roda a extração (PDF/DOCX → schema), quem consome
> a API e como os dados coletados entram nela. Não invente requisitos para preencher essas lacunas:
> proponha e peça confirmação.

## 2. Estrutura do repositório

| Caminho              | O que é                                                                 |
|----------------------|-------------------------------------------------------------------------|
| `API/`               | **Todo o código da API** (Java/Spring Boot). Regras em `API/AGENTS.md`. |
| `scripts/`           | Scripts Node.js de coleta do Bulário (`npm run bulario`).               |
| `docs/`              | Documentação de domínio (ex.: padrão normativo das bulas da ANVISA).    |
| `data/`              | Dados gerados pelos scripts. **Não versionado.**                        |
| `.browser-profile/`  | Perfil do Chrome usado pelo coletor (contém cookies). **Não versionado, nunca leia nem envie.** |
| `AGENTS.md`          | Este arquivo. `CLAUDE.md` apenas importa este.                          |

## 3. Regras gerais (valem para todo o repositório)

1. **Segurança primeiro.** Siga OWASP Top 10, OWASP API Security Top 10 e OWASP ASVS. Na dúvida
   entre conveniência e segurança, escolha segurança e explique o motivo.
2. **Nunca versione segredos.** `.env`, chaves, tokens, senhas e o `.browser-profile/` ficam fora do
   Git. Configuração sensível vem só de variáveis de ambiente. Use `.env.example` para documentar.
3. **Versões estáveis mais recentes.** Ao adicionar ou atualizar dependências, use a última versão
   **GA/estável** (nunca SNAPSHOT, alpha, beta, milestone ou RC). Confirme no registro oficial
   (Maven Central, npm), não pela memória do modelo.
4. **TDD obrigatório no código de produção.** O teste vem antes do código. Detalhes em `API/AGENTS.md`.
5. **Não enfraqueça barreiras de qualidade** (cobertura, mutação, ArchUnit, SpotBugs, validações,
   regras de segurança) para fazer algo passar. Se uma regra estiver errada, mude-a explicitamente
   e justifique.
6. **Escopo mínimo.** Faça o que foi pedido. Mudanças fora do escopo: proponha, não execute.
7. **Idioma.** Documentação, mensagens de commit, mensagens de erro da API e nomes do domínio em
   **português (pt-BR)**. Termos técnicos consagrados podem ficar em inglês (veja `API/AGENTS.md`).
8. **Git.** Não faça commit, push ou reescrita de histórico sem pedido explícito. Não faça commit
   direto na `main`: crie um branch (`feat/...`, `fix/...`, `docs/...`). Mensagens no padrão
   [Conventional Commits](https://www.conventionalcommits.org/pt-br/v1.0.0/):
   `<tipo>(<escopo opcional>): <descrição>`. Tipos: `feat`, `fix`, `docs`, `test`, `refactor`,
   `perf`, `build`, `ci`, `chore`, `style`, `revert`; mudança incompatível leva `!` (ex.: `feat(api)!:`)
   e rodapé `BREAKING CHANGE:`. Descrição em português, no imperativo, minúscula, sem ponto final
   (ex.: `feat(api): adiciona endpoint de busca de bulas`). Commits pequenos, um assunto por commit.
9. **Reporte com honestidade.** Diga o que foi verificado (e como) e o que não foi. Nunca declare
   "testes passando" sem tê-los rodado.

## 4. Decisões pendentes

Não tome estas decisões sozinho; registre a proposta e peça confirmação:

| Tema | Situação atual |
|------|----------------|
| Ferramenta de observabilidade (destino dos dados OpenTelemetry) | Indefinida. Exportação OTLP desligada por padrão; profile `otel` liga. `grafana/otel-lgtm` no `compose.yaml` é só para desenvolvimento. |
| Quais sinais/métricas coletar | Indefinido. Hoje: traces HTTP/JDBC, métricas padrão do Micrometer, logs com traceId. |
| Provedor de identidade (emissor dos JWT) | Indefinido. A API é um OAuth2 Resource Server genérico (issuer, JWKS ou chave pública). |
| Modelo de dados das bulas estruturadas | Proposta em `docs/padrao-bulas-anvisa.md`, ainda não implementada. A API tem só o recurso de referência `medicamentos`. |
| Pipeline de extração (PDF/DOCX → schema) | Indefinido: linguagem, local (coletor ou API) e ferramentas. |
| Integração coletor → API | Indefinida. |

## 5. Verificação rápida

```bash
cd API
./mvnw verify                 # unitários + integração + E2E + cobertura (requer Docker)
./mvnw -Pmutation verify      # + testes de mutação (PIT)
./mvnw -Psecurity verify      # + SpotBugs/FindSecBugs + OWASP Dependency-Check (requer NVD_API_KEY)
```
