// Kei: o'ng yuqori burchakdan mo'ralab turadigan Live2D qizcha (Rex ko'rinishi)
(function () {
  const Q = new URLSearchParams(location.search);
  const num = (k, d) => (Q.has(k) ? Number(Q.get(k)) : d);
  const MODEL = Q.get('m') || 'model/Kei_basic.model3.json';
  const BOSHQA = Q.has('m');
  const UY = Q.get('uy') === '1'; // o'z ilovasida: butun ekranda, to'g'ri qarab turadi
  const POZ = { s: num('s', 1.15), r: num('r', -28), x: num('x', 0.68), y: num('y', 0.40), ax: num('ax', 0.5), ay: num('ay', 0.42), taraf: Q.get('taraf') || 'ong', fw: Q.has('fw') ? Number(Q.get('fw')) : null, teskari: Q.get('teskari') === '1' };
  if (BOSHQA) Object.assign(POZ, { s: num('s', 1.0), r: num('r', -12), x: num('x', 0.6), y: num('y', 0.45), ay: num('ay', 0.35) });
  if (UY) Object.assign(POZ, { s: BOSHQA ? 1.0 : 1.35, r: 0, x: 0.5, y: BOSHQA ? 0.5 : null, ax: 0.5, ay: BOSHQA ? 0.35 : 0.42 });
  try { if (Q.get('poz')) Object.assign(POZ, JSON.parse(Q.get('poz'))); } catch (e) {}
  let app, m, cm, holat = 'tinch', og = 0, ogT = -9, ogK = 0, tegT = -9, qaraX = UY ? 0 : -0.35, qaraY = UY ? 0 : -0.15;
  const B = UY ? { ax: 0, ay: 0, az: 0 } : { ax: -14, ay: -10, az: 10 };
  const t0 = performance.now();
  const yoq = (a, b, k) => a + (b - a) * k;
  const S = { ax: 0, ay: 0, az: 0, bx: 0, ex: 0, ey: 0, kul: 0.5 };

  function qoy(id, v) { try { cm.setParameterValueById(id, v); } catch (e) {} }

  // --- kayfiyat: aytilayotgan gapga qarab yuz ifodasi ---
  const KAYF = {
    kulgi: { kul: 1, kz: 0.85, qosh: 0.5, yuz: 0.7, az: 6, ay: 6 },
    hayrat: { kul: 0.6, kz: 0, qosh: 1, yuz: 0.3, az: -4, ay: 8, katta: 1 },
    xafa: { kul: 0.15, kz: 0, qosh: -0.7, yuz: 0, az: 9, ay: -9 },
    mehr: { kul: 0.95, kz: 0.45, qosh: 0.3, yuz: 1, az: 10, ay: 0 },
    qiziq: { kul: 0.6, kz: 0, qosh: 0.55, yuz: 0.15, az: 12, ay: 3 },
  };
  let kayf = null, kayfT = -99, kayfDav = 0;
  function kayfiyat(t) {
    const m = ' ' + String(t || '').toLowerCase().replace(/[‘’ʻʼ`]/g, "'").slice(-90);
    if (/(ha-?ha|hi-?hi|he-?he|xa-?xa|kulgi|kulib|qiziq ekan|hazil)/.test(m)) return 'kulgi';
    if (/(afsus|attang|essiz|xafa|charcha|og'ri|yig'la|achin|kechir)/.test(m)) return 'xafa';
    if (/(voy|rostdan|nahot|yo'g'e|qoyil|o'ho|wow|really)/.test(m)) return 'hayrat';
    if (/(zo'r|barakalla|malades|ajoyib|yaxshi ko'r|sog'in|azizim|jonim|rahmat|omad)/.test(m)) return 'mehr';
    if (/\?\s*$/.test(m)) return 'qiziq';
    return null;
  }

  // --- o'zicha mayda harakatlar: vaqti-vaqti bilan alanglash, boshni qiyshaytirish, bosh irg'ash ---
  const T = (a, b) => a + Math.random() * (b - a);
  const D = { ax: 0, ay: 0, az: 0, ex: 0, ey: 0, keyin: 2, irg: -9, irgKeyin: 3 };
  const pirp = { bosh: 1.5, ikki: false }; // ko'z pirpiratish
  function pirpirat(t) {
    const d = t - pirp.bosh;
    if (d < 0) return 1;
    if (d < 0.07) return 1 - d / 0.07;
    if (d < 0.11) return 0;
    if (d < 0.24) return (d - 0.11) / 0.13;
    pirp.ikki = !pirp.ikki && Math.random() < 0.2;
    pirp.bosh = t + (pirp.ikki ? 0.08 : T(1.8, 5.5));
    return 1;
  }
  const X = { kz: 0, qosh: 0, yuz: 0, katta: 0, nafas: 0 };
  let oldT = 0, korish = {}; // korish: modelning o'z boshlang'ich qiymatlari

  // fizikadan OLDIN: bosh va tana burilishi, shunda sochlar harakatga ergashadi
  function kadr() {
    const t = (performance.now() - t0) / 1000, dt = Math.min(0.1, Math.max(0.001, t - oldT)); oldT = t;
    const K = (k) => 1 - Math.pow(1 - k, dt * 30); // FPS o'zgarsa ham tezlik bir xil
    if (t > D.keyin) {
      const uzoq = Math.random() < 0.3;
      Object.assign(D, { ax: T(-9, 9), ay: T(-6, 6), az: T(-7, 7), ex: uzoq ? T(-0.6, 0.6) : T(-0.12, 0.12), ey: uzoq ? T(-0.35, 0.4) : T(-0.08, 0.08), keyin: t + (uzoq ? T(0.8, 1.6) : T(1.8, 4.5)) });
    }
    let ax = B.ax + D.ax + 2 * Math.sin(t * 1.3), ay = B.ay + D.ay, az = B.az + D.az + 2 * Math.sin(t * 0.9);
    let ex = qaraX + D.ex, ey = qaraY + D.ey, kul = 0.55, yum = 0.1;
    if (holat === 'tingla') {
      // quloq solib turadi, orada "ha-ha" deb bosh irg'aydi
      if (t > D.irgKeyin) { D.irg = t; D.irgKeyin = t + T(2.5, 6); }
      const n = t - D.irg, irg = n < 0.9 ? Math.sin(n / 0.9 * Math.PI * 2) * (1 - n / 0.9) : 0;
      az = B.az + 8 + D.az * 0.4; ax = B.ax - 4 + D.ax * 0.3; ay = -4 - 13 * Math.max(0, irg); ex = (UY ? 0 : -0.2) + D.ex * 0.2; ey = UY ? 0 : -0.1; kul = 0.75; yum = 0.2;
    } else if (holat === 'oyla') { ax = 8 + 4 * Math.sin(t * 0.8); ay = 12; az = 4 + 5 * Math.sin(t * 0.6); ex = 0.7; ey = 0.75; kul = 0.2; }
    else if (holat === 'gapir') {
      ax = B.ax + (UY ? 0 : 2) + D.ax * 0.8 + 4 * Math.sin(t * 1.7); ay = (UY ? 0 : -5) + D.ay * 0.5 - 9 * ogK; az = (UY ? 0 : 8) + D.az * 0.8 + 3 * Math.sin(t * 2.3); ex = qaraX + D.ex * 0.4; ey = qaraY; kul = 0.65; yum = 0.2;
    }
    const kf = kayf && t - kayfT < kayfDav ? KAYF[kayf] : null;
    if (kf) { kul = kf.kul; az += kf.az; ay += kf.ay; }
    if (kf && kayf === 'kulgi') ay += 6 * Math.sin(t * 17) * Math.max(0, 1 - (t - kayfT) / 1.6); // kulganda yelkasi silkinadi
    const td = t - tegT;
    if (td < 1.2) { const k = Math.sin(td * 14) * Math.max(0, 1 - td / 1.2); ax += 18 * k; az -= 10 * k; kul = 1; yum = 0.3; }
    S.ax = yoq(S.ax, ax, K(yum)); S.ay = yoq(S.ay, ay, K(yum * 1.4)); S.az = yoq(S.az, az, K(yum));
    S.bx = yoq(S.bx, S.ax / 3, K(0.08)); // tana boshdan biroz kechroq buriladi
    S.ex = yoq(S.ex, ex, K(0.35)); S.ey = yoq(S.ey, ey, K(0.35)); S.kul = yoq(S.kul, kul, K(0.12));
    qoy('ParamAngleX', S.ax); qoy('ParamAngleY', S.ay); qoy('ParamAngleZ', S.az);
    qoy('ParamBodyAngleX', S.bx); qoy('ParamBodyAngleY', S.ay / 4); qoy('ParamBodyAngleZ', S.az / 3);
    qoy('ParamBreath', 0.5 + 0.5 * Math.sin(t * (holat === 'gapir' ? 2.6 : 1.7)));
    for (const [k, v] of [['kz', kf ? kf.kz : 0], ['qosh', kf ? kf.qosh : holat === 'oyla' ? 0.4 : 0], ['yuz', kf ? kf.yuz : td < 3 ? 1 : 0], ['katta', kf && kf.katta ? 1 : 0]]) X[k] = yoq(X[k], v, K(0.15));
    X.t = t; X.dt = dt;
  }

  // fizikadan KEYIN: ko'z, og'iz, qosh
  function yuz() {
    const t = X.t || 0, K = (k) => 1 - Math.pow(1 - k, (X.dt || 0.033) * 30);
    qoy('ParamEyeBallX', S.ex); qoy('ParamEyeBallY', S.ey);
    const p = pirpirat(t);
    for (const id of ['ParamEyeLOpen', 'ParamEyeROpen']) if (id in korish) {
      const smile = id.replace('Open', 'Smile'), bor = smile in korish;
      const och = korish[id] * (1 - (bor ? 0.5 : 0.45) * X.kz) + 0.15 * X.katta;
      qoy(id, och * p);
      if (bor) qoy(smile, X.kz);
    }
    for (const id of ['ParamBrowLY', 'ParamBrowRY']) if (id in korish) qoy(id, korish[id] + 0.7 * X.qosh);
    for (const id of ['ParamBrowLForm', 'ParamBrowRForm', 'ParamBrowLAngle', 'ParamBrowRAngle']) if (id in korish) qoy(id, korish[id] + (X.qosh < 0 ? X.qosh : 0));
    if ('ParamCheek' in korish) qoy('ParamCheek', korish.ParamCheek + X.yuz * 0.8);
    qoy('ParamMouthForm', S.kul * 2 - 1);
    // og'iz: haqiqiy ovoz darajasi bo'lsa shu, bo'lmasa gapirganda o'zi qimirlaydi
    let o = 0;
    if (holat === 'gapir') o = t - ogT < 0.4 ? Math.min(1, og * 1.2) : 0.15 + 0.6 * Math.abs(Math.sin(t * 9.5) * Math.sin(t * 3.7));
    ogK = yoq(ogK, o, K(o > ogK ? 0.6 : 0.4));
    qoy('ParamMouthOpenY', ogK);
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
    if (!W || !H) return;
    m.anchor.set(POZ.ax, POZ.ay);
    const s = (W * POZ.s) / (m.width / Math.abs(m.scale.x));
    const chap = POZ.taraf === 'chap';
    m.scale.set(chap ? -s : s, s);
    m.rotation = ((chap ? -POZ.r : POZ.r) * Math.PI) / 180;
    m.x = W * (chap ? 1 - POZ.x : POZ.x); m.y = POZ.y === null ? H * 0.8 - (1 - POZ.ay) * W * POZ.s : H * POZ.y; // null: beli ekranning beshdan to'rt qismida tugaydi
  }

  function korinish() {
    const c = document.getElementById('c');
    if (Q.get('ramka') === '1') {
      document.body.style.cssText += ';border-radius:50%;overflow:hidden;background:radial-gradient(circle at 50% 35%,#5eead4,#0f766e);box-shadow:inset 0 0 0 3px rgba(255,255,255,.85)';
      c.style.webkitMaskImage = c.style.maskImage = 'none';
    } else if (UY && !BOSHQA) {
      c.style.webkitMaskImage = c.style.maskImage = 'linear-gradient(to bottom,#000 58%,transparent 79%)';
    } else if (POZ.teskari) {
      c.style.webkitMaskImage = c.style.maskImage = 'linear-gradient(to top,#000 72%,transparent 98%)';
    }
  }

  async function boshla() {
    korinish();
    app = new PIXI.Application({ view: document.getElementById('c'), resizeTo: window, backgroundAlpha: 0, antialias: true, resolution: Math.min(devicePixelRatio || 1, UY ? 2 : 3), autoDensity: true });
    app.ticker.maxFPS = num('fps', UY ? 30 : 20);
    m = await PIXI.live2d.Live2DModel.from(MODEL, { autoInteract: false });
    cm = m.internalModel.coreModel;
    // ko'z va soch chetlari tiniqroq chiqishi uchun niqob o'lchami (kutubxonada 256)
    try { if (cm.isUsingMasking()) m.internalModel.renderer.setClippingMaskBufferSize(1024); } catch (e) { console.log('KEI NIQOB ' + e.message); }
    // bosh, nafas va ko'z pirpiratishni o'zimiz boshqaramiz (kutubxonanikilar ustma-ust tushmasin)
    try { const pm = cm.getModel().parameters; for (let i = 0; i < pm.count; i++) korish[pm.ids[i]] = pm.defaultValues[i]; } catch (e) {}
    const im = m.internalModel;
    im.eyeBlink = undefined; im.updateNaturalMovements = () => {};
    im.on('afterMotionUpdate', kadr);
    im.on('beforeModelUpdate', yuz);
    try { m.internalModel.motionManager.stopAllMotions(); m.internalModel.motionManager.state.shouldRequestIdleMotion = () => false; } catch (e) {}
    app.stage.addChild(m);
    joyla();
    addEventListener('resize', joyla);
    // rasm xotirasi yo'qolsa (telefon boshqa ilovaga berib yuborsa) Kei qaytadan chiziladi
    document.getElementById('c').addEventListener('webglcontextlost', () => { console.log('KEI GL yoqoldi'); setTimeout(() => location.reload(), 400); });
    window.KEI_OK = 1;
    try { window.KeiNative && KeiNative.tayyor(); } catch (e) {}
  }

  window.kei = {
    holat(s) {
      holat = s || 'tinch'; if (holat !== 'gapir') og = 0;
      if (app && !Q.has('fps')) app.ticker.maxFPS = holat === 'tinch' ? (UY ? 30 : 20) : (UY ? 60 : 45); // jim turganda batareya tejaladi
    },
    matn(s) {
      const k = kayfiyat(s), t = (performance.now() - t0) / 1000;
      if (!k || (k === kayf && t - kayfT < kayfDav - 1)) return;
      kayf = k; kayfT = t; kayfDav = 4.5;
    },
    og(v) { og = Math.max(0, Math.min(1, Number(v) || 0)); if (og > 0) ogT = (performance.now() - t0) / 1000; },
    qara(x, y) { qaraX = x; qaraY = y; },
    tegdi() { tegT = (performance.now() - t0) / 1000; },
    pauza(p) { if (!app) return; if (p) app.ticker.stop(); else app.ticker.start(); },
    // ilovaga qaytilganda bo'sh qolgan sahnani qayta ochadi
    uygot() { if (!app || !m) return; const W = innerWidth, H = innerHeight; if (!W || !H) return; app.renderer.resize(W, H - 1); app.renderer.resize(W, H); joyla(); app.ticker.start(); app.render(); },
    poz(o) { Object.assign(POZ, o || {}); joyla(); },
    params() { const r = []; try { const pm = cm.getModel().parameters; for (let i = 0; i < pm.count; i++) r.push(pm.ids[i] + ':' + pm.minimumValues[i] + '..' + pm.maximumValues[i]); } catch (e) { r.push('ERR ' + e.message); } return r; },
  };
  boshla().catch((e) => { window.KEI_OK = -1; console.log('KEI ERR ' + e.message); });
})();
