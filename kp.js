const { chromium } = require('playwright'); const fs = require('fs');
(async () => {
  const b = await chromium.launch({ args: ['--use-gl=swiftshader', '--enable-webgl', '--ignore-gpu-blocklist'] });
  const p = await b.newPage({ viewport: { width: 150, height: 175 }, deviceScaleFactor: 2.75 });
  p.on('console', (m) => console.log('cons', m.text()));
  const V = { A: '', B: 'r=-38', C: 'r=-12&s=1.6&y=0.34', D: 'r=0&s=1.5&x=0.5&y=0.32', E: 'r=-24&s=2.3&y=0.38' };
  for (const [k, q] of Object.entries(V)) {
    await p.goto('http://127.0.0.1:8777/kei/kei.html?' + q);
    await p.waitForFunction(() => window.KEI_OK, null, { timeout: 30000 }).catch(() => {});
    if (k === 'A') fs.writeFileSync('natija/kei_params.txt', (await p.evaluate(() => window.kei.params())).join('\n'));
    await p.waitForTimeout(2500);
    await p.screenshot({ path: `natija/kei_${k}.png`, omitBackground: true });
  }
  await p.goto('http://127.0.0.1:8777/kei/kei.html');
  await p.waitForFunction(() => window.KEI_OK, null, { timeout: 30000 }).catch(() => {});
  for (const s of ['tingla', 'oyla', 'gapir']) {
    await p.evaluate((s) => window.kei.holat(s), s); await p.waitForTimeout(1500);
    await p.screenshot({ path: `natija/kei_h_${s}.png`, omitBackground: true });
  }
  await p.evaluate(() => window.kei.holat('tinch'));
  for (let i = 0; i < 12; i++) { await p.waitForTimeout(400); await p.screenshot({ path: `natija/kei_f${String(i).padStart(2, '0')}.png`, omitBackground: true }); }
  await b.close();
})();
