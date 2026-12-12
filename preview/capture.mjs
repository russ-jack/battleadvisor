import http from 'node:http';
import fs from 'node:fs/promises';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { chromium } from 'playwright';

const here = path.dirname(fileURLToPath(import.meta.url));
const root = path.resolve(here);
const MIME = {
  '.html': 'text/html; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.js': 'text/javascript; charset=utf-8',
  '.mjs': 'text/javascript; charset=utf-8',
  '.json': 'application/json; charset=utf-8',
  '.woff2': 'font/woff2',
  '.png': 'image/png',
  '.svg': 'image/svg+xml'
};

function createServer() {
  return http.createServer(async (request, response) => {
    try {
      const url = new URL(request.url, 'http://127.0.0.1');
      let pathname = decodeURIComponent(url.pathname);
      if (pathname === '/') {
        pathname = '/index.html';
      }
      const filePath = path.resolve(root, `.${pathname}`);
      if (!filePath.startsWith(root + path.sep)) {
        response.writeHead(403).end('Forbidden');
        return;
      }
      const data = await fs.readFile(filePath);
      response.writeHead(200, {
        'Content-Type': MIME[path.extname(filePath).toLowerCase()] ?? 'application/octet-stream',
        'Cache-Control': 'no-store'
      });
      response.end(data);
    } catch {
      response.writeHead(404).end('Not found');
    }
  });
}

function contains(a, b) {
  return !(a.right <= b.x || a.x >= b.right || a.bottom <= b.y || a.y >= b.bottom);
}

function assert(condition, message) {
  if (!condition) {
    throw new Error(message);
  }
}

const server = createServer();
await new Promise((resolve) => server.listen(0, '127.0.0.1', resolve));
const port = server.address().port;
const baseUrl = `http://127.0.0.1:${port}/`;

const browser = await chromium.launch({ headless: true });
const page = await browser.newPage({
  viewport: { width: 1280, height: 720 },
  deviceScaleFactor: 1
});

const consoleErrors = [];
page.on('console', (message) => {
  if (message.type() === 'error') {
    consoleErrors.push(message.text());
  }
});
page.on('pageerror', (error) => consoleErrors.push(String(error)));

await page.goto(baseUrl, { waitUntil: 'load' });
await page.waitForFunction(() => window.__previewReady === true || window.__previewError, null, { timeout: 15000 });
const previewError = await page.evaluate(() => window.__previewError ?? null);
if (previewError) {
  throw new Error(`Preview failed to boot: ${previewError}`);
}
await page.waitForTimeout(300);

const metrics = await page.evaluate(() => {
  const rect = (selector) => {
    const box = document.querySelector(selector).getBoundingClientRect();
    return {
      x: Math.round(box.x * 100) / 100,
      y: Math.round(box.y * 100) / 100,
      width: Math.round(box.width * 100) / 100,
      height: Math.round(box.height * 100) / 100,
      right: Math.round(box.right * 100) / 100,
      bottom: Math.round(box.bottom * 100) / 100
    };
  };
  const style = (selector, property) => getComputedStyle(document.querySelector(selector))[property];
  return {
    stage: rect('#stage'),
    panel: rect('#advisor'),
    party: rect('.party-rail'),
    enemy: rect('.enemy-card'),
    score: rect('.score-card'),
    panelBackground: style('#advisor', 'backgroundColor'),
    panelBorder: style('#advisor', 'borderTopColor'),
    rows: Array.from(document.querySelectorAll('.hud-row')).map((row) => row.innerText.replace(/\s+/g, ' ').trim()),
    actionOptions: Array.from(document.querySelectorAll('.action-option')).map((row) => row.innerText.replace(/\s+/g, ' ').trim()),
    recommendation: document.querySelector('#recommendation').textContent.trim(),
    recommendationColor: style('#recommendation', 'color'),
    speedLabel: document.querySelector('.speed-chip').textContent.trim(),
    speedColor: style('.speed-chip', 'color'),
    fieldText: document.querySelector('.field-line').textContent.trim(),
    predictionText: document.querySelector('.prediction-line').textContent.trim(),
    switchText: document.querySelector('.switch-line').textContent.trim(),
    hpText: document.querySelector('.hp-numbers').innerText.replace(/\s+/g, ' ').trim(),
    fontLoaded: document.fonts.check('9px "Pixelify Sans"'),
    scale: getComputedStyle(document.querySelector('#stage')).getPropertyValue('--scale').trim(),
    hudVisible: window.__hudVisible === true
  };
});

assert(metrics.fontLoaded, 'Silkscreen font did not load');
assert(Math.abs(metrics.panel.width - 696) < 1, `HUD width should be 696 physical px, got ${metrics.panel.width}`);
assert(Math.abs(metrics.panel.height - 440) < 1, `HUD height should be 440 physical px, got ${metrics.panel.height}`);
assert(Math.abs(metrics.panel.x + metrics.panel.width / 2 - 640) < 1, 'HUD is not horizontally centered');
assert(metrics.panelBackground === 'rgba(17, 17, 22, 0.8)', `Unexpected HUD background: ${metrics.panelBackground}`);
assert(metrics.panelBorder === 'rgb(254, 174, 187)', `Unexpected HUD border: ${metrics.panelBorder}`);
assert(!contains(metrics.panel, metrics.party), 'HUD overlaps the left party rail');
assert(!contains(metrics.panel, metrics.enemy), 'HUD overlaps the right opponent card');
assert(!contains(metrics.panel, metrics.score), 'HUD overlaps the right scoreboard');
assert(metrics.rows.length === 4, `Expected four move rows, got ${metrics.rows.length}`);
assert(metrics.actionOptions.length === 3, `Expected three scored actions, got ${metrics.actionOptions.length}`);
assert(metrics.actionOptions[0].includes('86'), 'The recommended action should include its tactical rating');
assert(metrics.rows[0].includes('2x') && metrics.rows[0].includes('2HKO'), 'Terremoto row is incomplete');
assert(metrics.rows[3].includes('ESTADO'), 'Status move should read ESTADO');
assert(metrics.recommendation === 'ACCIÓN SUGERIDA: ATACAR con Terremoto', `Unexpected recommendation: ${metrics.recommendation}`);
assert(metrics.recommendationColor === 'rgb(124, 252, 154)', `Unexpected recommendation color: ${metrics.recommendationColor}`);
assert(metrics.speedLabel === '[MÁS RÁPIDO]', `Unexpected speed label: ${metrics.speedLabel}`);
assert(metrics.speedColor === 'rgb(124, 252, 154)', `Unexpected speed color: ${metrics.speedColor}`);
assert(metrics.fieldText.includes('Rocas rival'), `Field effects are missing: ${metrics.fieldText}`);
assert(metrics.predictionText.includes('RIVAL PROBABLE') && metrics.predictionText.includes('Escaldar'),
  `Opponent plan must remain visible with field effects: ${metrics.predictionText}`);
assert(metrics.switchText.includes('Skarmory') && metrics.switchText.includes('0x'), `Opponent switch hint is missing: ${metrics.switchText}`);

await page.screenshot({ path: path.join(here, 'hud-preview.png') });

await page.setViewportSize({ width: 1920, height: 1080 });
await page.waitForTimeout(350);
const largeMetrics = await page.evaluate(() => {
  const box = document.querySelector('#advisor').getBoundingClientRect();
  return {
    x: Math.round(box.x),
    y: Math.round(box.y),
    width: Math.round(box.width),
    height: Math.round(box.height),
    center: Math.round(box.x + box.width / 2)
  };
});
assert(Math.abs(largeMetrics.width - 1044) < 2, `1920px HUD width should be 1044, got ${largeMetrics.width}`);
assert(Math.abs(largeMetrics.center - 960) < 2, '1920px HUD is not centered');
await page.screenshot({ path: path.join(here, 'hud-preview-1920x1080.png') });

await page.setViewportSize({ width: 1280, height: 720 });
await page.waitForTimeout(250);
await page.keyboard.press('h');
await page.waitForTimeout(350);
const hiddenOpacity = await page.evaluate(() => getComputedStyle(document.querySelector('#advisor')).opacity);
assert(hiddenOpacity === '0', `H key should hide the HUD, opacity is ${hiddenOpacity}`);
await page.screenshot({ path: path.join(here, 'hud-preview-hidden.png') });

await page.keyboard.press('h');
await page.waitForTimeout(350);
const shownOpacity = await page.evaluate(() => getComputedStyle(document.querySelector('#advisor')).opacity);
assert(shownOpacity === '1', `H key should show the HUD again, opacity is ${shownOpacity}`);

const report = {
  generatedAt: new Date().toISOString(),
  viewport: { width: 1280, height: 720, guiScale: Number(metrics.scale) },
  metrics,
  largeViewport: { width: 1920, height: 1080, ...largeMetrics },
  toggle: { hiddenOpacity, shownOpacity, passed: true },
  layoutChecks: {
    centered: true,
    avoidsPartyRail: true,
    avoidsOpponentCard: true,
    avoidsScoreboard: true
  },
  consoleErrors
};
await fs.writeFile(path.join(here, 'report.json'), JSON.stringify(report, null, 2));

await browser.close();
await new Promise((resolve) => server.close(resolve));

console.log(JSON.stringify({
  ok: true,
  panel: metrics.panel,
  rows: metrics.rows,
  recommendation: metrics.recommendation,
  speed: metrics.speedLabel,
  fontLoaded: metrics.fontLoaded,
  toggle: report.toggle,
  screenshots: ['hud-preview.png', 'hud-preview-1920x1080.png', 'hud-preview-hidden.png'],
  consoleErrors
}, null, 2));
