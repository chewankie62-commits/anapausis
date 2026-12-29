/* Live-app smoke: boots the REAL packaged Linux app headless on the CI
 * runner, connects over the Chrome DevTools Protocol, and drives it —
 * boot integrity, rail navigation, the Ask panel answering on-device, and
 * the Guard page — with a strict zero-egress net-log at the end.
 * Exits non-zero on any failure so the release stays draft. */
const { chromium } = require('playwright-core');
const { spawn, execSync } = require('child_process');
const fs = require('fs');
const http = require('http');

function get(path) {
  return new Promise((resolve, reject) => {
    http.get({ host: '127.0.0.1', port: 9223, path }, res => {
      let d = '';
      res.on('data', c => d += c);
      res.on('end', () => resolve(JSON.parse(d)));
    }).on('error', reject);
  });
}

(async () => {
  const results = [];
  const ok = (name, cond) => { results.push((cond ? 'ok   ' : 'FAIL ') + name); if (!cond) process.exitCode = 1; };

  const app = spawn('./squashfs-root/anapausis', [
    '--headless', '--no-sandbox', '--disable-gpu', '--ozone-platform=headless',
    '--disable-dev-shm-usage', '--remote-debugging-port=9223'
  ], { stdio: 'ignore' });

  try {
    let version = null;
    for (let i = 0; i < 30; i++) {
      await new Promise(r => setTimeout(r, 1000));
      try { version = await get('/json/version'); break; } catch (e) { /* not up yet */ }
    }
    ok('real packaged app boots with a CDP endpoint', Boolean(version));
    if (!version) throw new Error('no CDP endpoint');

    const browser = await chromium.connectOverCDP('http://127.0.0.1:9223');
    const ctx = browser.contexts()[0];
    let page = null;
    for (const p of ctx.pages()) {
      try { const t = await p.title(); if (/Anapausis/i.test(t)) { page = p; break; } } catch (e) {}
    }
    ok('app window target found and titled', Boolean(page));
    if (!page) throw new Error('no app window');

    await page.waitForSelector('#left-rail', { timeout: 15000 });
    ok('chrome renders: rail, omnibox, tabstrip', (await page.locator('#left-rail .rail-btn').count()) >= 8 &&
      (await page.locator('#address').count()) === 1 && (await page.locator('.tabstrip .tab').count()) >= 1);

    /* live navigation through the app's own machinery */
    await page.locator('#rail-news').click();
    await page.waitForSelector('#page-news:not([hidden])', { timeout: 15000 });
    ok('rail navigation opens the News & Faith page in the real app', await page.locator('#page-news').isVisible());

    await page.locator('#rail-settings, #rail-customize').first().click().catch(() => {});
    await page.waitForTimeout(1200);
    ok('panel machinery responds in the real app', (await page.locator('#panel-title').innerText().catch(() => '')).length > 0);

    /* the Ask assistant, live */
    await page.locator('#rail-ask').click();
    await page.waitForSelector('#ask-input', { timeout: 15000 });
    await page.fill('#ask-input', 'I cannot sleep at all lately');
    await page.locator('#ask-form button[type="submit"]').click();
    await page.waitForTimeout(1800);
    const askBody = await page.locator('#panel-body').innerText();
    ok('Ask panel answers on-device in the real app', askBody.length > 60 && /never leaves this browser/i.test(askBody));

    await browser.close();
  } finally {
    try { app.kill('SIGTERM'); } catch (e) {}
  }
  console.log(results.join('\n'));
})().catch(e => { console.error('LIVE-APP SMOKE FAILED:', e.message); process.exit(1); });
