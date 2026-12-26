"use strict";
// ---------- Kei bilan dars ----------
// Kei darsda ustoz bo'lib yonida o'tiradi: bo'limni o'zi ochadi, qoidani tushuntiradi, xatoni izohlaydi, savolga javob beradi.
// Bu yerda sahifalar kuzatiladi va kerakli paytda telefondagi xizmatga (Hamroh) qisqa xabar beriladi. Gapirish va tinglash o'sha yerda.
const KD = { on: false, holat: 0, mik: false, gap: "", bet: null, keyingi: null, navbat: false, kut: null, yubor: false, asbob: false, natija: "", salom: false, aytildi: new Set(), xato: [], soni: {}, blok: null, tugash: 0, joy: 0, ism: "Kei" };
const kdBor = () => !!(NATIVE && NATIVE.darsBoshla);
const kdToza = (s) => String(s || "").replace(/<[^>]+>/g, " ").replace(/&#39;/g, "'").replace(/&quot;/g, '"').replace(/&amp;/g, "&").replace(/&lt;/g, "<").replace(/&gt;/g, ">").replace(/\s+/g, " ").trim();
const kdNuq = (x) => { x = String(x || "").trim().replace(/\s+([.,!?])/g, "$1"); return /[.!?…]$/.test(x) ? x : x + "."; };
const kdQis = (s, n) => (s.length > n ? s.slice(0, n) + "…" : s);

{
  const st = document.createElement("style");
  st.textContent = `
  #kdp{position:fixed;left:0;right:0;top:0;height:128px;z-index:30;display:none;background:var(--sheet);border-bottom:1px solid var(--line);
    backdrop-filter:var(--glass);-webkit-backdrop-filter:var(--glass);box-shadow:0 14px 30px -22px rgba(5,59,54,.6)}
  #kdp .kdin{position:relative;max-width:480px;height:100%;margin:0 auto;padding:10px 0 10px 16px;display:flex;gap:6px}
  #kdp .kdl{flex:1;min-width:0;display:flex;flex-direction:column;gap:8px}
  #kdg{flex:1;min-height:0;overflow-y:auto;font:600 14.5px/1.4 var(--body);color:var(--ink);overflow-wrap:anywhere;scrollbar-width:none}
  #kdg::-webkit-scrollbar{display:none}
  #kdp .kdb{display:flex;gap:8px}
  #kdp .kdb button{min-height:42px;border-radius:99px;font:700 14px var(--body)}
  #kds{flex:1;background:var(--cyan);color:var(--on-neon);padding:0 12px;white-space:nowrap}
  #kds.mik{background:var(--red)}
  #kdx{width:42px;background:var(--line);color:var(--ink)}
  #kdj{flex:none;width:var(--kdw,130px);display:grid;place-items:center;border:0;background:none;padding:0}
  #kdj span{width:64px;height:64px;border-radius:50%;display:grid;place-items:center;font:800 26px var(--display);color:var(--on-neon);background:var(--grad)}
  body.kdars #kdp{display:block}
  body.kdars #app{padding-top:142px}
  body.kdars .toast{top:140px}
  body.kdars:not(:has(.stage)) #vjmic,body.kdars:not(:has(.stage)) #vjmsg{display:none!important}
  body.kdars .rextabs{top:136px}
  #kdo small{display:block;font-weight:500}`;
  document.head.appendChild(st);
  const p = document.createElement("div");
  p.id = "kdp"; p.setAttribute("role", "region"); p.setAttribute("aria-label", "Kei bilan dars");
  p.innerHTML = `<div class="kdin"><div class="kdl"><div id="kdg" aria-live="polite"></div><div class="kdb"><button id="kds" type="button"></button><button id="kdx" type="button" aria-label="Darsni tugatish">✕</button></div></div><button id="kdj" type="button" aria-label="Savol berish"></button></div>`;
  document.body.appendChild(p);
  $("kds").onclick = $("kdj").onclick = () => kdSavol();
  $("kdx").onclick = () => kdOchir();
}

// ---------- panel ----------
function kdPanel() {
  if (!KD.on) return;
  const g = $("kdg"), s = $("kds");
  const t = KD.gap || (KD.holat === 2 ? "…" : "Tushunmagan joying bo'lsa, savol ber.");
  if (g.textContent !== t) { g.textContent = t; g.scrollTop = g.scrollHeight; }
  s.classList.toggle("mik", KD.mik);
  s.textContent = KD.mik ? "🎙 Eshityapman, gapir" : KD.holat === 3 ? "✋ Savolim bor" : KD.holat === 2 ? "O'ylayapti…" : "🎙 Savol berish";
}
// ekrandagi Kei panelning o'ng tomoniga o'tiradi (bosish panelga o'tadi)
function kdJoy(qayta) {
  if (!NATIVE || !NATIVE.darsJoy) return;
  const j = KD.on && !document.hidden ? 128 : 0;
  if (j === KD.joy && !qayta) return;
  if (!j && !KD.joy) return;
  KD.joy = j; NATIVE.darsJoy(j);
}

// ---------- yoqish va o'chirish ----------
function kdYoq(suhbatdan) {
  const h = rexH(), oyna = h.kei !== false && h.ustga !== false && h.pufak && !h.yashirin;
  Object.assign(KD, { on: true, holat: 0, mik: false, gap: "", bet: null, salom: !suhbatdan, aytildi: new Set(), xato: [], soni: {}, blok: null, tugash: 0, ism: h.ism || "Kei" });
  let poz = {}; try { poz = JSON.parse(h.poz || "{}"); } catch {}
  $("kdp").style.setProperty("--kdw", (oyna ? Math.min(150, Math.max(100, (poz.ow || 130) - 8)) : 88) + "px");
  $("kdj").innerHTML = oyna ? "" : `<span>${esc(KD.ism.slice(0, 1))}</span>`;
  document.body.classList.add("kdars");
  NATIVE.darsBoshla(!!suhbatdan);
  try { NATIVE.darsLugat(kdLugat()); } catch {}
  kdJoy(true); kdPanel();
}
function kdOchir(gapirib) {
  if (!KD.on) return;
  clearTimeout(KD.kut);
  Object.assign(KD, { on: false, yubor: false, mik: false, holat: 0, bet: null, tugash: 0 });
  document.body.classList.remove("kdars");
  kdJoy();
  NATIVE.darsTugat(!!gapirib);
}
let KD_LUGAT = "";
function kdLugat() {
  if (KD_LUGAT) return KD_LUGAT;
  const s = new Set(), q = (t) => String(t || "").toLowerCase().split(/[^a-z']+/).forEach((w) => { if (w.length > 1) s.add(w); });
  ALL.forEach((w) => { q(w.en); q(w.ex); });
  LESSONS.forEach((L) => (L.tasks || []).forEach((t) => { q(t.en); q(t.s); q(t.a); (t.o || []).forEach(q); }));
  return (KD_LUGAT = [...s].join(" "));
}

// tugmalardan: tekshirib boshlaydi
function kdBoshla(bolim) {
  if (!kdBor()) return lateToast("Bu faqat telefondagi Yodla ilovasida ishlaydi");
  const h = rexH();
  if (!h.kalit) { lateToast("Avval Kei'ni sozlab ol"); return h.alohida ? 0 : rexView(); }
  if (!h.mik) return NATIVE.hamrohRuxsat("mik");
  if (h.jonli === false) { NATIVE.hamrohSozla(JSON.stringify({ jonli: true })); lateToast("Jonli suhbat yoqildi"); }
  if (!h.yoniq && !h.alohida) NATIVE.hamrohYoq(true);
  kdYoq(false);
  const r = kdOch(bolim);
  if (/^xato/.test(r)) { lateToast(r.replace(/^xato:\s*/, "").replace(/^./, (c) => c.toUpperCase())); kdOchir(); }
}

// ---------- gapirish navbati ----------
const kdOvoz = () => { try { if (curAudio && !curAudio.paused && !curAudio.ended) return true; } catch {} try { return speechSynthesis.speaking; } catch { return false; } };
function kdAyt(matn, kech) {
  clearTimeout(KD.kut);
  const t0 = Date.now();
  KD.yubor = true;
  const f = () => {
    if (!KD.on) return;
    // Yodla'ning o'z ovozi (to'g'ri javobni o'qish) tugasin
    if (document.hidden || (kdOvoz() && Date.now() - t0 < 4500)) { KD.kut = setTimeout(f, 200); return; }
    if (KD.salom) { matn = "Dars hozir boshlandi: avval bir og'iz iliq gap ayt. " + matn; KD.salom = false; }
    KD.yubor = false; KD.gap = ""; KD.holat = 2; kdPanel();
    NATIVE.darsXabar("(DARS. " + matn + ")");
  };
  KD.kut = setTimeout(f, kech === undefined ? 450 : kech);
}
function kdJim() {
  clearTimeout(KD.kut); KD.yubor = false;
  if (KD.holat || KD.mik) { KD.holat = 0; KD.mik = false; NATIVE.darsJim(); kdPanel(); }
}
function kdSavol() {
  if (!KD.on) return;
  clearTimeout(KD.kut); KD.yubor = false; KD.salom = false;
  try { if (curAudio) curAudio.pause(); } catch {}
  stopHear();
  NATIVE.darsSavol();
}
// ovozli javob rejimi Kei gapirayotganda yoki seni eshitayotganda aralashmasin
window.kdBand = () => KD.on && (KD.yubor || KD.mik || KD.holat > 1);

// ---------- sahifani tushunish ----------
function kdJavob(t) {
  if (!t) return "";
  if (t.type === "choose") return `${t.w.en} = ${t.w.uz}`;
  if (t.type === "chooseUz" || t.type === "build") return `${t.w.uz} = ${t.w.en}`;
  if (t.s && t.a !== undefined) return t.s.replace("___", Array.isArray(t.a) ? t.a[0] : t.a);
  return [t.en || (typeof t.a === "string" ? t.a : ""), t.uz].filter(Boolean).join(" = ");
}
function kdMatni() {
  const el = document.createElement("div");
  el.innerHTML = $app.innerHTML;
  el.querySelectorAll(".tabs, .opts, .bank, .ghud, svg, script, style, #kdo").forEach((x) => x.remove());
  el.querySelectorAll("button, div, p, li, h2, h3, section").forEach((x) => x.append(" "));
  return el.textContent.replace(/[←×]/g, " ").replace(/\s+/g, " ").trim();
}
function kdMatn(b) {
  if (!b) return "";
  if (b.t !== "savol") return kdQis(kdMatni(), b.t === "qoida" || b.t === "karta" ? 1500 : 800);
  const t = b.v || {}, o = [...$app.querySelectorAll(".opts .opt, .bank .wchip")].map((x) => kdToza(x.innerHTML)).filter(Boolean);
  const L = t.lid && LESSONS.find((l) => l.id === t.lid);
  return `Savol: ${kdQis(kdMatni(), 400)}${o.length ? ` Variantlar: ${o.join(" | ")}.` : ""}${L ? ` Mavzu: ${L.title}.` : ""} To'g'ri javob (u javob bermaguncha AYTMA, faqat yo'l-yo'riq ber): ${kdNuq(kdJavob(t))}${kdSheet() ? " Gojo bu savolga xato javob berdi, to'g'ri javob ekranda ko'rinib turibdi." : ""}`;
}
const kdSheet = () => document.querySelector(".sheet:not(.ulock)");
const kdXatolar = () => (KD.xato.length ? ` Xatolari: ${KD.xato.slice(-5).map((x) => `${x.m ? `"${x.m}" dedi, ` : ""}to'g'risi "${x.t}"`).join("; ")}.` : " Bitta ham xato qilmadi.");

// har sahifada Kei nima deyishi. Bo'sh = jim turadi
function kdVazifa(b) {
  const bir = (k) => { if (KD.aytildi.has(k)) return false; KD.aytildi.add(k); return true; };
  if (b.t === "qoida") return bir("q" + b.n) ? `Gojo oldida "${b.n}" qoidasi ochildi. Uni ustozdek 3-5 qisqa gapda tushuntir: qachon kerak, qanday tuziladi, bitta sodda inglizcha misol. Oxirida bitta oson tekshiruv savoli ber va javobini kut.` : "";
  if (b.t === "karta") { const k = kdToza(($app.querySelector(".ycard h3") || {}).innerHTML); return bir("k" + k) ? `Yangi varaq ochildi: "${k}". Eng muhim joyini 2-3 qisqa gapda tushuntir, savol berma.` : ""; }
  if (b.t === "kirish") return bir("o" + b.n) ? `"${b.n}" bo'yicha o'yin sahifasi ochildi. Bitta qisqa gap bilan ruhlantir va Boshlash tugmasini bosishini ayt.` : "";
  if (b.t === "yozuv") return bir("y" + b.n) ? `Endi Gojo "${b.n}" mavzusida o'zi gap yozadi. Vazifani 1-2 gapda tushuntir va bitta g'oya ber (uning hayotidan: ish, oila, Koreya), lekin tayyor gapni aytib berma.` : "";
  if (b.t === "tekshir") return `Gojo bu gaplarni o'zi yozdi: ${b.l.map((x, i) => `${i + 1}) ${x}`).join(" ")} Har birini diqqat bilan tekshir. Haqiqiy xatosi borini ayt: qaysi gap, nima noto'g'ri, to'g'risi qanday, nega. To'g'ri gapga xato deb aytma. Hammasi to'g'ri bo'lsa, shuni ayt va eng yaxshisini maqta. Ko'pi bilan 6 qisqa gap.`;
  if (b.t === "yutdi") return `O'yin tugadi, Gojo yutdi: ${b.n} savoldan ${b.ok} tasi to'g'ri.${!KD.xato.length && b.ok < b.n ? " Xato qilmadi, faqat ba'zi savolni o'tkazib yubordi." : kdXatolar()} 1-2 gapda natijani ayt; xatosi bo'lsa, bittasini eslatib qo'y.`;
  if (b.t === "yutqazdi") return `O'yinda jonlari tugadi.${kdXatolar()} Kayfiyatini tushirma. Xatolari ortidagi umumiy sababni 2-3 gapda sodda qilib tushuntir, keyin qayta o'ynashga chaqir.`;
  if (b.t === "natija") return `Mashq tugadi: ${b.ok}/${b.n}.${kdXatolar()} 1-2 gapda xulosa qil.`;
  if (b.t === "yakun") return "Bugungi dars to'liq tugadi. 2-3 gapda yakunla: nimani o'rganganini ayt, chin dildan maqta va xayrlash. Savol berma.";
  if (b.t === "boshqa" && KD.salom) return "Gojo oldida mashg'ulot sahifasi ochildi (mazmuni pastda). Nima qilishini bir gapda ayt, keyin jim tur.";
  if (b.t === "savol" && KD.salom) return "Ekranda savol turibdi. Bir og'iz ruhlantir, javobni aytma, keyin jim tur.";
  return "";
}

function kdSahifa(s) {
  let b = KD.keyingi;
  KD.keyingi = null;
  if (/class="ycard|ycard"/.test(s)) b = { t: "karta" };
  else if (KD.navbat && /class="prog"/.test(s) && /class="stage"/.test(s)) b = { t: "savol", v: window.__t };
  else { KD.navbat = false; b = b || { t: "boshqa" }; }
  if (!KD.asbob) kdJim();
  KD.bet = b;
  if (KD.tugash) return;
  NATIVE.darsBet(kdMatn(b));
  const v = kdVazifa(b);
  if (KD.asbob) { KD.natija = v || (b.t === "savol" ? "Ekranda savol ochildi. Bir og'iz ruhlantir, javobni aytma." : ""); return; }
  if (v) kdAyt(v);
  if (b.t === "yakun") { KD.tugash = Date.now(); }
}

// ---------- Yodla sahifalariga ulanish ----------
{
  const _html = html;
  html = function (s) {
    const r = _html.apply(this, arguments);
    if (KD.on) try { kdSahifa(String(s)); } catch (e) { console.error(e); }
    return r;
  };
  // sahifa ochilishidan oldin uning turi eslab qolinadi
  const ora = (nom, f) => {
    const _f = window[nom];
    if (typeof _f !== "function") return;
    window[nom] = function (...a) {
      if (KD.on) try { KD.keyingi = f(...a); } catch (e) { KD.keyingi = null; }
      try { return _f.apply(this, a); } finally { KD.keyingi = null; }
    };
  };
  const mavzu = (U) => (U && (U.t || U.id)) || "";
  ora("gQisqa", (U) => ({ t: "qoida", n: mavzu(U) }));
  ora("deepRule", (li) => ({ t: "qoida", n: LESSONS[li].title }));
  ora("lessonTheory", (li) => ({ t: "qoida", n: LESSONS[li].title }));
  ora("gOyin", (U) => ({ t: "kirish", n: mavzu(U) }));
  ora("gYoz", (U) => ({ t: "yozuv", n: mavzu(U) }));
  ora("gYozRes", (U, l) => ({ t: "tekshir", l }));
  ora("gOyinLose", () => ({ t: "yutqazdi" }));
  ora("gOyinWin", (U, G, ok, n) => ({ t: "yutdi", ok, n }));
  ora("practiceDone", (t, ok, n) => ({ t: "natija", ok, n }));

  const _run = runQueue;
  runQueue = function (q, cfg) {
    if (KD.on) { KD.navbat = true; KD.xato = []; }
    return _run.call(this, q, cfg);
  };

  // xato javob: nima tanlagani, to'g'risi va sababi bilan Kei'ga beriladi
  const _sheet = sheet;
  sheet = function (togri, cont, why) {
    if (!KD.on) return _sheet.apply(this, arguments);
    const w = $app.querySelector(".opt.wrong"), t = window.__t || {};
    const m = kdToza(w ? w.innerHTML : ($("inp") && $("inp").value) || ($("ans") && $("ans").textContent) || "");
    const r = _sheet.call(this, togri, () => { kdJim(); cont(); }, why);
    const k = t.lid || t.type || "", n = (KD.soni[k] = (KD.soni[k] || 0) + 1);
    KD.xato.push({ m: kdQis(m, 80), t: kdQis(kdToza(togri), 120) });
    NATIVE.darsBet(kdMatn(KD.bet));
    kdAyt(`Gojo xato javob berdi.${m ? ` U shunday dedi: "${kdQis(m, 120)}".` : ""} To'g'risi: "${kdToza(togri)}".${why ? ` Izoh: ${kdNuq(kdQis(kdToza(why), 350))}` : ""}${n > 1 ? ` Bu mavzuda ${n}-xatosi: endi boshqacha, soddaroq misol bilan tushuntir.` : ""} 2-3 qisqa gapda ayt: nega noto'g'ri va buni qanday eslab qolish mumkin. Boshqa savol berma.`, 350);
    return r;
  };

  // Yodla ovozi yoki ovozli javob boshlansa, Kei jim bo'ladi
  const _speak = speak;
  speak = function () { if (KD.on && !KD.yubor) kdJim(); return _speak.apply(this, arguments); };
  const _hear = hear;
  hear = function () { if (KD.on) kdJim(); return _hear.apply(this, arguments); };

  const tugadi = () => { try { return !!(KD.blok && !KD.tugash && (KD.blok.q ? !S.ust.debt.some((d) => d.id === KD.blok.q) : uDay(KD.blok.dk).fin[KD.blok.id])); } catch { return false; } };
  const _uh = ustozHome;
  ustozHome = function () {
    if (KD.on && tugadi()) KD.keyingi = { t: "yakun" };
    try { _uh.apply(this, arguments); } finally { KD.keyingi = null; }
    if (!kdBor() || KD.on || $("kdo")) return;
    const hero = $app.querySelector(".uhero");
    if (!hero) return;
    hero.insertAdjacentHTML("afterend", `<button class="card rexc" id="kdo" type="button"><span class="rexav">📖</span><span><b>Kei bilan dars</b><small class="muted">Tushuntiradi, xatoingni izohlaydi, savolingga javob beradi.</small></span></button>`);
    $("kdo").onclick = () => kdBoshla("navbatdagi");
  };
  // qadam tugagach keyingisini Kei o'zi ochadi (chiqib ketilgan bo'lsa, ochmaydi)
  const _ub = uBlockView;
  uBlockView = function (c, yangi) {
    if (KD.on && tugadi()) KD.keyingi = { t: "yakun" };
    try { _ub.apply(this, arguments); } finally { KD.keyingi = null; }
    const b = $("sgo");
    if (KD.on && yangi && b) { setTimeout(() => { if (KD.on && $("sgo") === b) b.click(); }, 1300); return; }
    if (!kdBor() || KD.on || !b || !b.isConnected) return;
    b.insertAdjacentHTML("afterend", `<button class="btn ghost" id="kdo" type="button">📖 Kei bilan birga</button>`);
    $("kdo").onclick = () => kdBoshla("navbatdagi");
  };
}

// ---------- bo'lim ochish ----------
// bugungi rejadagi navbatdagi qadam. k berilsa, faqat o'sha qadam bo'lsa ochiladi
function kdReja(k, yengil) {
  if (!uOn()) { if (k) return "xato: Ustoz rejimi o'chiq"; smartPractice(); return "Aralash mashq ochildi (Ustoz rejimi o'chiq)."; }
  const now = Date.now(), g = uGate(now);
  let c, ctx;
  if (g && g.debt) { c = { debt: g.debt.id }; ctx = uFindCtx(c); KD.blok = { q: g.debt.id }; }
  else {
    const b = (g && g.b) || uBlocks(now).find((x) => x.main && x.kind === "yol" && !uDay(x.dk).fin[x.id] && !uDay(x.dk).exc[x.id] && now < x.dead);
    if (!b) return "";
    c = { t: b.start, bid: b.id }; ctx = { b };
    uEnsure(b, true); uAutoMark(ctx); KD.blok = { dk: b.dk, id: b.id };
  }
  const st = ctx && uSteps(ctx).find((s) => !uDoneMap(ctx)[s.id]);
  if (!st) return "";
  const nom = uval(USTEP[st.k].t, st.a);
  if (k && st.k !== k) return `xato: avval navbatdagi qadam kerak: ${nom}. dars_och navbatdagi ni chaqir`;
  uGo(c, st);
  if (yengil && $("lite")) $("lite").click();
  return `Ochildi: ${nom}.`;
}
const kdKalit = (s) => String(s || "").toLowerCase().replace(/[^a-z0-9]+/g, " ").trim();
function kdMavzu(q) {
  const k = kdKalit(q), T = GTOPICS();
  if (!k) return null;
  const nomi = (U) => [U.g, U.t, (gL(U.g) || {}).title].map(kdKalit);
  return T.find((U) => nomi(U).includes(k)) || T.find((U) => nomi(U).some((n) => k.length > 2 && n.includes(k)))
    || T.map((U) => { const n = ` ${nomi(U).join(" ")} `; return [U, k.split(" ").filter((w) => w.length > 2 && n.includes(` ${w} `)).length]; }).sort((a, b) => b[1] - a[1]).filter((x) => x[1] > 0).map((x) => x[0])[0] || null;
}
function kdMashq(U) {
  const q = shuffle(gPool(U.g)).slice(0, 12).map((t) => gTask(t, U));
  runQueue(q, { back: ustozHome, pool: gUzPool(gPool(U.g)), onDone: (m, ok, n) => practiceDone(U.t, ok, n, () => kdMashq(U)) });
}
function kdOch(x) {
  const q = String(x || "").toLowerCase().trim() || "navbatdagi";
  const g = uOn() ? uGate() : null, U = yCur();
  const band = "xato: hozir dars vaqti, avval bugungi dars tugasin. dars_och navbatdagi ni chaqir";
  document.querySelectorAll(".sheet").forEach((e) => e.remove());
  if (/^(navbatdagi|bugungi|dars)$/.test(q)) {
    const r = kdReja();
    if (r) return r;
    UCTX = null; smartPractice();
    return "Bugungi reja bajarilgan (yoki bugun dam olish kuni), shuning uchun aralash mashq ochildi.";
  }
  if (q === "oyin" || q === "o'yin" || q === "yengil") {
    const r = kdReja("goyin", q === "yengil");
    if (r && !/^xato/.test(r) || g) return r || band;
    if (!U || !U.g) return "xato: hozir grammatika o'yini yo'q";
    UCTX = null; gOyin(U, q === "yengil"); return `O'yin ochildi: ${U.t}.`;
  }
  if (q === "gap_yozish" || q === "yozuv") {
    const r = kdReja("gyoz");
    if (r && !/^xato/.test(r) || g) return r || band;
    if (!U || !U.g) return "xato: hozir yozuv mashqi yo'q";
    UCTX = null; gYoz(U); return `Gap yozish ochildi: ${U.t}.`;
  }
  const qoida = q === "qoida";
  if (qoida) { const r = kdReja("gqoida"); if (r && !/^xato/.test(r)) return r; }
  const mashqlar = { xatolar: [mistPractice, () => mistList().length, "xatolar daftari bo'sh"], sozlar: [review, () => dueWords().length, "bugun takrorlanadigan so'z yo'q"], "so'zlar": [review, () => dueWords().length, "bugun takrorlanadigan so'z yo'q"],
    gapirish: [practiceSpeak, () => 1, ""], aralash: [smartPractice, () => 1, ""] };
  if (g && !qoida) return band;
  const m = mashqlar[q];
  if (m) { if (!m[1]()) return "xato: " + m[2]; UCTX = null; m[0](); return "Mashq ochildi."; }
  const M = qoida ? U : kdMavzu(q);
  if (!M || !M.g) return `xato: "${x}" degan bo'lim topilmadi`;
  const y = yState(), T = GTOPICS();
  if (y && T.indexOf(M) > T.indexOf(U) && U && U.g) return `xato: "${M.t}" yo'lda hali ochilmagan, hozirgi mavzu "${U.t}". Xohlasa, og'zaki qisqa tushuntirib ber`;
  UCTX = null;
  deepRule(gLi(M.g), () => (uOn() && uGate() ? kdOch("navbatdagi") : kdMashq(M)));
  return `Qoida ochildi: ${M.t}.`;
}

// ekrandagi "davom" tugmasini bosadi, lekin savolga Gojo o'rniga javob bermaydi
function kdDavom() {
  const s = document.querySelector(".sheet button");
  if (s) { s.click(); return "Keyingisiga o'tildi."; }
  if (KD.bet && KD.bet.t === "savol") return "xato: ekranda savol turibdi, unga Gojo o'zi javob berishi kerak";
  const asosiy = [...$app.querySelectorAll(".btn.main")].filter((b) => !["chk", "kdo"].includes(b.id)).pop();
  for (const b of [$("nx"), $("go"), $("sgo"), $("ugo"), asosiy]) {
    if (!b || b.offsetParent === null) continue;
    if (b.disabled) return "xato: avval ekrandagi vazifani bajarishi kerak";
    const t = kdToza(b.innerHTML);
    b.click();
    return `"${t}" bosildi.`;
  }
  return "xato: bu sahifada davom tugmasi yo'q, dars_och bilan bo'lim och";
}

// Kei suhbat paytida o'zi chaqiradi: natija unga qaytadi
window.kdAmal = (amal, x) => {
  if (!kdBor()) return "xato: ilova tayyor emas";
  KD.natija = "";
  const yangi = !KD.on;
  try {
    if (amal === "tugat") { kdOchir(true); return "Dars tugatildi. Qisqa xayrlash."; }
    if (yangi) kdYoq(true);
    KD.asbob = true;
    const r = amal === "och" ? kdOch(x) : kdDavom();
    if (/^xato/.test(r)) { if (yangi) { KD.asbob = false; kdOchir(true); } return r; }
    return r + (KD.natija ? " " + KD.natija : "");
  } catch (e) { console.error(e); return "xato: ochilmadi"; }
  finally { KD.asbob = false; }
};

// ---------- xizmatdan keladigan xabarlar ----------
{
  const _h = window.hamrohHodisa;
  window.hamrohHodisa = (o) => {
    if (KD.on && o) {
      const old = KD.holat;
      if (o.holat !== undefined && !(KD.yubor && o.holat === 0)) KD.holat = o.holat;
      if (o.tur === "gap") KD.gap = o.m || "";
      if (o.tur === "mik") KD.mik = o.m === "1";
      if (o.tur === "javob") { try { const j = JSON.parse(o.m); if (j.u) KD.gap = j.u; } catch {} }
      if (o.tur === "xato") KD.gap = "⚠ " + (o.m || "Ulanmadi");
      if (o.tur === "darsTugadi") { KD.joy = KD.joy || 128; kdOchir(); }
      // xayrlashib bo'lgach dars o'zi yopiladi
      else if (KD.tugash && old === 3 && KD.holat !== 3) setTimeout(() => { if (KD.on && KD.tugash && KD.holat !== 3) kdOchir(); }, 900);
      kdPanel();
    }
    if (_h) _h(o);
  };
  const _s = window.yodlaSahifa;
  window.yodlaSahifa = (s) => { if (String(s).startsWith("dars:")) return kdBoshla(String(s).slice(5)); if (_s) _s(s); };
  const _q = window.yodlaQaytdi;
  window.yodlaQaytdi = () => { try { if (_q) _q(); } finally { kdJoy(true); } };
  document.addEventListener("visibilitychange", () => { if (document.hidden && KD.on) kdJim(); kdJoy(); });
  setInterval(() => { kdJoy(); if (KD.tugash && Date.now() - KD.tugash > 45000) kdOchir(); }, 700);
  if (typeof uOn === "function" && document.querySelector(".uhero") && !$("kdo") && kdBor()) ustozHome();
}
