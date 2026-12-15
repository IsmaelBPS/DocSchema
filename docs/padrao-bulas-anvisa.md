# Padrão de escrita das bulas (ANVISA)

Base normativa: **RDC nº 47, de 8 de setembro de 2009** (republicada no DOU nº 12, de 19/01/2010), que estabelece as regras de elaboração, harmonização, atualização, publicação e disponibilização de bulas de medicamentos para pacientes e para profissionais de saúde.
Texto: <https://bvsms.saude.gov.br/bvs/saudelegis/anvisa/2009/rdc0047_08_09_2009.html>

> **Como este documento foi feito.** As seções "Norma" foram lidas no texto da RDC 47/2009. As seções "Na prática" vêm da análise de **99 bulas de paciente** baixadas (páginas 1–10 do Bulário, ordenação padrão do site). É uma amostra pequena e não aleatória: serve para calibrar parsers, não para estatística do universo (8.873 registros).
> A página do BVS traz **duas cópias do texto com diferenças** em formatação e em dizeres legais (indicadas abaixo). A RDC 47/2009 não aparece como revogada na própria página; vale confirmar a situação consolidada no site da ANVISA.

Todo medicamento tem **duas bulas** (Art. 6º, §4º): a do **paciente** (VP) e a do **profissional de saúde** (VPS).

---

## 1. Estrutura da bula do paciente (Art. 6º, §1º; Anexo I)

Três partes, nesta ordem:

| Parte | Título |
|---|---|
| I | **IDENTIFICAÇÃO DO MEDICAMENTO** |
| II | **INFORMAÇÕES AO PACIENTE** |
| III | **DIZERES LEGAIS** |

### I – Identificação do medicamento
- Nome comercial (marca) e nome do princípio ativo pela **DCB** (Denominação Comum Brasileira).
- **Apresentações**: forma farmacêutica, concentração por unidade, quantidade líquida total e nº de acessórios dosadores.
- **Via de administração** em CAIXA ALTA e negrito (ex.: `USO ORAL`, `USO SUBCUTÂNEO OU INTRAVENOSO`).
- **Faixa etária** em CAIXA ALTA e negrito (ex.: `USO ADULTO ACIMA DE ___`, `USO PEDIÁTRICO ACIMA DE ___`).
- **Composição**: princípio ativo qualitativa e quantitativamente (com equivalência sal/base quando aplicável) e excipientes qualitativamente, ambos pela DCB.
- Fitoterápicos: espécie e parte da planta usada. Dinamizados: frases da categoria.

### II – Informações ao paciente: as 9 perguntas (fixas e nesta ordem)
1. **PARA QUE ESTE MEDICAMENTO É INDICADO?**
2. **COMO ESTE MEDICAMENTO FUNCIONA?**
3. **QUANDO NÃO DEVO USAR ESTE MEDICAMENTO?**
4. **O QUE DEVO SABER ANTES DE USAR ESTE MEDICAMENTO?**
5. **ONDE, COMO E POR QUANTO TEMPO POSSO GUARDAR ESTE MEDICAMENTO?**
6. **COMO DEVO USAR ESTE MEDICAMENTO?**
7. **O QUE DEVO FAZER QUANDO EU ME ESQUECER DE USAR ESTE MEDICAMENTO?**
8. **QUAIS OS MALES QUE ESTE MEDICAMENTO PODE ME CAUSAR?**
9. **O QUE FAZER SE ALGUÉM USAR UMA QUANTIDADE MAIOR DO QUE A INDICADA DESTE MEDICAMENTO?**

(Na RDC a pergunta 1 está grafada "PARA QUÊ"; nas bulas reais aparece "PARA QUE".)

**Frequência das reações adversas (pergunta 8)**, texto-padrão da norma:

| Categoria | Texto |
|---|---|
| Muito comum | Reação muito comum (ocorre em 10% dos pacientes que utilizam este medicamento) |
| Comum | Reação comum (ocorre entre 1% e 10% dos pacientes que utilizam este medicamento) |
| Incomum | Reação incomum (ocorre entre 0,1% e 1% dos pacientes que utilizam este medicamento) |
| Rara | Reação rara (ocorre entre 0,01% e 0,1% dos pacientes que utilizam este medicamento) |
| Muito rara | Reação muito rara (ocorre em menos de 0,01% dos pacientes que utilizam este medicamento) |

### III – Dizeres legais
- `MS` + nº de registro (9 primeiros dígitos publicados no DOU).
- Responsável técnico: nome, nº de inscrição e **CRF**.
- Razão social, endereço e **CNPJ** do detentor do registro; `Fabricado por:`, `Embalado por:`, `Importado por:` quando for o caso.
- **SAC** (telefone).
- Frase de restrição, quando aplicável. As duas cópias da norma divergem: uma lista "Uso restrito a hospitais", "Venda sob prescrição médica", "Uso sob prescrição médica", "Venda proibida ao comércio"; a outra, "Uso restrito a hospitais", "Uso profissional", "Venda sob prescrição médica", "Dispensação sob prescrição médica".
- Frases de produtos controlados, conforme norma específica.
- Em negrito: **"Esta bula foi aprovada pela Anvisa em (dia/mês/ano)"** ou "Esta bula foi atualizada conforme Bula Padrão aprovada pela Anvisa em (dia/mês/ano)". A norma dispensa a frase nas submissões eletrônicas à ANVISA.
- Símbolo de papel reciclável; logotipo da empresa é opcional.

---

## 2. Estrutura da bula do profissional de saúde (Art. 6º, §2º)

| Parte | Título |
|---|---|
| I | IDENTIFICAÇÃO DO MEDICAMENTO |
| II/III* | INFORMAÇÕES TÉCNICAS AOS PROFISSIONAIS DE SAÚDE |
| — | DIZERES LEGAIS |

\* a numeração romana varia entre as cópias da norma.

Itens fixos, nesta ordem:
1. INDICAÇÕES
2. RESULTADOS DE EFICÁCIA
3. CARACTERÍSTICAS FARMACOLÓGICAS
4. CONTRAINDICAÇÕES (grafado "CONTRA-INDICAÇÕES" na norma)
5. ADVERTÊNCIAS E PRECAUÇÕES
6. INTERAÇÕES MEDICAMENTOSAS
7. CUIDADOS DE ARMAZENAMENTO DO MEDICAMENTO
8. POSOLOGIA E MODO DE USAR
9. REAÇÕES ADVERSAS
10. SUPERDOSE

Frequência das reações adversas em fração: `> 1/10`, `> 1/100 e < 1/10`, `> 1/1.000 e < 1/100`, `> 1/10.000 e < 1/1.000`, `< 1/10.000`.

---

## 3. Formatação (Art. 5º)

| Item | Regra |
|---|---|
| Fonte do corpo | **Times New Roman** |
| Tamanho mínimo | **10 pt** (paciente). Uma das cópias fixa **8 pt** para a bula do profissional |
| Entrelinha mínima | 12 pt (cópia A) ou 11 pt paciente / 9 pt profissional (cópia B) |
| Espaçamento entre letras | no mínimo 10% (cópia A) ou simples, com redução de até -10% (cópia B) |
| Largura de coluna | mínimo 80 mm (cópia A) ou 50 mm (cópia B) |
| Alinhamento | à esquerda (cópia A) ou à esquerda/justificado (cópia B), com ou sem hifenização |
| Títulos | perguntas e itens em **CAIXA ALTA e negrito** |
| Sublinhado e itálico | somente para nomes científicos |
| Cor | texto preto em papel branco |
| Versão ampliada (deficiência visual) | **Verdana, mínimo 24 pt**, texto corrido, sem colunas |
| Braille | conforme diretrizes CBB/ABNT |
| Versão eletrônica | texto corrido, sem colunas |

Margens e tamanho de página: **não constam** do texto lido. O Guia de Submissão Eletrônica de Texto de Bula da ANVISA detalha o arquivo enviado: <https://www.gov.br/anvisa/pt-br/setorregulado/regularizacao/medicamentos/bulas-rotulos-e-nome-comercial/arquivos/guia-submissao-eletronica-v5.pdf>.

---

## 4. Na prática: o que as bulas reais mostram (n = 99 PDFs de paciente)

**Estrutura.** Todas as 99 seguem a estrutura de paciente (nenhuma tem a estrutura de profissional).

| Elemento | Bulas com o elemento |
|---|---|
| Pergunta 1 com o texto exato | 94 |
| Pergunta 2 | 96 |
| Pergunta 3 | 97 |
| Pergunta 4 | 94 |
| Pergunta 5 | 96 |
| Pergunta 6 | 96 |
| Pergunta 7 | 92 |
| Pergunta 8 | 89 |
| Pergunta 9 | 90 |
| Todas as 9, em ordem, por correspondência estrita | 71 |
| `I - IDENTIFICAÇÃO DO MEDICAMENTO` | 68 |
| `II - INFORMAÇÕES AO PACIENTE` | 91 |
| `III - DIZERES LEGAIS` | 95 |

As faltas são, em geral, variações de grafia ou quebra de linha do título ("PODE CAUSAR?" no lugar de "PODE ME CAUSAR?", título partido em duas linhas, acento ausente), não ausência da seção. Um parser deve **normalizar espaços e acentos e tolerar variações**; não pode exigir correspondência literal.

**Texto-padrão recorrente nas seções**

| Frase | Seção | Bulas |
|---|---|---|
| "Número de lote e datas de fabricação e validade: vide embalagem." | 5 | 96 |
| "Antes de usar, observe o aspecto do medicamento." | 5 | 97 |
| "Não use medicamento com o prazo de validade vencido." | 5 | 97 |
| "Guarde-o em sua embalagem original." | 5 | 95 |
| "Todo medicamento deve ser mantido fora do alcance das crianças." | 5 | 76 |
| "Não interrompa o tratamento sem o conhecimento do seu médico." | 6 | 86 |
| "Informe ao seu médico, cirurgião-dentista ou farmacêutico…" | 8 | 97 |
| Classes de frequência de reações ("Reação muito comum…", "entre 1% e 10%"…) | 8 | 60 |
| "…procure rapidamente socorro médico e leve a embalagem ou bula…" | 9 | 98 |
| **Disque-Intoxicação 0800 722 6001** | 9 | 98 |

**Dizeres legais e rodapé**
- `CNPJ`: 95; `Registro`/`MS` + nº: 90; `Importado/Fabricado/Registrado/Embalado por`: 78; `Indústria Brasileira`: 70; `Venda sob prescrição`: 81; SAC/0800: 99.
- "Esta bula foi aprovada pela Anvisa em…": **só 56 de 99**, coerente com a dispensa da frase nas submissões eletrônicas.
- Quase todas terminam com a tabela **"Histórico de alterações do texto de bula"** (94 de 99), com colunas "Dados da submissão eletrônica", "Dados da petição/notificação que altera a bula" e "Dados das alterações de bulas" (data de aprovação, itens de bula, versões VP/VPS, apresentações relacionadas).
  - Cuidado ao extrair texto: essa tabela repete os **títulos das seções** ("9 – Reações Adversas", "5. ADVERTÊNCIAS E PRECAUÇÕES"…), o que gera falsos positivos de cabeçalho e pode parecer estrutura de profissional.

**Convenções não previstas na norma** (práticas das empresas)
- Capa com nome, princípio ativo, forma, concentração e fabricante antes do bloco I.
- Rodapé/cabeçalho repetido a cada página, do tipo `Bula do paciente – NOME (princípio ativo) – código_interno – Mês/Ano` (código tipo `Arixtra_BU_PAC_003`). O código e o formato variam por empresa.
- Marcadores `VP`/`VPS` aparecem sobretudo na tabela de histórico, não como rodapé padronizado.
- Subtítulos livres dentro das perguntas (ex.: "Cuidados de armazenamento", "Aspectos físicos", "Sintomas e Sinais", "Tratamento").

## 5. Formatos de arquivo
O Bulário serve o arquivo **como a empresa o enviou**. Nas 100 bulas de paciente das páginas 1–10, 99 eram PDF e 1 era **DOCX** (CAPS-IPEN). Um pipeline deve tratar ao menos PDF e DOCX.

## Sugestão para o schema (DocSchema)
```jsonc
{
  "tipo": "paciente",                 // "paciente" | "profissional"
  "identificacao": { "nome", "principioAtivo", "apresentacoes", "via", "faixaEtaria", "composicao", "excipientes" },
  "secoes": {                         // chaves 1..9 (paciente) ou 1..10 (profissional)
    "1": { "titulo": "PARA QUE ESTE MEDICAMENTO É INDICADO?", "texto": "" }
  },
  "dizeresLegais": { "registroMS", "responsavelTecnico", "crf", "empresa", "cnpj", "fabricadoPor", "importadoPor", "sac", "restricao", "aprovadaEm" },
  "historico": [ { "dataExpediente", "assunto", "dataAprovacao", "itensBula", "versoes", "apresentacoes" } ]
}
```

## Fontes
- [RDC nº 47/2009, texto republicado no DOU nº 12 de 19/01/2010 (BVS/Ministério da Saúde)](https://bvsms.saude.gov.br/bvs/saudelegis/anvisa/2009/rdc0047_08_09_2009.html)
- [Guia de Submissão Eletrônica de Texto de Bula (ANVISA)](https://www.gov.br/anvisa/pt-br/setorregulado/regularizacao/medicamentos/bulas-rotulos-e-nome-comercial/arquivos/guia-submissao-eletronica-v5.pdf)
