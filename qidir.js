const { chromium } = require('playwright'); const fs = require('fs');
(async () => {
  const b = await chromium.launch(); const p = await b.newPage();
  const out = [];
  for (const id of [674, 13285, 13527, 13384, 13340, 13329]) {
    try {
      await p.goto(`https://www.live2d.com/en/?p=${id}`, { waitUntil: 'networkidle', timeout: 45000 });
      const links = await p.evaluate(() => [...document.querySelectorAll('a,button,form,input')].map((a) => (a.tagName + ' ' + (a.href || a.action || a.getAttribute('onclick') || a.value || '') + ' | ' + (a.textContent || '').trim().slice(0, 40))).filter((t) => /download|zip|sample-data|bin\//i.test(t)));
      out.push(`## ${id} ${p.url()}`, ...links);
    } catch (e) { out.push(`## ${id} ERR ${e.message}`); }
  }
  fs.writeFileSync('natija/sahifa_havolalar.txt', out.join('\n'));
  await b.close();
})();
