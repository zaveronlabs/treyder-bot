const { chromium } = require('playwright');
(async () => {
  const b = await chromium.launch({ args: ['--use-gl=swiftshader', '--enable-webgl', '--ignore-gpu-blocklist'] });
  for (const f of ['kei_eski', 'kei']) {
    const p = await b.newPage({ viewport: { width: 130, height: 150 }, deviceScaleFactor: 3 });
    p.on('console', (m) => console.log('cons', m.text())); p.on('pageerror', (e) => console.log('ERR', e.message));
    await p.goto(`http://127.0.0.1:8777/kei/${f}.html`);
    await p.waitForFunction(() => window.KEI_OK, null, { timeout: 30000 }).catch(() => {});
    console.log(f, await p.evaluate(() => window.KEI_OK));
    if (f === 'kei') console.log((await p.evaluate(() => kei.params())).join(' '));
    const kadrlar = [['tinch', null], ['tingla', null], ['oyla', null], ['gapir', 'Hihi, qiziq ekan!'], ['gapir', 'Voy, rostdanmi?!'], ['gapir', 'Afsus, charchabsan-da'], ['gapir', "Zo'r, barakalla senga"]];
    let i = 0;
    for (const [h, t] of kadrlar) {
      await p.evaluate(([h, t]) => { kei.holat(h); if (t && kei.matn) kei.matn(t); if (h === 'gapir') kei.og(0.4); }, [h, t]);
      await p.waitForTimeout(2200);
      await p.screenshot({ path: `natija/jon_${f}_${i++}.png`, omitBackground: true });
    }
    await p.close();
  }
  await b.close();
})();
