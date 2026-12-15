#!/usr/bin/env node
/**
 * Varredura do Bulário Eletrônico da ANVISA.
 *
 * O QUE O NETWORK DO SITE MOSTRA (verificado)
 * ------------------------------------------
 *  Listagem : POST /api/v1/consulta/bulario/
 *             headers: Authorization: Guest | X-Turnstile-Token: <token> | cookie cf_clearance
 *             body   : {"page":2,"count":10,
 *                       "filter":{"periodoPublicacaoInicial":"1900-01-01T..Z",
 *                                 "periodoPublicacaoFinal":"<HOJE>T03:00:00.000Z"},
 *                       "sorting":{},"group":{},"column":"","order":"ASC"}
 *             resp   : {"content":[ {idProduto, numeroRegistro, nomeProduto, expediente, ...,
 *                                    idBulaPacienteProtegido, idBulaProfissionalProtegido} ], ...}
 *
 *  Download : GET /api/consulta/medicamentos/arquivo/bula/parecer/{JWT}/?Authorization=
 *             (mesmos headers; responde application/force-download, o PDF)
 *
 *  Como a bula é identificada: os campos idBulaPacienteProtegido / idBulaProfissionalProtegido
 *  são JWTs HS512 de vida curta (exp - nbf = 300 s) cujo claim `jti` é o ID interno do arquivo.
 *  O download usa SOMENTE esse JWT; idProduto/numeroRegistro/expediente/numeroTransacao servem
 *  apenas para identificar o item. Como expiram em 5 min, o PDF é baixado logo após listar a página.
 *
 * POR QUE O SCRIPT DIRIGE A UI EM VEZ DE USAR fetch/axios
 * -------------------------------------------------------
 *  - O domínio está atrás do desafio do Cloudflare (`cf-mitigated: challenge` → 403 para curl etc.).
 *  - A API ainda exige um `X-Turnstile-Token` emitido pelo widget do próprio site; sem ele:
 *      403 {"codigo":"turnstile_invalido","mensagem":"Token do Cloudflare Turnstile não informado."}
 *  - Então abrimos o Chrome REAL (processo normal + porta de depuração, sem flags de automação do
 *    Playwright, que fazem o Turnstile falhar com Error 600010), e clicamos na paginação / nos ícones
 *    de PDF como um usuário; o próprio site gera os tokens. O script apenas intercepta as respostas.
 *  - O script NÃO burla o Turnstile (sem solver, sem spoof). Se o Cloudflare pedir interação
 *    humana, resolva-o na janela; o perfil (.browser-profile/) guarda a liberação.
 *
 * "periodoPublicacaoFinal = dia da requisição": a URL inicial é montada com a data de HOJE
 * (America/Sao_Paulo) a cada execução; o SPA a repassa no corpo de todas as chamadas.
 *
 * USO
 *   node scripts/anvisa-bulario.mjs                  # só lista -> data/bulario/<hoje>/items.ndjson
 *   node scripts/anvisa-bulario.mjs --download       # lista + baixa PDFs (paciente e profissional)
 *   node scripts/anvisa-bulario.mjs --discover       # loga as chamadas /api/ enquanto você navega
 *   Destino dos PDFs: BULAS_DIR no .env (ou --bulas-dir). Arquivos: <paciente|profissional>/<nomeProduto>-<numeroRegistro>.<pdf|docx>
 *   Opções: --max-pages N  --start-page N  --delay MS  --out DIR  --only paciente|profissional
 *           --inicio YYYY-MM-DD  --port 9222  --attach (usa Chrome já aberto com --remote-debugging-port)
 *   Retomada: rodar de novo no mesmo dia continua da última página gravada (state.json).
 */
import { chromium } from 'playwright';
import { parseArgs } from 'node:util';
import { spawn } from 'node:child_process';
import fs from 'node:fs/promises';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

// ───────────────────────────── configuração ─────────────────────────────
const ORIGIN = 'https://consultas.anvisa.gov.br';
const LIST_PATH = '/api/v1/consulta/bulario';
const DOWNLOAD_PATH = '/api/consulta/medicamentos/arquivo/bula/parecer/';
const RESPONSE_TIMEOUT_MS = 45_000;
const HUMAN_CHALLENGE_TIMEOUT_MS = 5 * 60_000;

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const PROFILE_DIR = path.join(ROOT, '.browser-profile');

// .env (BULAS_DIR, CHROME_PATH). Variáveis já definidas no ambiente têm prioridade.
try {
  process.loadEnvFile(path.join(ROOT, '.env'));
} catch {}

const { values: opt } = parseArgs({
  options: {
    download: { type: 'boolean', default: false },
    discover: { type: 'boolean', default: false },
    'max-pages': { type: 'string' },
    'start-page': { type: 'string' },
    delay: { type: 'string', default: '1500' },
    out: { type: 'string' },
    'bulas-dir': { type: 'string' },
    inicio: { type: 'string', default: '1900-01-01' },
    only: { type: 'string' },
    port: { type: 'string', default: '9222' },
    attach: { type: 'boolean', default: false },
  },
});

const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
const log = (...a) => console.log(`[${new Date().toISOString().slice(11, 19)}]`, ...a);
const todayBR = () => new Date().toLocaleDateString('sv-SE', { timeZone: 'America/Sao_Paulo' }); // YYYY-MM-DD
const exists = (f) => fs.stat(f).then(() => true, () => false);
const itemKey = (it) => `${it.idProduto}|${it.numeroTransacao ?? it.expediente}`;

/** Nome de arquivo seguro p/ Windows/Linux, preservando acentos e espaços. */
const fileSafe = (s, max = 120) =>
  String(s ?? '')
    .replace(/[<>:"/\\|?*\x00-\x1f]+/g, '_')
    .replace(/\s+/g, ' ')
    .trim()
    .slice(0, max)
    .replace(/[. ]+$/, '');

/** Nome do PDF: `nomeProduto-numeroRegistro` (sem extensão). */
const bulaBaseName = (it) => `${fileSafe(it.nomeProduto) || 'sem-nome'}-${fileSafe(it.numeroRegistro, 30) || 'sem-registro'}`;

function decodeJwt(token) {
  try {
    return JSON.parse(Buffer.from(String(token).split('.')[1], 'base64url').toString('utf8'));
  } catch {
    return null;
  }
}

// ───────────────────────────── Chrome (processo normal + CDP) ─────────────────────────────
const CDP_PORT = Number(opt.port);
const CDP_URL = `http://127.0.0.1:${CDP_PORT}`;
const CHROME_CANDIDATES = [
  process.env.CHROME_PATH,
  'C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe',
  'C:\\Program Files (x86)\\Google\\Chrome\\Application\\chrome.exe',
  path.join(process.env.LOCALAPPDATA ?? '', 'Google\\Chrome\\Application\\chrome.exe'),
  '/usr/bin/google-chrome',
  '/Applications/Google Chrome.app/Contents/MacOS/Google Chrome',
].filter(Boolean);

const cdpAlive = () => fetch(`${CDP_URL}/json/version`).then((r) => r.ok, () => false);

async function launch() {
  if (!(await cdpAlive())) {
    if (opt.attach) throw new Error(`Nenhum Chrome com depuração em ${CDP_URL}.`);
    let exe = null;
    for (const c of CHROME_CANDIDATES) if (await exists(c)) { exe = c; break; }
    if (!exe) throw new Error('Chrome não encontrado. Defina a variável CHROME_PATH.');
    log(`Iniciando Chrome: ${exe}`);
    spawn(exe, [`--remote-debugging-port=${CDP_PORT}`, `--user-data-dir=${PROFILE_DIR}`, '--no-first-run', '--no-default-browser-check', '--start-maximized', 'about:blank'], {
      detached: true,
      stdio: 'ignore',
    }).unref();
    for (let i = 0; i < 40 && !(await cdpAlive()); i++) await sleep(500);
    if (!(await cdpAlive())) throw new Error('Chrome não abriu a porta de depuração a tempo.');
  }
  const browser = await chromium.connectOverCDP(CDP_URL);
  const context = browser.contexts()[0] ?? (await browser.newContext());
  const page = context.pages()[0] ?? (await context.newPage());
  return { browser, context, page };
}

// ───────────────────────────── helpers de UI ─────────────────────────────
const isListResponse = (r) => r.url().includes(LIST_PATH) && r.request().method() === 'POST';
const isDownloadResponse = (r) => r.url().includes(DOWNLOAD_PATH);
const ROWS = 'table tbody tr[ng-repeat]';
const PAGER = 'ul.pagination';

/** Dispara `trigger` e devolve a resposta da listagem correspondente (com retentativas). */
async function listAfter(page, trigger, label) {
  for (let attempt = 1; attempt <= 3; attempt++) {
    try {
      const waiting = page.waitForResponse(isListResponse, { timeout: attempt === 1 ? HUMAN_CHALLENGE_TIMEOUT_MS : RESPONSE_TIMEOUT_MS });
      await trigger();
      const res = await waiting;
      if (res.status() !== 200) throw new Error(`HTTP ${res.status()} ${(await res.text()).slice(0, 200)}`);
      const json = await res.json();
      const sent = res.request().postDataJSON() ?? {};
      return { json, sent };
    } catch (e) {
      log(`  ${label}: tentativa ${attempt}/3 falhou: ${e.message}`);
      if (attempt === 3) throw e;
      await sleep(3000 * attempt);
    }
  }
}

async function waitRows(page, n) {
  await page.waitForFunction(([sel, n]) => document.querySelectorAll(sel).length === n, [ROWS, n], { timeout: RESPONSE_TIMEOUT_MS });
}

const exactPager = (page, n) => page.locator(`${PAGER} a`).filter({ hasText: new RegExp(`^\\s*${n}\\s*$`) });

/** Navega pelo paginador (como um usuário) até a página `n`. */
async function goToPage(page, n) {
  // O paginador mostra uma janela deslizante (« 1 2 3 4 5 6 7 … 888 »; as reticências são decorativas).
  // Sem campo "ir para", avançamos clicando no número visível mais próximo do destino.
  for (let guard = 0; guard < 2000; guard++) {
    const exact = exactPager(page, n);
    if (await exact.count()) return listAfter(page, () => exact.first().click(), `ir p/ página ${n}`);

    const nums = await page.locator(`${PAGER} a`).evaluateAll((as) => as.map((a) => parseInt(a.textContent.trim(), 10)).filter(Number.isFinite));
    const active = parseInt(await page.locator(`${PAGER} li.active a`).first().textContent(), 10);
    const hops = n > active ? nums.filter((v) => v > active && v <= n) : nums.filter((v) => v < active && v >= n);
    if (!hops.length) throw new Error(`Não achei como chegar à página ${n} a partir da ${active}.`);
    const target = n > active ? Math.max(...hops) : Math.min(...hops);
    await listAfter(page, () => exactPager(page, target).first().click(), `salto p/ ${target}`);
    await sleep(Math.min(Number(opt.delay), 800));
  }
  throw new Error(`Não consegui chegar à página ${n}.`);
}

// ───────────────────────────── download pela UI ─────────────────────────────
// A ANVISA serve o arquivo exatamente como foi enviado pela empresa: a maioria é PDF, mas há bulas em DOCX/DOC.
const DOC_EXTS = ['.pdf', '.docx', '.doc', '.rtf', '.odt'];
const stripExt = (f) => f.replace(/\.[^./\\]+$/, '');

/** Detecta o formato pelos primeiros bytes (e pelo filename do Content-Disposition p/ DOCX x ODT). */
function detectExt(buf, disposition) {
  const fromName = /filename="?[^";]*\.([A-Za-z0-9]+)"?/i.exec(disposition ?? '')?.[1]?.toLowerCase();
  if (buf.subarray(0, 4).toString('latin1') === '%PDF') return '.pdf';
  if (buf.subarray(0, 4).equals(Buffer.from([0x50, 0x4b, 0x03, 0x04]))) return fromName === 'odt' ? '.odt' : '.docx'; // zip (OOXML/ODF)
  if (buf.subarray(0, 8).equals(Buffer.from([0xd0, 0xcf, 0x11, 0xe0, 0xa1, 0xb1, 0x1a, 0xe1]))) return '.doc'; // OLE2
  if (buf.subarray(0, 5).toString('latin1') === '{\\rtf') return '.rtf';
  return null;
}

async function findExisting(stem) {
  for (const e of DOC_EXTS) if (await exists(stem + e)) return stem + e;
  return null;
}

async function downloadViaUi(page, rowIdx, tipo, item, { bulasDir, used }) {
  const col = tipo === 'paciente' ? 6 : 7; // colunas: ☐, Medicamento, Empresa, Expediente, Data, Paciente, Profissional, Histórico
  const link = page.locator(ROWS).nth(rowIdx).locator(`td:nth-child(${col}) a[ng-click^="downloadBula"]`);
  if (!(await link.count())) return { ok: false, reason: 'sem link' };

  const tokenField = tipo === 'paciente' ? 'idBulaPacienteProtegido' : 'idBulaProfissionalProtegido';
  const jwt = decodeJwt(item[tokenField]);

  // <BULAS_DIR>/<paciente|profissional>/<nomeProduto>-<numeroRegistro>.<pdf|docx|...>
  // Se OUTRO item já ocupa esse nome (mesmo produto, outra publicação), acrescenta -<id da bula>.
  const key = itemKey(item);
  const base = bulaBaseName(item);
  let stem = path.join(bulasDir, tipo, base);
  if (used.has(stem) && used.get(stem) !== key) stem = path.join(bulasDir, tipo, `${base}-${jwt?.jti ?? item.idProduto}`);
  const already = await findExisting(stem);
  if (already) {
    used.set(stem, key);
    return { ok: true, file: already, skipped: true };
  }
  if (jwt && jwt.exp * 1000 < Date.now()) return { ok: false, reason: 'token expirado' };

  let res;
  for (let attempt = 1; attempt <= 3; attempt++) {
    const waiting = page.waitForResponse(isDownloadResponse, { timeout: RESPONSE_TIMEOUT_MS });
    await link.click();
    res = await waiting;
    if (res.status() === 200) break;
    const body = (await res.text().catch(() => '')).slice(0, 150);
    // O token pode vir com `nbf` poucos segundos à frente do relógio do servidor: espera e tenta de novo.
    if (attempt < 3 && /PrematureJwtException/.test(body)) {
      await sleep(5000);
      continue;
    }
    return { ok: false, reason: `HTTP ${res.status()} ${body}` };
  }
  const buf = await res.body();
  const ext = detectExt(buf, res.headers()['content-disposition']);
  if (!ext) return { ok: false, reason: `formato desconhecido (${res.headers()['content-type']}; início: ${buf.subarray(0, 8).toString('hex')})` };
  const file = stem + ext;
  await fs.writeFile(file, buf);
  used.set(stem, key);
  return { ok: true, file };
}

// ───────────────────────────── modo --discover ─────────────────────────────
async function discover(page, startUrl) {
  log('MODO DISCOVER: navegue/clique no site. Chamadas /api/ serão listadas por 5 min.');
  page.on('request', async (req) => {
    if (!req.url().includes('/api/')) return;
    const h = await req.allHeaders();
    console.log(`→ ${req.method()} ${req.url().slice(0, 150)}\n    auth=${h['authorization']} turnstile=${h['x-turnstile-token'] ? 'sim' : 'não'}`);
    if (req.postData()) console.log(`    body=${req.postData().slice(0, 300)}`);
  });
  page.on('response', (res) => res.url().includes('/api/') && console.log(`← ${res.status()} ${res.headers()['content-type'] ?? ''} ${res.url().slice(0, 110)}`));
  await page.goto(startUrl);
  await sleep(5 * 60_000);
}

// ───────────────────────────── principal ─────────────────────────────
async function main() {
  const hoje = todayBR();
  const startUrl = `${ORIGIN}/#/bulario/q/?periodoPublicacaoInicial=${opt.inicio}&periodoPublicacaoFinal=${hoje}`;
  const outDir = path.resolve(opt.out ?? path.join(ROOT, 'data', 'bulario', hoje));
  const delay = Number(opt.delay);
  const bulasDir = path.resolve(ROOT, opt['bulas-dir'] ?? process.env.BULAS_DIR ?? path.join('data', 'bulas'));

  const { browser, page } = await launch();
  page.on('download', (d) => d.delete().catch(() => {})); // o SPA também dispara um download via blob; já capturamos o corpo

  if (opt.discover) {
    await discover(page, startUrl);
    return browser.close();
  }

  await fs.mkdir(outDir, { recursive: true });
  if (opt.download) {
    for (const tipo of ['paciente', 'profissional']) await fs.mkdir(path.join(bulasDir, tipo), { recursive: true });
    log(`Bulas serão salvas em: ${bulasDir}`);
  }
  const itemsFile = path.join(outDir, 'items.ndjson');
  const stateFile = path.join(outDir, 'state.json');
  const seen = new Set();
  const used = new Map(); // caminho do PDF -> itemKey que o ocupa (evita sobrescrever nomes iguais)
  if (await exists(itemsFile)) {
    for (const l of (await fs.readFile(itemsFile, 'utf8')).split('\n')) {
      if (!l) continue;
      const it = JSON.parse(l);
      seen.add(itemKey(it));
      for (const f of [it._pdf_paciente, it._pdf_profissional]) if (f) used.set(stripExt(f), itemKey(it));
    }
  }
  let lastPage = 0;
  if (await exists(stateFile)) lastPage = JSON.parse(await fs.readFile(stateFile, 'utf8')).lastPage ?? 0;
  const targetStart = opt['start-page'] ? Number(opt['start-page']) : lastPage + 1;

  // 1) abre a consulta com periodoPublicacaoFinal = hoje (força recarga do SPA)
  log(`Abrindo ${startUrl}`);
  await page.goto('about:blank');
  let { json: data, sent } = await listAfter(
    page,
    async () => {
      await page.goto(startUrl, { waitUntil: 'domcontentloaded' });
      log('Aguardando a listagem... (se aparecer desafio do Cloudflare, resolva-o na janela)');
    },
    'carga inicial',
  );
  log(`Filtro enviado pelo site: ${JSON.stringify(sent.filter)}  count=${sent.count}`);
  if (!String(sent.filter?.periodoPublicacaoFinal ?? '').startsWith(hoje)) log(`  ⚠ periodoPublicacaoFinal difere de hoje (${hoje})`);

  const topKeys = Object.keys(data).filter((k) => k !== 'content');
  log('Campos de paginação na resposta:', Object.fromEntries(topKeys.map((k) => [k, data[k]])));
  const lastNumeric = await page.locator(`${PAGER} a`).evaluateAll((as) => Math.max(0, ...as.map((a) => parseInt(a.textContent, 10)).filter(Number.isFinite)));
  const totalPages = data.totalPages ?? data.pages ?? (lastNumeric || null);
  log(`Total aproximado de páginas: ${totalPages ?? '?'} (itens: ${data.totalElements ?? data.total ?? data.totalItems ?? '?'})`);

  let current = sent.page ?? 1;
  if (targetStart !== current) {
    log(`Indo para a página ${targetStart}...`);
    ({ json: data, sent } = await goToPage(page, targetStart));
    current = sent.page;
  }

  // 2) varredura
  const maxPages = opt['max-pages'] ? Number(opt['max-pages']) : Infinity;
  const stats = { itens: 0, novos: 0, pdfs: 0, falhas: 0 };
  let firstFailPage = null; // 1ª página com falha de download: a retomada recomeça dela

  for (let done = 0; done < maxPages; done++) {
    const items = data.content ?? [];
    if (!items.length) break;
    const falhasAntes = stats.falhas;
    await waitRows(page, items.length);

    for (const it of items) {
      it._bulaPacienteId = decodeJwt(it.idBulaPacienteProtegido)?.jti ?? null;
      it._bulaProfissionalId = decodeJwt(it.idBulaProfissionalProtegido)?.jti ?? null;
      it._dataPublicacaoISO = it.data ? new Date(it.data).toISOString() : null;
      it._pagina = current;
    }

    if (opt.download) {
      for (let i = 0; i < items.length; i++) {
        // confere que a linha da tabela corresponde ao item do JSON
        const href = await page.locator(ROWS).nth(i).locator('td:nth-child(2) a').first().getAttribute('href');
        if (!href?.includes(`/${items[i].idProduto}`)) { log(`  linha ${i} não bate com idProduto ${items[i].idProduto}; pulando`); stats.falhas++; continue; }
        for (const tipo of ['paciente', 'profissional']) {
          if (opt.only && opt.only !== tipo) continue;
          try {
            const r = await downloadViaUi(page, i, tipo, items[i], { bulasDir, used });
            if (r.ok) {
              items[i][`_pdf_${tipo}`] = r.file;
              if (!r.skipped) { stats.pdfs++; await sleep(delay); }
            } else if (r.reason !== 'sem link') {
              stats.falhas++;
              log(`  ✗ ${items[i].nomeProduto} [${tipo}]: ${r.reason}`);
            }
          } catch (e) {
            stats.falhas++;
            log(`  ✗ ${items[i].nomeProduto} [${tipo}]: ${e.message}`);
          }
        }
      }
    }

    if (stats.falhas > falhasAntes && firstFailPage === null) firstFailPage = current;

    const novos = items.filter((it) => !seen.has(itemKey(it)));
    for (const it of novos) seen.add(itemKey(it));
    if (novos.length) await fs.appendFile(itemsFile, novos.map((it) => JSON.stringify(it)).join('\n') + '\n');
    stats.itens += items.length;
    stats.novos += novos.length;
    await fs.writeFile(stateFile, JSON.stringify({ lastPage: firstFailPage ? firstFailPage - 1 : current, firstFailPage, totalPages, updatedAt: new Date().toISOString() }));
    log(`página ${current}/${totalPages ?? '?'} ok — ${items.length} itens (${novos.length} novos) | pdfs=${stats.pdfs} falhas=${stats.falhas}`);

    if (done + 1 >= maxPages) break; // não navega p/ uma página que não será processada

    // próxima página: clique em "»" (some/fica disabled na última)
    const next = page.locator(`${PAGER} li`).filter({ has: page.locator('a', { hasText: '»' }) }).first();
    if (!(await next.count()) || /disabled/.test((await next.getAttribute('class')) ?? '')) break;
    if (totalPages && current >= totalPages) break;
    await sleep(delay);
    ({ json: data, sent } = await listAfter(page, () => next.locator('a').click(), `página ${current + 1}`));
    current = sent.page;
  }

  log('Concluído:', stats, `→ ${outDir}`);
  await browser.close(); // via CDP apenas desconecta; o Chrome (e o cf_clearance) permanece
}

main().catch((e) => {
  console.error(e);
  process.exit(1);
});
