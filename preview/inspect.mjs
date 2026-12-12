import http from 'node:http';
import fs from 'node:fs/promises';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { chromium } from 'playwright';

const here = path.dirname(fileURLToPath(import.meta.url));
const root = path.resolve(here);
const MIME = { '.html': 'text/html; charset=utf-8', '.css': 'text/css', '.js': 'text/javascript', '.woff2': 'font/woff2' };
const server = http.createServer(async (req, res) => {
  try {
    const url = new URL(req.url, 'http://x');
    const filePath = path.resolve(root, `.${url.pathname === '/' ? '/index.html' : decodeURIComponent(url.pathname)}`);
    const data = await fs.readFile(filePath);
    res.writeHead(200, { 'Content-Type': MIME[path.extname(filePath)] ?? 'application/octet-stream' });
    res.end(data);
  } catch {
    res.writeHead(404).end('no');
  }
});
await new Promise((r) => server.listen(0, '127.0.0.1', r));
const browser = await chromium.launch();
const page = await browser.newPage({ viewport: { width: 1280, height: 720 } });
await page.goto(`http://127.0.0.1:${server.address().port}/`);
await page.waitForFunction(() => window.__previewReady === true);
await page.waitForTimeout(200);
const data = await page.evaluate(() => {
  const out = [];
  for (const el of document.querySelectorAll('*')) {
    const r = el.getBoundingClientRect();
    const cs = getComputedStyle(el);
    if (r.width * r.height > 30000 && cs.backgroundColor !== 'rgba(0, 0, 0, 0)') {
      out.push({
        tag: el.tagName,
        cls: el.className,
        id: el.id,
        rect: [Math.round(r.x), Math.round(r.y), Math.round(r.width), Math.round(r.height)],
        bg: cs.backgroundColor,
        border: cs.borderTopColor,
        transform: cs.transform,
        position: cs.position,
        z: cs.zIndex,
        opacity: cs.opacity
      });
    }
  }
  const pick = (sel) => {
    const el = document.querySelector(sel);
    const r = el.getBoundingClientRect();
    const cs = getComputedStyle(el);
    return { sel, rect: [Math.round(r.x), Math.round(r.y), Math.round(r.width), Math.round(r.height)], bg: cs.backgroundColor, bgImage: cs.backgroundImage, border: cs.borderTopColor, transform: cs.transform, opacity: cs.opacity, position: cs.position, boxShadow: cs.boxShadow };
  };
  return {
    large: out,
    picks: [
      pick('.move-option.recommended'),
      pick('.move-grid'),
      pick('.command-box'),
      pick('.type-pill.ground'),
      pick('.arena .ground'),
      pick('.hint'),
      pick('.platform-player')
    ]
  };
});
console.log(JSON.stringify(data, null, 2));
await browser.close();
server.close();
