// "Zulmat" rejimi: Kei o'rnida qorong'ida bitta chiziq. Tashqaridan kei.js bilan bir xil buyruqlarni tushunadi.
(function () {
  const Q = new URLSearchParams(location.search), KICHIK = Q.get('kichik') === '1';
  const c = document.getElementById('c'), g = c.getContext('2d');
  let W = 0, H = 0, holat = 'tinch', og = 0, ogT = -9, mik = 0, toxta = false, oldT = 0, oxir = 0, tegT = -9;
  // en: chiziq uzunligi, kuch: to'lqin balandligi, nur: yorqinligi, sir: o'ylaganda yuguradigan nur
  const S = { en: 0, kuch: 0, nur: 0, sir: 0, faza: 0, y: 0 };
  const olcha = () => {
    const d = Math.min(devicePixelRatio || 1, 3); W = innerWidth; H = innerHeight;
    if (!W || !H) return;
    c.width = Math.round(W * d); c.height = Math.round(H * d); g.setTransform(d, 0, 0, d, 0, 0);
    if (!S.y) S.y = H / 2;
  };
  const sek = () => performance.now() / 1000;

  function chiz() {
    requestAnimationFrame(chiz);
    const t = sek();
    if (toxta || !W || t - oxir < (holat === 'tinch' && S.kuch < 0.02 ? 0.045 : 0.012)) return;     // jim turganda batareya tejaladi
    oxir = t;
    const dt = Math.min(0.1, t - oldT); oldT = t;
    const yaq = (a, b, k) => a + (b - a) * (1 - Math.pow(1 - k, dt * 60));
    const gapir = holat === 'gapir', tingla = holat === 'tingla', oyla = holat === 'oyla';
    // ovoz darajasi: haqiqiysi kelmasa (ba'zi zaxira ovozlarda) o'zi mayin qimirlaydi
    let kuch = 0;
    if (gapir) kuch = t - ogT < 0.5 ? Math.pow(og, 0.75) : 0.16 + 0.3 * Math.abs(Math.sin(t * 5.1) * Math.sin(t * 2.3));
    else if (tingla) kuch = 0.035 + 0.5 * mik;
    mik *= Math.pow(0.02, dt);
    S.kuch = yaq(S.kuch, kuch, kuch > S.kuch ? 0.34 : 0.1);
    S.en = yaq(S.en, KICHIK ? (gapir ? 0.68 : tingla ? 0.56 : 0.4) : gapir ? 0.74 : tingla ? 0.44 : oyla ? 0.3 : 0.15, 0.06);
    S.nur = yaq(S.nur, gapir ? 1 : tingla ? 0.9 : oyla ? 0.45 : 0.42 + 0.16 * Math.sin(t * 1.1), 0.07);
    S.sir = yaq(S.sir, oyla ? 1 : 0, 0.08);
    S.faza += dt * (2.2 + 5 * S.kuch);
    const teg = Math.max(0, 1 - (t - tegT) / 0.5);
    S.y = yaq(S.y, H / 2, 0.08);

    g.clearRect(0, 0, W, H);
    if (KICHIK) {
      const r = Math.min(W, H) / 2 - 2;
      g.beginPath(); g.arc(W / 2, H / 2, r, 0, 7); g.fillStyle = 'rgba(0,0,0,.9)'; g.fill();
      g.lineWidth = 1; g.strokeStyle = 'rgba(255,255,255,.16)'; g.stroke();
    }
    // ekranda bir joy kuyib qolmasligi uchun chiziq juda sekin suzadi
    const mx = W / 2, my = S.y + (KICHIK ? 0 : 7 * Math.sin(t / 23)), L = Math.min(W, KICHIK ? W : 560) * S.en / 2;
    const A = (KICHIK ? H * 0.3 : Math.min(H * 0.13, 110)) * S.kuch;
    const yol = (k, f) => {
      g.beginPath();
      for (let x = -L; x <= L; x += KICHIK ? 1 : 2) {
        const u = x / L, z = Math.pow(1 - u * u, 2), p = x / (KICHIK ? 9 : 34);   // chetlari doim tinch
        const y = A * k * z * (0.6 * Math.sin(p * 1.25 + S.faza * 2.1 + f) + 0.3 * Math.sin(p * 2.3 - S.faza * 3.1 + f * 2) + 0.18 * Math.sin(p * 3.9 + S.faza * 4.7));
        x === -L ? g.moveTo(mx + x, my + y) : g.lineTo(mx + x, my + y);
      }
    };
    const rang = (a) => { const q = g.createLinearGradient(mx - L, 0, mx + L, 0); q.addColorStop(0, 'rgba(255,255,255,0)'); q.addColorStop(0.22, `rgba(255,255,255,${a})`); q.addColorStop(0.78, `rgba(255,255,255,${a})`); q.addColorStop(1, 'rgba(255,255,255,0)'); return q; };
    g.lineCap = g.lineJoin = 'round';
    const nur = Math.min(1, S.nur + teg * 0.5);
    if (S.kuch > 0.03) { g.lineWidth = 1; g.strokeStyle = rang(0.22 * nur); yol(0.62, 1.7); g.stroke(); g.strokeStyle = rang(0.12 * nur); yol(-0.8, 3.1); g.stroke(); }
    yol(1, 0);
    g.lineWidth = KICHIK ? 5 : 9; g.strokeStyle = rang(0.07 * nur + 0.06 * S.kuch); g.stroke();
    g.lineWidth = KICHIK ? 1.8 : 2.2; g.strokeStyle = rang(nur); g.stroke();
    if (S.sir > 0.03) {
      const x = mx + L * 0.8 * Math.sin(t * 2.6), R = KICHIK ? 9 : 34, q = g.createRadialGradient(x, my, 0, x, my, R);
      q.addColorStop(0, `rgba(255,255,255,${S.sir})`); q.addColorStop(1, 'rgba(255,255,255,0)');
      g.save(); g.beginPath(); g.rect(x - R, my - (KICHIK ? 1 : 1.3), R * 2, KICHIK ? 2 : 2.6); g.clip(); g.fillStyle = q; g.fillRect(x - R, my - R, R * 2, R * 2); g.restore();
    }
  }

  window.kei = {
    holat(s) { holat = s || 'tinch'; if (holat !== 'gapir') og = 0; },
    og(v) { og = Math.max(0, Math.min(1, Number(v) || 0)); if (og > 0) ogT = sek(); },
    mik(v) { mik = Math.max(mik, Math.max(0, Math.min(1, Number(v) || 0))); },
    tegdi() { tegT = sek(); }, pauza(p) { toxta = !!p; }, uygot() { toxta = false; olcha(); },
    matn() {}, qara() {}, poz() {}, params() { return []; },
  };
  olcha(); addEventListener('resize', olcha); chiz();
  window.KEI_OK = 1;
  try { window.KeiNative && KeiNative.tayyor(); } catch (e) {}
})();
