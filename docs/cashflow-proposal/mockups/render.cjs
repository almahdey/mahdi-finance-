(async () => {
// Renders mockups/src/*.html to mockups/png/*.png with Chromium (Playwright). Design proposal tooling only.
const { chromium } = require('playwright');
const { readdirSync } = require('fs');
const { resolve, basename } = require('path');
const only = process.argv.slice(2);
const dir = resolve('src');
const files = readdirSync(dir).filter(f => f.endsWith('.html') && (only.length === 0 || only.some(o => f.startsWith(o))));
const browser = await chromium.launch();
const page = await browser.newPage({ viewport: { width: 1400, height: 1000 }, deviceScaleFactor: 2 });
for (const f of files) {
  await page.goto('file://' + resolve(dir, f));
  await page.evaluate(() => document.fonts.ready);
  await page.waitForTimeout(150);
  const box = await page.evaluate(() => { const b = document.body.getBoundingClientRect(); const p = document.querySelector('.page') || document.body.firstElementChild; const r = p.getBoundingClientRect(); return { w: Math.ceil(Math.max(r.width, p.scrollWidth)), h: Math.ceil(document.body.scrollHeight) }; });
  await page.setViewportSize({ width: Math.max(box.w, 300), height: box.h });
  await page.screenshot({ path: resolve('png', basename(f, '.html') + '.png'), fullPage: true });
  console.log('rendered', f, box.w + 'x' + box.h);
}
await browser.close();
})();
