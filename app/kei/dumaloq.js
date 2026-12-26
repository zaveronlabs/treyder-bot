// "Zulmat" rejimi: Kei o'rnida qorong'ida minglab nuqtadan yig'ilgan dumaloq. Gapirganda kattarib, chetlari ovozga qarab to'lqinlanadi.
// Tashqaridan kei.js bilan bir xil buyruqlarni tushunadi.
(function () {
  const Q = new URLSearchParams(location.search), KICHIK = Q.get('kichik') === '1';
  const c = document.getElementById('c'), RANG = [1, 0.93, 0];
  let W = 0, H = 0, D = 1, holat = 'tinch', og = 0, ogT = -9, mik = 0, toxta = false, oldT = 0, oxir = 0, tegT = -9;
  // r: kattaligi, toq: to'lqin balandligi, nur: yorqinligi, oqim: to'lqinlar qancha siljigani, bur: aylanishi
  const S = { r: KICHIK ? 0.8 : 0.5, toq: 0.1, nur: 0, oqim: 0, bur: 0, kuch: 0 };
  const sek = () => performance.now() / 1000;
  const QATOR = KICHIK ? 56 : 104, USTUN = KICHIK ? 96 : 190;

  // ---------- chizuvchi ----------
  const VS = `attribute vec2 a; uniform vec4 u; uniform vec4 m; uniform vec4 s; varying float k;
    vec3 h(vec3 p){ p=vec3(dot(p,vec3(127.1,311.7,74.7)),dot(p,vec3(269.5,183.3,246.1)),dot(p,vec3(113.5,271.9,124.6))); return fract(sin(p)*43758.5453)*2.-1.; }
    float n(vec3 p){ vec3 i=floor(p),f=p-i,w=f*f*f*(f*(f*6.-15.)+10.);
      return mix(mix(mix(dot(h(i),f),dot(h(i+vec3(1,0,0)),f-vec3(1,0,0)),w.x),mix(dot(h(i+vec3(0,1,0)),f-vec3(0,1,0)),dot(h(i+vec3(1,1,0)),f-vec3(1,1,0)),w.x),w.y),
                 mix(mix(dot(h(i+vec3(0,0,1)),f-vec3(0,0,1)),dot(h(i+vec3(1,0,1)),f-vec3(1,0,1)),w.x),mix(dot(h(i+vec3(0,1,1)),f-vec3(0,1,1)),dot(h(i+vec3(1)),f-vec3(1)),w.x),w.y),w.z); }
    void main(){
      vec3 p=vec3(sin(a.x)*cos(a.y),cos(a.x),sin(a.x)*sin(a.y));
      float C=cos(m.x),B=sin(m.x); p=vec3(p.x*C+p.z*B,p.y,p.z*C-p.x*B); C=cos(m.y);B=sin(m.y); p=vec3(p.x*C-p.y*B,p.x*B+p.y*C,p.z);
      float d=n(p*1.45+vec3(0.,m.z*.35,m.z*.6))*1.6+n(p*2.7+vec3(m.z*.5,0.,-m.z*.8))*.42;
      float r=length(p.xy)*(1.10+m.w*.34+d*m.w*1.25), q=.82; r=max(r,0.);
      if(r>q) r=q+(1.-q)*(1.-exp(-(r-q)/(1.-q)*1.25));               // chetidan chiqqan nuqtalar halqaga yig'iladi
      r=min(r,.97); vec2 v=normalize(p.xy+1e-5)*r; k=smoothstep(.55,.95,r);
      gl_Position=vec4(v*u.xy*s.x+vec2(0.,s.w),0.,1.); gl_PointSize=u.z*mix(.85,1.15,k); }`;
  const FS = `precision mediump float; varying float k; uniform vec4 f; void main(){ vec2 p=gl_PointCoord*2.-1.; float e=1.-smoothstep(.45,1.,dot(p,p)); float o=e*mix(.75,.95,k)*f.w; gl_FragColor=vec4(mix(vec3(1.,1.,.78),f.xyz,smoothstep(.0,.5,k))*o,o); }`;
  const VG = `attribute vec2 a; varying vec2 v; uniform vec4 u; uniform vec4 s; void main(){ v=a; gl_Position=vec4(a,0.,1.); }`;
  const FG = `precision highp float; varying vec2 v; uniform vec4 u; uniform vec4 s; uniform vec4 f; void main(){
      vec2 p=(v-vec2(0.,s.w))/u.xy; float d=length(p)/s.x, t=d-.985;
      float nur=t>0.?exp(-t*13.)*.42+exp(-t*4.)*.10:exp(t*16.)*.30;
      float b0=atan(p.y,p.x), e=.022+u.w*(.045+.028*sin(b0*2.+u.z)+.024*sin(b0*3.-u.z*1.3+1.)+.012*sin(b0*5.+u.z*1.7));      // halqaning ichki cheti to'lqinli
      float hal=smoothstep(-e-.03,-e+.004,t)*(1.-smoothstep(.0,.018,t));
      float o=clamp(nur+hal*.85,0.,1.)*f.w; vec3 r=f.xyz*o; float A=o;
      if(s.y>0.){ float b=1.-smoothstep(.96,1.,length(p)); A=max(A,b*.93)*b; r*=b; }
      gl_FragColor=vec4(r,A); }`;
  let G = null, P1, P2, B1, B2, soni = 0;
  function dastur(v, f) {
    const p = G.createProgram();
    for (const [t, s] of [[G.VERTEX_SHADER, v], [G.FRAGMENT_SHADER, f]]) { const x = G.createShader(t); G.shaderSource(x, s); G.compileShader(x); if (!G.getShaderParameter(x, G.COMPILE_STATUS) && !G.isContextLost()) throw new Error(G.getShaderInfoLog(x)); G.attachShader(p, x); }
    G.bindAttribLocation(p, 0, 'a'); G.linkProgram(p);
    const o = { p }; for (const n of ['u', 'm', 's', 'f']) o[n] = G.getUniformLocation(p, n); return o;
  }
  function boshla() {
    G = c.getContext('webgl', { alpha: true, premultipliedAlpha: true, antialias: false, powerPreference: 'low-power' });
    if (!G) return false;
    try { P1 = dastur(VS, FS); P2 = dastur(VG, FG); } catch (e) { console.log('dumaloq: ' + e.message); return false; }
    const n = []; for (let i = 0; i < QATOR; i++) for (let j = 0; j < USTUN; j++) n.push((i + 0.5) / QATOR * Math.PI, j / USTUN * 2 * Math.PI);
    soni = n.length / 2;
    B1 = G.createBuffer(); G.bindBuffer(G.ARRAY_BUFFER, B1); G.bufferData(G.ARRAY_BUFFER, new Float32Array(n), G.STATIC_DRAW);
    B2 = G.createBuffer(); G.bindBuffer(G.ARRAY_BUFFER, B2); G.bufferData(G.ARRAY_BUFFER, new Float32Array([-1, -1, 1, -1, -1, 1, 1, 1]), G.STATIC_DRAW);
    G.enableVertexAttribArray(0); G.enable(G.BLEND); G.blendFunc(G.ONE, G.ONE_MINUS_SRC_ALPHA);
    return true;
  }
  const olcha = () => { D = Math.min(devicePixelRatio || 1, 3); W = innerWidth; H = innerHeight; if (W && H) { c.width = Math.round(W * D); c.height = Math.round(H * D); } };

  // eng katta dumaloq radiusi (CSS piksel)
  const katta = () => KICHIK ? Math.min(W, H) / 2 : Math.min(W * 0.40, H * 0.27, 230);

  function rasm(t) {
    const R = katta(), ux = R / (W / 2), uy = R / (H / 2), y = KICHIK ? 0 : 5 * Math.sin(t / 23) / (H / 2);     // ekran kuyib qolmasligi uchun juda sekin suzadi
    G.viewport(0, 0, c.width, c.height); G.clearColor(0, 0, 0, 0); G.clear(G.COLOR_BUFFER_BIT);
    G.useProgram(P2.p); G.uniform4f(P2.u, ux, uy, S.oqim * 1.4 % 62.83, S.toq); G.uniform4f(P2.s, S.r, KICHIK ? 1 : 0, 1, y); G.uniform4f(P2.f, ...RANG, S.nur);
    G.bindBuffer(G.ARRAY_BUFFER, B2); G.vertexAttribPointer(0, 2, G.FLOAT, false, 0, 0); G.drawArrays(G.TRIANGLE_STRIP, 0, 4);
    G.useProgram(P1.p); G.uniform4f(P1.u, ux, uy, Math.max(1.6, (KICHIK ? 0.85 : 1.5) * D * (0.75 + 0.35 * S.r)), 0); G.uniform4f(P1.m, S.bur, 0.45 + 0.2 * Math.sin(t / 9), S.oqim, S.toq); G.uniform4f(P1.s, S.r, 0, 0, y); G.uniform4f(P1.f, ...RANG, S.nur);
    G.bindBuffer(G.ARRAY_BUFFER, B1); G.vertexAttribPointer(0, 2, G.FLOAT, false, 0, 0); G.drawArrays(G.POINTS, 0, soni);
  }
  // videokarta ishlamasa: oddiy halqa, u ham ovozga qarab to'lqinlanadi
  let g2 = null;
  function oddiy(t) {
    const R = katta() * S.r * 0.97, r = `rgba(255,237,0,`; g2.setTransform(D, 0, 0, D, 0, 0); g2.clearRect(0, 0, W, H);
    if (KICHIK) { g2.beginPath(); g2.arc(W / 2, H / 2, Math.min(W, H) / 2 - 1, 0, 7); g2.fillStyle = 'rgba(0,0,0,.93)'; g2.fill(); }
    g2.beginPath(); g2.arc(W / 2, H / 2, R, 0, 7);
    for (let i = 0; i <= 120; i++) { const f = i / 120 * 2 * Math.PI, x = R * (0.93 - S.toq * 0.22 * (1 + Math.sin(f * 3 + S.oqim * 2) * 0.6 + Math.sin(f * 5 - S.oqim * 3) * 0.4)); g2[i ? 'lineTo' : 'moveTo'](W / 2 + x * Math.cos(-f), H / 2 + x * Math.sin(-f)); }
    g2.fillStyle = r + 0.95 * S.nur + ')'; g2.fill('evenodd');
    g2.beginPath(); g2.arc(W / 2, H / 2, R, 0, 7); g2.lineWidth = KICHIK ? 4 : 14; g2.strokeStyle = r + 0.16 * S.nur + ')'; g2.stroke();
  }

  function chiz() {
    requestAnimationFrame(chiz);
    const t = sek();
    if (toxta || !W || !H || t - oxir < (holat === 'tinch' && S.kuch < 0.02 && t - tegT > 1 ? 0.045 : 0.012)) return;     // jim turganda batareya tejaladi
    oxir = t;
    const dt = Math.min(0.1, t - oldT); oldT = t;
    const yaq = (a, b, k) => a + (b - a) * (1 - Math.pow(1 - k, dt * 60));
    const gapir = holat === 'gapir', tingla = holat === 'tingla', oyla = holat === 'oyla';
    // ovoz darajasi: haqiqiysi kelmasa (ba'zi zaxira ovozlarda) o'zi mayin qimirlaydi
    let kuch = 0;
    if (gapir) kuch = t - ogT < 0.5 ? Math.pow(og, 0.75) : 0.16 + 0.3 * Math.abs(Math.sin(t * 5.1) * Math.sin(t * 2.3));
    else if (tingla) kuch = 0.6 * mik;
    mik *= Math.pow(0.02, dt);
    S.kuch = yaq(S.kuch, kuch, kuch > S.kuch ? 0.30 : 0.09);
    const teg = Math.max(0, 1 - (t - tegT) / 0.5), nafas = Math.sin(t * 1.1);
    const asos = KICHIK ? (gapir ? 0.70 : tingla ? 0.72 : 0.66) : gapir ? 0.66 : tingla ? 0.62 : oyla ? 0.54 : 0.50;
    S.r = yaq(S.r, Math.min(KICHIK ? 0.9 : 1, asos + 0.012 * nafas + (KICHIK ? 0.2 : 0.36) * S.kuch + 0.05 * teg), 0.22);
    S.toq = yaq(S.toq, (gapir ? 0.22 : tingla ? 0.15 : oyla ? 0.26 : 0.10) + 0.62 * S.kuch + 0.2 * teg, 0.2);
    S.nur = yaq(S.nur, gapir ? 1 : tingla ? 0.95 : oyla ? 0.7 + 0.15 * Math.sin(t * 4) : 0.6 + 0.07 * nafas, 0.07);
    S.oqim += dt * (oyla ? 1.5 : 0.45 + 2.1 * S.kuch); S.bur += dt * (oyla ? 1.1 : 0.10 + 0.5 * S.kuch);
    if (S.oqim > 900) S.oqim = 0;
    g2 ? oddiy(t) : G.isContextLost() || rasm(t);
  }

  window.kei = {
    holat(s) { holat = s || 'tinch'; if (holat !== 'gapir') og = 0; },
    og(v) { og = Math.max(0, Math.min(1, Number(v) || 0)); if (og > 0) ogT = sek(); },
    mik(v) { mik = Math.max(mik, Math.max(0, Math.min(1, Number(v) || 0))); },
    tegdi() { tegT = sek(); }, pauza(p) { toxta = !!p; }, uygot() { toxta = false; olcha(); },
    matn() {}, qara() {}, poz() {}, params() { return []; }, tur: () => g2 ? '2d' : 'gl',
  };
  c.addEventListener('webglcontextlost', (e) => e.preventDefault());
  c.addEventListener('webglcontextrestored', boshla);
  olcha();
  if (Q.get('oddiy') || !boshla()) { let x = c; if (G) { x = c.cloneNode(); c.replaceWith(x); x.width = c.width; x.height = c.height; } g2 = x.getContext('2d'); }
  addEventListener('resize', olcha); chiz();
  window.KEI_OK = 1;
  try { window.KeiNative && KeiNative.tayyor(); } catch (e) {}
})();
