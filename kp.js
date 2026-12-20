const { chromium } = require('playwright'); const fs = require('fs');
(async () => {
  const b = await chromium.launch({ args: ['--use-gl=swiftshader', '--enable-webgl', '--ignore-gpu-blocklist'] });
  const p = await b.newPage({ viewport: { width: 150, height: 175 }, deviceScaleFactor: 2.75 });
  p.on('console', (m) => console.log('cons', m.text()));
  const V = { A: 's=1.0&r=-18&x=0.58&y=0.44&ay=0.42', B: 's=1.15&r=-25&x=0.62&y=0.40&ay=0.42', C: 's=0.9&r=-12&x=0.55&y=0.46&ay=0.42', D: 's=1.15&r=-30&x=0.72&y=0.38&ay=0.42', E: 's=1.3&r=-20&x=0.6&y=0.40&ay=0.42', F: 's=0.8&r=-20&x=0.6&y=0.5&ay=0.42' };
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
