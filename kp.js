const { chromium } = require('playwright'); const fs = require('fs');
(async () => {
  const b = await chromium.launch({ args: ['--use-gl=swiftshader', '--enable-webgl', '--ignore-gpu-blocklist'] });
  const p = await b.newPage({ viewport: { width: 150, height: 175 }, deviceScaleFactor: 2.75 });
  p.on('console', (m) => console.log('cons', m.text()));
  const V = {
    T1: [130, 170, 'teskari=1&fw=1&r=172&s=1.05&x=0.45&y=0.30&ay=0.42'],
    T2: [130, 170, 'teskari=1&fw=-1&r=172&s=1.05&x=0.45&y=0.30&ay=0.42'],
    T3: [130, 170, 'teskari=1&r=172&s=1.05&x=0.45&y=0.30&ay=0.42'],
    Y: [150, 165, 'r=0&s=0.95&x=0.5&y=0.40&ay=0.42'],
    M: [100, 170, 'r=-8&s=1.25&x=0.85&y=0.42&ay=0.42'],
    R: [110, 110, 'r=-6&s=1.35&x=0.5&y=0.52&ay=0.42'],
  };
  for (const [k, [w, h, q]] of Object.entries(V)) {
    await p.setViewportSize({ width: w, height: h });
    await p.goto('http://127.0.0.1:8777/kei/kei.html?' + q);
    await p.waitForFunction(() => window.KEI_OK, null, { timeout: 30000 }).catch(() => {});
    await p.waitForTimeout(2500);
    await p.screenshot({ path: `natija/kei_${k}.png`, omitBackground: true });
  }
  await p.setViewportSize({ width: 150, height: 175 });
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
