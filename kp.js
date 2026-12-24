const { chromium } = require('playwright');
(async () => {
  const b = await chromium.launch({ args: ['--use-gl=swiftshader', '--enable-webgl', '--ignore-gpu-blocklist'] });
  const p = await b.newPage({ viewport: { width: 130, height: 150 }, deviceScaleFactor: 3 });
  p.on('console', (m) => console.log('cons', m.text())); p.on('pageerror', (e) => console.log('ERR', e.message));
  for (const f of ['kei_eski', 'kei']) {
    await p.goto(`http://127.0.0.1:8777/kei/${f}.html`);
    await p.waitForFunction(() => window.KEI_OK, null, { timeout: 30000 }).catch(() => {});
    await p.waitForTimeout(2500);
    console.log(f, await p.evaluate(() => window.KEI_OK));
    await p.screenshot({ path: `natija/sifat_${f}.png`, omitBackground: true });
  }
  await b.close();
})();
