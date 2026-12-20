const { chromium } = require('playwright'); const fs = require('fs');
const SKIP=(process.env.SKIP||"").split(","); const dirs = fs.readdirSync('web/models').filter((d)=>!SKIP.includes(d)).filter((d) => fs.existsSync(`web/models/${d}/${d}.model3.json`));
fs.mkdirSync('natija', { recursive: true });
const info = {};
(async () => {
  const b = await chromium.launch(); const p = await b.newPage({ viewport: { width: 600, height: 800 } });
  p.on('console', (m) => console.log('cons', m.text()));
  for (const d of dirs) {
    const j = JSON.parse(fs.readFileSync(`web/models/${d}/${d}.model3.json`, 'utf8'));
    const fr = j.FileReferences || {};
    info[d] = { motions: Object.fromEntries(Object.entries(fr.Motions || {}).map(([k, v]) => [k, v.length])), expr: (fr.Expressions || []).map((e) => e.Name), groups: (j.Groups || []).map((g) => g.Name + ':' + (g.Ids || []).join('|')) };
    const html = `<html><body style="margin:0;background:transparent"><canvas id=c></canvas>
<script src="/lib/core.js"></script><script src="/lib/pixi.min.js"></script><script src="/lib/cubism4.min.js"></script>
<script>
(async()=>{try{
const app=new PIXI.Application({view:document.getElementById('c'),width:600,height:800,backgroundAlpha:0,autoStart:true});
const m=await PIXI.live2d.Live2DModel.from('/models/${d}/${d}.model3.json',{autoInteract:false});
const s=Math.min(560/m.width,780/m.height); m.scale.set(s); m.x=(600-m.width)/2; m.y=10; app.stage.addChild(m);
window.M=m; window.OK=1;
}catch(e){console.log('ERR '+e.message);window.OK=-1}})();
</script></body></html>`;
    fs.writeFileSync(`web/v_${d}.html`, html);
    await p.goto(`http://127.0.0.1:8777/v_${d}.html`);
    await p.waitForFunction(() => window.OK, null, { timeout: 30000 }).catch(() => {});
    await p.waitForTimeout(2500);
    await p.screenshot({ path: `natija/${d}.png`, omitBackground: true });
    await p.evaluate(() => { const m = window.M; if (!m) return; m.internalModel.on('beforeModelUpdate', () => { try { m.internalModel.coreModel.setParameterValueById('ParamMouthOpenY', 1); } catch (e) {} }); });
    await p.waitForTimeout(600);
    await p.screenshot({ path: `natija/${d}_gapir.png`, omitBackground: true });
  }
  fs.writeFileSync('natija/info.json', JSON.stringify(info, null, 1));
  await b.close();
})();
