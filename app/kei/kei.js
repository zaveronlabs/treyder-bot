// Kei: o'ng yuqori burchakdan mo'ralab turadigan Live2D qizcha (Rex ko'rinishi)
(function () {
  const Q = new URLSearchParams(location.search);
  const num = (k, d) => (Q.has(k) ? Number(Q.get(k)) : d);
  const MODEL = Q.get('m') || 'model/Kei_basic.model3.json';
  const BOSHQA = Q.has('m');
  const POZ = { s: num('s', 1.15), r: num('r', -28), x: num('x', 0.68), y: num('y', 0.40), ax: num('ax', 0.5), ay: num('ay', 0.42), taraf: Q.get('taraf') || 'ong', fw: Q.has('fw') ? Number(Q.get('fw')) : null, teskari: Q.get('teskari') === '1' };
  if (BOSHQA) Object.assign(POZ, { s: num('s', 1.0), r: num('r', -12), x: num('x', 0.6), y: num('y', 0.45), ay: num('ay', 0.35) });
  try { if (Q.get('poz')) Object.assign(POZ, JSON.parse(Q.get('poz'))); } catch (e) {}
  let app, m, cm, holat = 'tinch', og = 0, ogT = -9, ogK = 0, tegT = -9, qaraX = -0.35, qaraY = -0.15, sakrash = 0;
  const t0 = performance.now();
  const yoq = (a, b, k) => a + (b - a) * k;
  const S = { ax: 0, ay: 0, az: 0, bx: 0, ex: 0, ey: 0, kul: 0.5 };

  function qoy(id, v) { try { cm.setParameterValueById(id, v); } catch (e) {} }

  function kadr() {
    const t = (performance.now() - t0) / 1000;
    let ax = -14 + 7 * Math.sin(t * 0.45) + 3 * Math.sin(t * 1.3);
    let ay = -10 + 5 * Math.sin(t * 0.33 + 1);
    let az = 10 + 7 * Math.sin(t * 0.27) + 2 * Math.sin(t * 0.9);
    let ex = qaraX + 0.12 * Math.sin(t * 0.7), ey = qaraY + 0.08 * Math.sin(t * 0.5);
    let kul = 0.55;
    if (holat === 'tingla') { az = 20 + 3 * Math.sin(t * 2); ax = -20; ay = -4; ex = -0.2; ey = -0.1; kul = 0.8; }
    else if (holat === 'oyla') { ax = 8 + 4 * Math.sin(t * 0.8); ay = 12; az = 4 + 5 * Math.sin(t * 0.6); ex = 0.7; ey = 0.75; kul = 0.2; }
    else if (holat === 'gapir') { ax = -12 + 6 * Math.sin(t * 1.7); ay = -6 + 6 * Math.abs(Math.sin(t * 3.1)) * og; az = 8 + 6 * Math.sin(t * 0.9); kul = 0.7; }
    const dt = t - tegT;
    if (dt < 1.2) { const k = Math.sin(dt * 14) * Math.max(0, 1 - dt / 1.2); ax += 18 * k; az -= 10 * k; kul = 1; }
    const yum = 0.12;
    S.ax = yoq(S.ax, ax, yum); S.ay = yoq(S.ay, ay, yum); S.az = yoq(S.az, az, yum);
    S.ex = yoq(S.ex, ex, 0.2); S.ey = yoq(S.ey, ey, 0.2); S.kul = yoq(S.kul, kul, 0.1);
    qoy('ParamAngleX', S.ax); qoy('ParamAngleY', S.ay); qoy('ParamAngleZ', S.az);
    qoy('ParamBodyAngleX', S.ax / 3); qoy('ParamBodyAngleZ', S.az / 3);
    qoy('ParamEyeBallX', S.ex); qoy('ParamEyeBallY', S.ey);
    qoy('ParamMouthForm', S.kul * 2 - 1);
    // og'iz: haqiqiy ovoz darajasi bo'lsa shu, bo'lmasa gapirganda o'zi qimirlaydi
    let o = 0;
    if (holat === 'gapir') o = t - ogT < 0.4 ? Math.min(1, og * 1.2) : 0.15 + 0.6 * Math.abs(Math.sin(t * 9.5) * Math.sin(t * 3.7));
    ogK = yoq(ogK, o, 0.45);
    qoy('ParamMouthOpenY', ogK);
    sakrash = yoq(sakrash, 0, 0.08);
    if (!BOSHQA) try { cm.setPartOpacityById('Part8', 0); } catch (e) {} // "Basic" yozuvi
    if (POZ.teskari) {
      // teskari osilganda sochlar "pastga" (boshdan uzoqqa) tushib, mayatnikdek chayqaladi
      const sw = Math.sin(t * 1.1), sw2 = Math.sin(t * 1.1 - 0.6);
      qoy('ParamHairFront', 0.5 * sw); qoy('ParamHairSide', 0.6 * sw2); qoy('ParamHairSide2', -0.6 * sw2); qoy('ParamHairBack', 0.5 * sw);
    }
    if (POZ.fw !== null) { qoy('ParamHairFrontFuwa', POZ.fw); qoy('ParamHairSideFuwa', POZ.fw); qoy('ParamHairBackFuwa', POZ.fw); }
  }

  function joyla() {
    if (!m) return;
    const W = innerWidth, H = innerHeight;
    m.anchor.set(POZ.ax, POZ.ay);
    const s = (W * POZ.s) / (m.width / Math.abs(m.scale.x));
    const chap = POZ.taraf === 'chap';
    m.scale.set(chap ? -s : s, s);
    m.rotation = ((chap ? -POZ.r : POZ.r) * Math.PI) / 180;
    m.x = W * (chap ? 1 - POZ.x : POZ.x); m.y = H * POZ.y;
  }

  function korinish() {
    const c = document.getElementById('c');
    if (Q.get('ramka') === '1') {
      document.body.style.cssText += ';border-radius:50%;overflow:hidden;background:radial-gradient(circle at 50% 35%,#5eead4,#0f766e);box-shadow:inset 0 0 0 3px rgba(255,255,255,.85)';
      c.style.webkitMaskImage = c.style.maskImage = 'none';
    } else if (POZ.teskari) {
      c.style.webkitMaskImage = c.style.maskImage = 'linear-gradient(to top,#000 72%,transparent 98%)';
    }
  }

  async function boshla() {
    korinish();
    app = new PIXI.Application({ view: document.getElementById('c'), resizeTo: window, backgroundAlpha: 0, antialias: true, resolution: Math.min(devicePixelRatio || 1, 3), autoDensity: true });
    app.ticker.maxFPS = num('fps', 30);
    m = await PIXI.live2d.Live2DModel.from(MODEL, { autoInteract: false });
    cm = m.internalModel.coreModel;
    // ko'z va soch chetlari tiniqroq chiqishi uchun niqob o'lchami (kutubxonada 256)
    try { if (cm.isUsingMasking()) m.internalModel.renderer.setClippingMaskBufferSize(1024); } catch (e) { console.log('KEI NIQOB ' + e.message); }
    // ko'z pirpiratish va nafas kutubxonada; boshni biz boshqaramiz
    m.internalModel.on('beforeModelUpdate', kadr);
    try { m.internalModel.motionManager.stopAllMotions(); m.internalModel.motionManager.state.shouldRequestIdleMotion = () => false; } catch (e) {}
    app.stage.addChild(m);
    joyla();
    addEventListener('resize', joyla);
    window.KEI_OK = 1;
    try { window.KeiNative && KeiNative.tayyor(); } catch (e) {}
  }

  window.kei = {
    holat(s) { holat = s || 'tinch'; if (holat !== 'gapir') og = 0; },
    og(v) { og = Math.max(0, Math.min(1, Number(v) || 0)); if (og > 0) ogT = (performance.now() - t0) / 1000; },
    qara(x, y) { qaraX = x; qaraY = y; },
    tegdi() { tegT = (performance.now() - t0) / 1000; },
    pauza(p) { if (!app) return; if (p) app.ticker.stop(); else app.ticker.start(); },
    poz(o) { Object.assign(POZ, o || {}); joyla(); },
    params() { const r = []; try { const pm = cm.getModel().parameters; for (let i = 0; i < pm.count; i++) r.push(pm.ids[i] + ':' + pm.minimumValues[i] + '..' + pm.maximumValues[i]); } catch (e) { r.push('ERR ' + e.message); } return r; },
  };
  boshla().catch((e) => { window.KEI_OK = -1; console.log('KEI ERR ' + e.message); });
})();
