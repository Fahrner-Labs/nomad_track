// Render script from pc-design-brief (templates/render.mjs). Copy it next to mockup.html in
// docs/design/<ticket>/ and run it with the project's pinned Playwright:
//   node docs/design/<ticket>/render.mjs docs/design/<ticket>/mockup.html <out-dir>
// <out-dir> lies outside the repository. It receives the PNG sheets to attach to the issue (each
// under 10 MB, split when larger) and report.md (render matrix, contrast, touch targets, coverage).
// Exit code 2 when a contrast pair or a touch target fails. The report is written either way.
import { chromium } from 'playwright';
import { mkdirSync, writeFileSync } from 'node:fs';
import { resolve, join } from 'node:path';
import { pathToFileURL } from 'node:url';

const [, , mockArg, outArg] = process.argv;
if (!mockArg || !outArg) { console.error('usage: node render.mjs <mockup.html> <out-dir>'); process.exit(1); }
const MAX_BYTES = 9.5 * 1024 * 1024;
const url = pathToFileURL(resolve(mockArg)).href;
const out = resolve(outArg); mkdirSync(out, { recursive: true });

const browser = await chromium.launch();
const ctxFor = (w, h, coarse) => browser.newContext({ viewport: { width: w, height: h }, deviceScaleFactor: 1,
  hasTouch: coarse, isMobile: false, reducedMotion: 'reduce' });

// Read the mockup's own configuration.
let page = await (await ctxFor(800, 600, false)).newPage();
await page.goto(url);
const M = await page.evaluate(() => ({ ...MOCK, screens: Object.keys(MOCK.screens), strings: undefined, devices: MOCK.devices,
  sizes: DEVICES }));
const stateFirst = M.devices[0];

// The render matrix: default state at every device × theme × language × variant;
// every other state on the first device, in both themes, in the language with the longest strings.
const frames = [];
const varsOf = (screen) => M.screenVariants?.[screen] || M.variants;   // FAH-707: per-screen lists
const statesOf = (screen) => M.screenStates?.[screen] || M.states;
for (const screen of M.screens) {
  for (const device of M.devices) for (const theme of M.themes) for (const lang of M.langs) for (const variant of varsOf(screen))
    frames.push({ screen, device, theme, lang, state: 'default', variant });
  for (const state of statesOf(screen).filter(s => s !== 'default')) for (const theme of M.themes) for (const variant of (M.stateVariants?.[screen] || [varsOf(screen)[0]]))
    frames.push({ screen, device: stateFirst, theme, lang: M.longestLang || M.langs[0], state, variant });
}

const targetFails = new Map(); let targetsChecked = 0;
const pageErrors = []; // a script error leaves a blank frame; fail the run (FAH-707)
for (const f of frames) {
  const [w, h, pointer] = M.sizes[f.device];
  const ctx = await ctxFor(w, h, pointer === 'coarse');
  const p = await ctx.newPage();
  p.on('pageerror', e => pageErrors.push(`${f.screen}/${f.state}/${f.lang}: ${e.message}`));
  await p.goto(`${url}?${new URLSearchParams({ ...f, bare: '1' })}`);
  await p.evaluate(() => document.fonts.ready);
  f.png = await p.locator('#frame').screenshot();
  if (pointer === 'coarse') {
    const min = f.device === 'android' ? 48 : 44;
    const res = await p.evaluate((min) => {
      const sel = 'a[href],a,button,input,select,textarea,[role=button],[role=tab],[role=link],[role=switch],[role=checkbox]';
      return [...document.querySelectorAll(`#frame :is(${sel}):not([data-target-exempt])`)]
        .filter(e => e.getClientRects().length)
        .map(e => { const r = e.getBoundingClientRect();
          return { what: `${e.tagName.toLowerCase()} "${(e.textContent || e.getAttribute('aria-label') || '').trim().slice(0, 30)}"`,
            w: Math.round(r.width), h: Math.round(r.height), ok: r.width >= min - 0.5 && r.height >= min - 0.5 }; });
    }, min);
    targetsChecked += res.length;
    for (const r of res.filter(r => !r.ok))
      targetFails.set(`${f.screen}|${f.device}|${f.state}|${r.what}`, `| ${f.screen} | ${f.device} | ${f.state} | ${r.what} | ${r.w}×${r.h} | ${min}×${min} |`);
  }
  await ctx.close();
}

// Contrast per colour pair, per theme (WCAG 2: text 4.5:1, non-text 3:1).
const contrast = [];
for (const theme of M.themes) {
  await page.goto(`${url}?${new URLSearchParams({ theme, bare: '1' })}`);
  const rows = await page.evaluate((pairs) => {
    const c = document.createElement('canvas').getContext('2d', { willReadFrequently: true });
    const rgba = (v) => { c.clearRect(0, 0, 1, 1); c.fillStyle = '#000'; c.fillStyle = v; c.fillRect(0, 0, 1, 1);
      const d = c.getImageData(0, 0, 1, 1).data; return [d[0], d[1], d[2], d[3] / 255]; };
    const tok = (n) => getComputedStyle(document.documentElement).getPropertyValue(n).trim();
    const lum = ([r, g, b]) => [r, g, b].map(x => { x /= 255; return x <= 0.04045 ? x / 12.92 : ((x + 0.055) / 1.055) ** 2.4; })
      .reduce((s, x, i) => s + x * [0.2126, 0.7152, 0.0722][i], 0);
    return pairs.map(([fg, bg, kind]) => {
      const b = rgba(tok(bg)), f0 = rgba(tok(fg)), a = f0[3];
      const f = [0, 1, 2].map(i => f0[i] * a + b[i] * (1 - a));
      const L1 = lum(f), L2 = lum(b), ratio = (Math.max(L1, L2) + 0.05) / (Math.min(L1, L2) + 0.05);
      return { fg, bg, kind, fgv: tok(fg), bgv: tok(bg), ratio, ok: ratio >= (kind === 'text' ? 4.5 : 3) };
    });
  }, M.pairs);
  for (const r of rows) contrast.push({ theme, ...r });
}

// Sheets: per screen, one sheet for the default state and one for the other states. Split when too large.
const b64 = (buf) => `data:image/png;base64,${buf.toString('base64')}`;
const label = (f) => [f.device, f.theme, f.lang, f.state, f.variant].join(' · ');
async function sheet(name, title, rows) {
  const html = `<!doctype html><meta charset=utf-8><body style="margin:0;padding:16px;background:#e9e9e9;font:13px system-ui,sans-serif;color:#111">
    <div style="font-weight:600;margin-bottom:12px">${title} · <span style="background:#ffd54a;padding:1px 6px">${M.sampleNote}</span></div>
    ${rows.map(r => `<div style="display:flex;gap:16px;align-items:flex-start;margin-bottom:16px">${r.map(f =>
      `<figure style="margin:0"><figcaption style="margin-bottom:4px">${label(f)}</figcaption><img src="${b64(f.png)}" style="display:block;border:1px solid #bbb"></figure>`).join('')}</div>`).join('')}</body>`;
  const ctx = await ctxFor(1200, 800, false); const p = await ctx.newPage();
  await p.setContent(html); const png = await p.screenshot({ fullPage: true }); await ctx.close();
  if (png.length > MAX_BYTES || (await sizeTooTall(png))) {
    if (rows.length > 1) { const mid = Math.ceil(rows.length / 2);
      return [...await sheet(`${name}-1`, `${title} (part 1)`, rows.slice(0, mid)), ...await sheet(`${name}-2`, `${title} (part 2)`, rows.slice(mid))]; }
    if (rows[0].length > 1) { const mid = Math.ceil(rows[0].length / 2);
      return [...await sheet(`${name}-1`, `${title} (part 1)`, [rows[0].slice(0, mid)]), ...await sheet(`${name}-2`, `${title} (part 2)`, [rows[0].slice(mid)])]; }
  }
  const file = `${name}.png`; writeFileSync(join(out, file), png); return [{ file, bytes: png.length }];
}
async function sizeTooTall(png) { return png.readUInt32BE(20) > 16000; } // PNG height from the IHDR chunk
const sheets = [];
for (const screen of M.screens) {
  const def = frames.filter(f => f.screen === screen && f.state === 'default');
  const rows = []; for (const lang of M.langs) for (const variant of varsOf(screen))
    for (const device of M.devices) rows.push(def.filter(f => f.lang === lang && f.variant === variant && f.device === device));
  sheets.push(...await sheet(`${M.ticket}-${screen}-default`, `${M.ticket} · ${screen} · default state`, rows));
  const st = frames.filter(f => f.screen === screen && f.state !== 'default');
  if (st.length) sheets.push(...await sheet(`${M.ticket}-${screen}-states`, `${M.ticket} · ${screen} · states`,
    M.themes.map(t => st.filter(f => f.theme === t))));
}
await browser.close();

// Report.
const cFails = contrast.filter(r => !r.ok), tFails = [...targetFails.values()];
const report = `# Mockup report: ${M.ticket}

Generated by render.mjs on ${new Date().toISOString().slice(0, 10)}. ${M.sampleNote}.

## Coverage

Rendered ${frames.length} frames: screens ${M.screens.join(', ')}; devices ${M.devices.join(', ')}; themes ${M.themes.join(', ')}; languages ${M.langs.join(', ')}; states ${M.states.join(', ')}; variants ${M.variants.join(', ')}. Default state at every combination; other states on ${stateFirst} in every theme, language ${M.longestLang || M.langs[0]}.
Not shown by this mockup: a real device, a screen reader, the native implementation.

## Sheets

${sheets.map(s => `- ${s.file} (${(s.bytes / 1048576).toFixed(1)} MB)`).join('\n')}

## Contrast (text 4.5:1, non-text 3:1): ${cFails.length ? `${cFails.length} FAIL` : 'all pass'}

| Theme | Foreground | Background | Kind | Ratio | Result |
|---|---|---|---|---|---|
${contrast.map(r => `| ${r.theme} | \`${r.fg}\` ${r.fgv} | \`${r.bg}\` ${r.bgv} | ${r.kind} | ${r.ratio.toFixed(2)}:1 | ${r.ok ? 'pass' : '**FAIL**'} |`).join('\n')}

## Touch targets (44 px web, 48 dp Android, coarse-pointer devices): ${tFails.length ? `${tFails.length} FAIL` : 'all pass'}

${targetsChecked} targets measured.${tFails.length ? `\n\n| Screen | Device | State | Element | Size | Minimum |\n|---|---|---|---|---|---|\n${tFails.join('\n')}` : ''}
`;
writeFileSync(join(out, 'report.md'), report);
console.log(`${frames.length} frames, ${sheets.length} sheets, contrast ${cFails.length} fail, targets ${tFails.length} fail → ${out}`);
if (pageErrors.length) console.error('PAGE ERRORS:', [...new Set(pageErrors)].slice(0, 10));
process.exit(cFails.length || tFails.length || pageErrors.length ? 2 : 0);
