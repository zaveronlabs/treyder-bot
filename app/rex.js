// Rex: kun bo'yi yoningdagi hamroh (do'st + inglizcha ustoz). Asosiy ish telefonning o'zida (Hamroh xizmati):
// pufakcha, ovoz, Gemini. Bu yerda: sozlash, suhbat tarixi, eslab qolganlari va Yodla holatini Rex'ga yuborish.
const REX_OVOZ = { "uz-UZ-SardorNeural": "Sardor (erkak)", "uz-UZ-MadinaNeural": "Madina (ayol)" };

function rexH() {
  try { return JSON.parse(NATIVE.hamrohHolat()) || {}; } catch { return {}; }
}

// Yodla'dagi bugungi darslar va mavzu: Rex holatni bilishi uchun
function rexSync() {
  if (!NATIVE || !NATIVE.hamrohYodla) return;
  try {
    const o = { t: Date.now() };
    if (typeof uOn === "function" && uOn()) {
      const now = Date.now(), rec = S.ust.days[todayStr(now)] || { fin: {}, exc: {} };
      o.bugun = uBlocks(now).filter((b) => b.core).map((b) => ({ n: uTitle(b), vaqt: hhmm(b.start) + "–" + hhmm(b.dead), bosh: b.start, oxir: b.dead, asosiy: !!b.main, ok: !!(rec.fin[b.id] || rec.exc[b.id]) }));
      const d = uDisc(7);
      if (d !== null) o.intizom = d + "%";
    }
    const U = typeof yCur === "function" ? yCur() : null;
    if (U) o.mavzu = typeof yName === "function" ? yName(U) : U.t;
    NATIVE.hamrohYodla(JSON.stringify(o));
  } catch (e) { console.error(e); }
}
if (typeof uSync === "function") {
  const _rexUSync = uSync;
  uSync = function () { _rexUSync.apply(this, arguments); rexSync(); };
}

function rexCard() {
  if (!NATIVE || !NATIVE.hamrohHolat) return "";
  const h = rexH(), ism = esc(h.ism || "Rex");
  const sub = !h.kalit ? "Bir marta sozlaysan, keyin kun bo'yi yoningda bo'ladi." : h.yoniq ? "Yoningda. Gaplashish va sozlash." : "Hozir o'chiq.";
  return `<button class="card rexc" id="rexo" type="button"><span class="rexav">${ism.slice(0, 1)}</span><span><b>${ism}</b><br><small class="muted">${sub}</small></span></button>`;
}
if (typeof ustozHome === "function") {
  const _rexUH = ustozHome;
  ustozHome = function () { _rexUH.apply(this, arguments); if ($("rexo")) $("rexo").onclick = () => rexView(); };
}
if (typeof home === "function") {
  const _rexHome = home;
  home = function () {
    _rexHome.apply(this, arguments);
    const hero = document.querySelector(".panel.hero");
    if (hero && !$("rexo") && NATIVE && NATIVE.hamrohHolat) {
      hero.insertAdjacentHTML("afterend", rexCard());
      if ($("rexo")) $("rexo").onclick = () => rexView();
    }
  };
}

let REX_ORQA = null;
function rexChiq() {
  const f = REX_ORQA; REX_ORQA = null;
  if (f) return f();
  if (typeof uOn === "function" && uOn()) return ustozHome();
  return home();
}

function rexChat(h) {
  const t = (h.tarix || []).slice(-40);
  if (!t.length) return `<p class="muted center">Hali gaplashmadingiz. Pastdagi 🎙 ni bos yoki yoz.</p>`;
  return t.map((x) => `<div class="rexm ${x.r === "u" ? "sen" : "u"}">${esc(x.t)}</div>`).join("");
}

const REX_JONLI = { Leda: "Leda · yosh", Aoede: "Aoede · yengil", Zephyr: "Zephyr · yorqin", Sulafat: "Sulafat · iliq", Achernar: "Achernar · mayin", Kore: "Kore · qat'iy",
  Laomedeia: "Laomedeia · sho'x", Autonoe: "Autonoe · yorqin", Despina: "Despina · silliq", Callirrhoe: "Callirrhoe · bemalol", Vindemiatrix: "Vindemiatrix · nozik", Pulcherrima: "Pulcherrima · dadil" };
const REX_JMODEL = { "": "Avtomatik", "gemini-2.5-flash-native-audio-preview-12-2025": "Native Audio (eng his-tuyg'uli)", "gemini-3.8-live": "3.8 Live", "gemini-3.1-flash-live-preview": "3.1 Flash Live" };
const REX_POZ_KEI = { s: 1.15, x: 0.68, y: 0.4, r: -28, ow: 130, oh: 150 };
const REX_POZ_BOSHQA = { s: 1.0, x: 0.6, y: 0.45, r: -12, ow: 130, oh: 150 };
const REX_SURG = [["s", "Kattaligi", 0.3, 3, 0.05], ["x", "Chap ↔ o'ng", -0.2, 1.2, 0.01], ["y", "Tepa ↕ past", -0.2, 1.2, 0.01], ["r", "Qiyaligi", -60, 60, 1], ["ow", "Oyna eni", 80, 300, 2], ["oh", "Oyna bo'yi", 80, 360, 2]];
window.rexXabar = (m) => lateToast(m);
function rexPoz(h) { let p = {}; try { p = JSON.parse(h.poz || "{}"); } catch (e) {} return Object.assign({}, h.modelYol ? REX_POZ_BOSHQA : REX_POZ_KEI, p); }
// O'zbekcha tabiiy ovoz (NeuronAI): Gemini o'ylaydi, o'zbekchani ona tilidek ovoz o'qiydi
function rexNeuronCard(h) {
  const on = h.uzXizmat === "neuron";
  const kalit = h.neuronKalit
    ? `<button class="btn ghost" id="rexnkn" type="button">NeuronAI kalitini almashtirish</button>`
    : `<ol class="urules"><li>Telefonda <b>my.neuronai.uz</b> saytini och va ro'yxatdan o't.</li><li>Balansni to'ldir (oz pul ham uzoqqa yetadi).</li><li><b>API kalit</b> yarat, nusxa olib shu yerga qo'y.</li></ol>
      <div class="rexrow"><input class="rexin" id="rexnk" type="password" autocomplete="off" placeholder="NeuronAI kaliti"><button class="btn main" id="rexnks" type="button">Saqlash</button></div>`;
  return `<button class="opt rextg ${on ? "sel" : ""}" data-rx="uzx" type="button"><span>NeuronAI (pullik)<small>O'z kaliting bilan ishlaydi.</small></span><i>${on ? "Yoqiq" : "O'chiq"}</i></button>
    ${kalit}
    ${h.neuronKalit ? `<label class="muted small">Ovozni bos: tanlanadi va namunasi eshitiladi</label><div class="grid3" id="rexnv" style="grid-template-columns:repeat(2,minmax(0,1fr))"><span class="muted small">Ovozlar yuklanyapti...</span></div>` : ""}`;
}
let REX_NV = null;
window.rexNeuronOvozlar = (js) => {
  const el = $("rexnv"); if (!el) return;
  let d = {}; try { d = JSON.parse(js); } catch (e) {}
  if ((d.ovozlar || []).length) REX_NV = js;
  if (d.xato || !(d.ovozlar || []).length) { el.innerHTML = `<span class="muted small">${esc(d.xato || "Ovozlar topilmadi")}</span>`; return; }
  const h = rexH();
  const tanl = h.neuronOvoz || "";
  el.innerHTML = d.ovozlar.map((v) => `<button class="opt ${v.id === tanl ? "sel" : ""}" data-nv="${esc(v.id)}" type="button">${esc(v.name || v.id)}${v.language ? ` · ${esc(v.language)}` : ""}</button>`).join("");
  el.querySelectorAll("[data-nv]").forEach((b) => b.addEventListener("click", () => {
    NATIVE.hamrohSozla(JSON.stringify({ neuronOvoz: b.dataset.nv }));
    el.querySelectorAll("[data-nv]").forEach((x) => x.classList.toggle("sel", x === b));
    NATIVE.neuronSinov && NATIVE.neuronSinov(b.dataset.nv);
  }));
};
function rexQahramonCard(h) {
  if (h.kei === false) return "";
  const p = rexPoz(h);
  return `<section class="card"><b>Qahramon: ${h.modelYol ? esc(h.modelYol.split("/").pop().replace(/\.model3\.json$/i, "")) : "Kei"}</b>
    <span class="muted small">Booth yoki itch.io'dan yuklagan Live2D zip faylini qo'ysang, Kei o'rnida o'sha chiqadi.</span>
    <button class="btn main" id="rexqt" type="button">📁 Boshqa qahramon (zip) tanlash</button>
    ${h.modelYol ? `<button class="btn ghost" id="rexqk" type="button">Kei'ga qaytish</button>` : ""}
    ${h.qahramonXato === "RUXSAT" ? `<span class="small" style="color:#d9534f">⚠ Telefon bu faylni Yodla'ga bermadi.</span>` : h.qahramonXato ? `<span class="small" style="color:#d9534f;white-space:pre-wrap">⚠ ${esc(h.qahramonXato)}</span>` : ""}
    <details class="rexd" ${h.qahramonXato ? "open" : ""}><summary>Zip ochilmasa</summary>
      ${h.faylRuxsat ? "" : `<button class="btn ${h.qahramonXato === "RUXSAT" ? "main" : "ghost"}" id="rexqf" type="button">🔓 Barcha fayllarga ruxsat berish</button><span class="muted small">Ro'yxatda Yodla'ni yoq, keyin qaytib zip'ni qayta tanla.</span>`}
      <button class="btn ghost" id="rexqt2" type="button">📂 Boshqa oyna orqali tanlash</button>
      <span class="muted small">Yoki: <b>Fayllar</b> ilovasida zip'ni uzoq bos → <b>Ulashish</b> → <b>Kei qahramoni</b>.</span></details></section>
    <section class="card"><b>Joyi va kattaligi</b><span class="muted small">Surib ko'r, ekranda darhol o'zgaradi.</span>
    ${REX_SURG.map(([k, t, a, b, st]) => `<label class="muted small">${t}: <b id="rexpv_${k}">${p[k]}</b></label><input type="range" class="rexsl" data-rp="${k}" min="${a}" max="${b}" step="${st}" value="${p[k]}" style="width:100%">`).join("")}
    <button class="btn ghost" id="rexqr" type="button">Joyini tiklash</button></section>`;
}

// ---------- telefonda ishlaydigan o'zbekcha ovoz ----------
function rexUz() { try { return JSON.parse(NATIVE.uzOvozHolat()) || {}; } catch { return {}; } }
function rexUzHtml(u) {
  if (u.tayyor) return "";
  if (u.yuklanyapti) return `<div class="rexpb"><i style="width:${u.foiz || 0}%"></i></div><span class="muted small">Ovoz yuklanyapti: ${u.foiz || 0}%. Shu sahifada turganing ma'qul. Tugaguncha jonli ovoz gapiradi.</span>`;
  return `${u.xato ? `<span class="small" style="color:#d9534f">⚠ ${esc(u.xato)}</span>` : ""}<button class="btn main" id="rexuzy" type="button">⬇ ${u.foiz > 0 ? `Davom ettirish (${u.foiz}%)` : `Yuklab olish (${u.mb || 117} MB, bir marta)`}</button>`;
}
function rexUzBind() {
  if ($("rexuzy")) $("rexuzy").onclick = () => { NATIVE.uzOvozYukla(); setTimeout(rexUzYangila, 200); };
}
function rexUzYangila() {
  const el = $("rexuzh"); if (!el) return;
  const u = rexUz();
  if (u.tayyor && el.innerHTML) { lateToast("Ovoz tayyor ✓"); return rexView(); }
  el.innerHTML = rexUzHtml(u); rexUzBind();
}

// oxirgi javob qancha kutdirgani, bosqichlari bilan
function rexVaqt(h, usul) {
  const v = String(h.vaqt || "").split(" "), sn = (x) => (x / 1000).toFixed(1).replace(".", ",");
  let t = "";
  if (v[0] === "jonli") t = `Oxirgi javobni ${sn(+v[1] + +v[2] + +v[3])} soniyada boshladi (o'ylash ${sn(+v[1])}, matn ${sn(+v[2])}, ovoz ${sn(+v[3])}).`;
  else if (v[0] === "eski" || v[0] === "yozma") t = `Oxirgi javobni ${sn(+v[1])} soniya o'yladi (${v[0] === "eski" ? "sekin yo'l" : "yozma"}).`;
  if (t && usul === "uz" && h.uzTez) t += ` Telefon tezligi: ${h.uzTez.toFixed(1)}x.`;
  return (t ? `<span class="muted small">${t}</span>` : "") + (h.jonliXato && h.jonli !== false ? `<details class="rexd"><summary>⚠ Jonli suhbat ulanmadi, sekin yo'l ishlayapti</summary><span class="muted small" style="white-space:pre-wrap">${esc(h.jonliXato)}</span></details>` : "");
}

function rexVaqtMatn(at) {
  const d = new Date(at), k = (x) => x.toDateString(), t = String(d.getHours()).padStart(2, "0") + ":" + String(d.getMinutes()).padStart(2, "0");
  return (k(d) === k(new Date()) ? "bugun" : k(d) === k(new Date(Date.now() + 864e5)) ? "ertaga" : d.getDate() + "." + String(d.getMonth() + 1).padStart(2, "0")) + " " + t;
}

// "Hey Kei" deb chaqirish
function rexHeyCard(h, tg, grid) {
  if (h.heyKei === undefined) return "";
  return `<section class="card"><b>Ismini aytib chaqirish</b>
    ${tg("heyKei", !!h.heyKei, "👂 «Hey Kei»", "Telefonga tegmasdan chaqirasan, o'zi suhbatni boshlaydi.")}
    ${h.heyKei ? `<div class="rexhey"><div class="rexpb"><i id="rexhb" style="width:0%"></i></div><span class="muted small" id="rexhh">«Hey Kei» deb ko'r, chiziq to'lishi kerak.</span></div>
    ${grid("rxh", [["0", "Kam adashsin"], ["1", "O'rtacha"], ["2", "Oson eshitsin"]], String(h.heySez === undefined ? 1 : h.heySez), 3)}
    ${tg("heyDoim", !!h.heyDoim, "Ekran o'chiq paytda ham", "Cho'ntakda ham eshitadi, lekin batareyani ko'proq yeydi.")}
    ${h.heyXato ? `<span class="muted small">⚠ ${esc(h.heyXato)}</span>` : ""}` : ""}
    <span class="muted small">Ovozing faqat telefonning o'zida tekshiriladi, chaqirmaguningcha hech qayerga yuborilmaydi. Yoqiq paytda Android mikrofon belgisini ko'rsatib turadi.</span></section>`;
}
function rexHeyYangila() {
  const b = $("rexhb"); if (!b) return;
  let d = {}; try { d = JSON.parse(NATIVE.heyHolat()); } catch (e) {}
  b.style.width = (d.ball || 0) + "%";
  $("rexhh").textContent = !d.on ? "Hozir eshitmayapti (Kei band yoki o'chiq)." : d.ball >= 50 ? "Eshitdi!" : "«Hey Kei» deb ko'r, chiziq to'lishi kerak.";
}

// "Faqat mening ovozim": Kei begonalarni eshitmaydi
const REX_OV_MATN = ["Salom Kei, bugun ishdan charchab keldim.", "Kechqurun choy ichib, birga dars qilamiz.", "Menga bitta yaxshi musiqa qo'yib ber.", "Ertaga ertalab soat yettida uyg'otib yubor.", "Bir kun Koreyaga borib, Seulni aylanaman."];
let REX_OV = "";
function rexOvozim() { try { return JSON.parse(NATIVE.ovozimHolat()) || {}; } catch (e) { return {}; } }
function rexOvozimCard(tg, grid) {
  if (!NATIVE.ovozimHolat) return "";
  const o = rexOvozim();
  const ich = o.yozyapti ? `${REX_OV === "sinov" ? `<b>Istagan gapingni ayt…</b>` : `<span class="muted small">Shularni odatdagidek ovozda o'qi. Chiziq to'lmasa, boshidan o'qiyver:</span><div class="rexhey">${REX_OV_MATN.map((x) => `<div>${esc(x)}</div>`).join("")}</div>`}
      <div class="rexpb"><i id="rexob" style="width:${o.foiz || 0}%"></i></div><button class="btn ghost" id="rexobk" type="button">Bekor qilish</button>`
    : !o.bor ? `<button class="btn main" id="rexoo" type="button">Ovozimni o'rgat</button>`
    : `${tg("ovozim", !!o.yoniq, "🔐 Faqat mening ovozim", "Boshqalar va televizor gapirsa, eshitmaydi.")}
      ${o.yoniq ? grid("rov", [["0", "Yumshoq"], ["1", "O'rtacha"], ["2", "Qattiq"]], String(o.qattiq), 3) : ""}
      <div class="row2"><button class="btn ghost" id="rexoo" type="button">Qayta o'rgatish</button><button class="btn main" id="rexos" type="button">Sinab ko'r</button></div>`;
  const s = (o.sinov || "").split(" ");
  return `<section class="card" id="rexov"><b>Ovozingni tanisin</b>${o.bor || o.yozyapti ? "" : `<span class="muted small">Yarim daqiqa gapirasan, keyin Kei suhbatda faqat seni eshitadi.</span>`}
    ${ich}
    ${s[1] ? `<span>${s[0] === "ha" ? "✅ Bu sensan" : "🚫 Bu ovoz seniki emas"} <small class="muted">(o'xshashlik ${esc(s[1])}, chegara ${esc(s[2])})</small></span>` : ""}
    ${o.xato && !o.yozyapti ? `<span class="muted small">⚠ ${esc(o.xato)}</span>` : ""}
    <span class="muted small">Ovozing izi faqat telefoningda turadi. Model: WeSpeaker CAM++ (CC BY 4.0).${o.bor ? " Seni eshitmay qolsa, «Yumshoq»ni tanla." : ""}</span>${o.bor && !o.yozyapti ? `<button class="btn ghost" id="rexoch" type="button">Ovozimni unutsin</button>` : ""}</section>`;
}
function rexOvozimBind(tg, grid) {
  const qayta = () => { const el = $("rexov"); if (el) { el.outerHTML = rexOvozimCard(tg, grid); rexOvozimBind(tg, grid); } };
  const bosh = (t) => { REX_OV = t; NATIVE.ovozimYoz(t === "sinov"); setTimeout(qayta, 120); };
  if ($("rexoo")) $("rexoo").onclick = () => (rexH().mik ? bosh("organ") : NATIVE.hamrohRuxsat("mik"));
  if ($("rexos")) $("rexos").onclick = () => bosh("sinov");
  if ($("rexobk")) $("rexobk").onclick = () => { NATIVE.ovozimBekor(); setTimeout(qayta, 300); };
  if ($("rexoch")) $("rexoch").onclick = () => { NATIVE.ovozimOchir(); qayta(); };
  const t = document.querySelector('#rexov [data-rx="ovozim"]');
  if (t) t.onclick = () => { NATIVE.hamrohSozla(JSON.stringify({ ovozim: !rexOvozim().yoniq })); qayta(); };
  document.querySelectorAll("#rexov [data-rov]").forEach((b) => { b.onclick = () => { NATIVE.hamrohSozla(JSON.stringify({ ovozimQat: +b.dataset.rov })); qayta(); }; });
}
function rexOvozimYangila(tg, grid) {
  const b = $("rexob"); if (!b) return;
  const o = rexOvozim();
  if (o.yozyapti) { b.style.width = (o.foiz || 0) + "%"; return; }
  $("rexov").outerHTML = rexOvozimCard(tg, grid); rexOvozimBind(tg, grid);
  if (!o.xato && REX_OV === "organ" && o.bor) lateToast("Ovozingni eslab qoldim ✓");
}

function rexIz() {
  let l = []; try { l = JSON.parse(NATIVE.ekranIz()); } catch (e) {}
  return `<details><summary>Eslab qolganlari (${l.length ? "oxirgi " + l.length : "hozircha bo'sh"})</summary>
    ${l.map((x) => `<div class="rexfakt"><span><small class="muted">${esc(rexVaqtMatn(x.a))}</small><br><b>${esc(x.i)}</b>${x.m ? ` · ${esc(x.m)}` : ""}${x.t ? `<br><small class="muted">${esc(x.t.slice(0, 110))}${x.t.length > 110 ? "…" : ""}</small>` : ""}</span></div>`).join("")}
    ${l.length ? `<button class="btn ghost" id="rexizt" type="button">Hammasini unutsin</button>` : ""}</details>`;
}

// Kei ekranni ko'rishi
function rexEkranCard(h, tg, r) {
  if (h.ekranHolat === undefined) return "";
  const x = h.ekranHolat;
  return `<section class="card"><b>Ekran</b>
    ${x === "eski" ? `<span class="muted small">Buning uchun Android 11 yoki yangirog'i kerak.</span>` : `${tg("ekran", !!h.ekran, "👀 Ekranimni ko'rsin", "Gaplashayotganda nima ochiq turganini ko'radi.")}
    ${h.ekran && x === "xizmat" ? r("ekranx", false, "Yodla qulfi xizmatini yoqish", "Ro'yxatdan «Yodla qulfi»ni top va yoq.") : ""}
    ${h.ekran && x === "qayta" ? r("ekranx", false, "Xizmatni bir marta o'chirib yoqish", "Yangi ruxsat kuchga kirishi uchun: «Yodla qulfi»ni o'chir, keyin qayta yoq.") : ""}
    ${h.ekran && !x ? `<button class="btn ghost" id="rexek" type="button">Sinab ko'rish</button><div id="rexeko" style="display:flex;gap:12px;align-items:center"></div>` : ""}
    ${h.ekran && !x && h.ekranXotira !== undefined ? tg("ekranXotira", !!h.ekranXotira, "🧠 Eslab qolsin", "«5 daqiqa oldin nima qildim?» desang, aytib beradi.") + (h.ekranXotira ? rexIz() : "") : ""}
    ${h.ekran && !x && h.oyin !== undefined ? tg("oyin", !!h.oyin, "🎮 O'yin sherigi", "O'yin paytida ekranga qarab turadi, ahyon-ahyonda maslahat beradi yoki hayajonlanadi.") : ""}
    <span class="muted small">${h.oyin ? "O'yin paytida bir necha daqiqada bitta rasm Google'ga ketadi. " : ""}${h.ekranXotira ? "Suhbat paytida ekran rasmi javob uchun Google'ga yuboriladi. Xotira uchun har 20 soniyada qaraydi: rasmlar 20 daqiqa, yozuvlar 24 soat faqat telefoningda turadi. Oldingi narsani so'rasang, kerakli qismi Google'ga ketadi. Yozishmalarning matni yozilmaydi." : "Rasm faqat suhbat paytida olinadi va javob uchun Google'ga yuboriladi."} Bank ilovalari, SMS va parol yozayotgan payting olinmaydi.</span>`}</section>`;
}

// Kei telefonni boshqarishi: ovozda so'ralganda bosadi, yozadi, suradi
function rexBoshqarCard(h, tg, r) {
  if (h.boshqarHolat === undefined) return "";
  const x = h.boshqarHolat, l = (h.amallar || []).slice().reverse();
  return `<section class="card"><b>Telefon</b>
    ${tg("boshqar", !!h.boshqar, "👆 Telefonimni boshqarsin", "«Telegramni och», «pastga sur», «qidiruvga lofi deb yoz» desang, o'zi qiladi.")}
    ${h.boshqar && x === "xizmat" ? r("ekranx", false, "Yodla qulfi xizmatini yoqish", "Ro'yxatdan «Yodla qulfi»ni top va yoq.") : ""}
    ${h.boshqar && x === "qayta" ? r("ekranx", false, "Xizmatni bir marta o'chirib yoqish", "Yangi ruxsat kuchga kirishi uchun: «Yodla qulfi»ni o'chir, keyin qayta yoq.") : ""}
    ${h.asbobXato ? `<details class="rexd"><summary>⚠ Amallar ulanmadi</summary><span class="muted small" style="white-space:pre-wrap">${esc(h.asbobXato)}</span></details>` : ""}
    ${h.fonda === false ? r("fonda", false, "«Fonda oynalarni ochish» ruxsati", "Busiz Xiaomi musiqa va ilovalarni ochishga qo'ymaydi.") : ""}
    <span class="muted small">Yuborish, o'chirish, sotib olish va qo'ng'iroqdan oldin har safar so'raydi: «ha» deysan yoki ekrandagi «Ha»ni bosasan. Bank, SMS, parol va ruxsat oynalariga tegmaydi, dars va uyqu qulfi paytida ishlamaydi. Boshqarayotganda ekrandagi yozuvlar (kerak bo'lsa rasmi ham) Google'ga yuboriladi. To'xtatish uchun Kei'ni bos.</span>
    ${l.length ? `<details><summary>Oxirgi ishlari</summary>${l.map((a) => `<div class="rexfakt"><span><small class="muted">${esc(rexVaqtMatn(a.at))}</small><br>${/^xato/.test(a.t) ? "⚠️ " : ""}${esc(a.t.replace(/^xato: /, ""))}</span></div>`).join("")}</details>` : ""}</section>`;
}

// birga anime ko'rish: Kei jim qarab turadi, tugagach muhokama qiladi va 3 ta so'z o'rgatadi
function rexAnime(h) {
  if (h.ekranHolat === "eski") return "";
  if (h.anime) return `<div class="rexfakt"><span><b>🍿 Birga ko'ryapmiz</b><br><small class="muted">${h.animeDaq ? `${h.animeDaq} daqiqa ko'rdik.` : "Animeni qo'yishing bilan boshlanadi."} Tugagach o'zi gaplashadi yoki «Tugadi»ni bos.</small></span></div>
    <div class="row2"><button class="btn ghost" id="rexab" type="button">Bekor</button><button class="btn main" id="rexat" type="button">Tugadi</button></div>`;
  if (!h.ekran || h.ekranHolat) return `<span class="muted small">🍿 Birga anime ko'rish uchun Sozlash bo'limida «Ekranimni ko'rsin»ni yoq.</span>`;
  return `<button class="btn ghost" id="rexan" type="button">🍿 Birga anime ko'ramiz</button>
    <span class="muted small">Jim qarab turadi, tugagach muhokama qilasiz va 3 ta so'z o'rgatadi. Rasmlar telefonda turadi, oxirida 12 tagacha rasm Google'ga ketadi.</span>`;
}

// Kei The Spike'da: Gojo o'ynasa qarab o'rganadi, keyin o'zi o'ynaydi
function rexSpike(h) {
  if (!h.spike) return "";
  const u = (NATIVE.oyinchi("usulHolat") || "").split("|"), usul = +u[0] || 0;
  const q = (NATIVE.oyinchi("bilim") || "").split("\n").filter(Boolean), soni = +q[0] || 0;
  const kim = q.slice(1).map((x) => x.split("|")).filter((x) => x.length > 2);
  const bosh = `<div class="rexfakt"><span><b>🏐 The Spike</b><br><small class="muted">${usul ? `Bitta usulingni biladi (${usul} ta bosish): ✓ ${+u[1] || 0}, ✗ ${+u[2] || 0}` : "Hali hech narsa bilmaydi. Bitta usulni o'zing ko'rsat"}</small></span></div>`;
  const oxirgi = h.spikeHisobot ? `<details><summary>Oxirgi o'yini</summary><div class="rexfakt"><span>${esc(h.spikeHisobot)}</span></div></details>` : "";
  const match = `<details><summary>Matchda o'zi o'ynasin (hali xom)</summary>
    ${soni ? `<div class="rexfakt"><span><b>🧠 Kuzatib ${soni} ta harakat yozgan</b>${kim.map((x) => `<br><small class="muted"><b>${esc(x[0])}</b>: ${esc(x[2])}</small>`).join("")}</span></div>` : ""}
    <div class="row2"><button class="btn ghost" id="rexspk" type="button">👁 Kuzatsin</button><button class="btn ghost" id="rexspm" type="button">🎯 Podacha mashqi</button></div>
    <button class="btn ghost" id="rexsp" type="button">🏐 Kei o'ynasin</button></details>`;
  const past = `${match}${oxirgi}<div class="row2"><button class="btn ghost" id="rexspn" type="button">Yozuvni nusxalash</button>${soni || usul ? `<button class="btn ghost" id="rexspu" type="button">O'rganganini o'chirish</button>` : ""}</div>`;
  const asosiy = `<button class="btn main" id="rexspo" type="button">${h.spikeOn && h.spikeRejim === 4 ? "O'yinga o'tish" : usul ? "🎓 Usulni davom ettirish" : "🎓 Kei'ga usul o'rgataman"}</button>`;
  return `${bosh}${asosiy}${h.spikeOn ? `<button class="btn ghost" id="rexspx" type="button">Kei'ni o'yindan chiqarish</button>` : ""}
    <span class="muted small">O'yinda chap tepada tugmalar chiqadi. 1) Usulni bir marta o'zing bajar. 2) ▶ ni bos, Kei takrorlaydi. 3) O'xshasa ✓, o'xshamasa ✗. Videoga olish uchun telefonnikini emas, 🎥 ni bos. 🎓 qaytadan ko'rsatish, bosib tursang Kei chiqadi.</span>${past}`;
}

let REX_TAB = "suhbat";
const REX_TABS = [["suhbat", "💬", "Suhbat"], ["ovoz", "🔊", "Ovoz"], ["qahramon", "🎎", "Qahramon"], ["sozla", "⚙️", "Sozlash"]];
function rexTab(k) { REX_TAB = k; rexView(); window.scrollTo(0, 0); }

function rexView() {
  if (!NATIVE || !NATIVE.hamrohHolat) return lateToast("Rex faqat telefondagi Yodla ilovasida ishlaydi");
  if (!$("rexv") && !REX_ORQA) {
    const onUst = !!document.querySelector(".tab.on[data-t=ustoz]");
    REX_ORQA = onUst ? () => ustozHome() : null;
  }
  const h = rexH(), ism = esc(h.ism || "Rex");
  const tg = (k, ok, t, d) => `<button class="opt rextg ${ok ? "sel" : ""}" data-rx="${k}" type="button"><span>${t}<small>${d}</small></span><i>${ok ? "Yoqiq" : "O'chiq"}</i></button>`;
  const r = (k, ok, t, d) => `<button class="mrow ${ok ? "on" : ""}" data-rx="${k}" type="button"><span class="mchk">${ok ? CHECK : ""}</span><span>${t}${d ? `<br><small class="muted">${d}</small>` : ""}</span></button>`;
  const grid = (attr, list, sel, ust = 2) => `<div class="grid3" style="grid-template-columns:repeat(${ust},minmax(0,1fr))">${list.map(([k, t]) => `<button class="opt ${k === sel ? "sel" : ""}" data-${attr}="${k}" type="button">${t}</button>`).join("")}</div>`;
  const kalitCard = `<section class="card"><b>🔑 Gemini kaliti</b>
      <ol class="urules"><li>Telefonda <b>aistudio.google.com</b> saytini och, Google akkauntingga kir.</li><li><b>Get API key</b> → <b>Create API key</b>, chiqqan kodni nusxa ol.</li><li>Shu yerga qo'y va saqla. Kalit faqat shu telefonda turadi.</li></ol>
      <input class="rexin" id="rexk" type="password" autocomplete="off" placeholder="Kalitni shu yerga qo'y"><button class="btn main" id="rexks" type="button">Saqlash</button></section>`;
  const holat = ["", "🎙 Eshityapti...", "💭 O'ylayapti...", "🔊 Gapiryapti..."][h.holat || 0] || "";
  const jon = h.jonli !== false, usul = h.uzXizmat === "neuron" ? "neuron" : /^gemini/.test(h.uzXizmat) ? "gemini" : h.uzXizmat === "uz" ? "uz" : "";
  // hali berilmagan ruxsatlar (Xiaomi'dagi avto-ishga tushishni telefon aytmaydi, u alohida turadi)
  const RUX = [["mik", h.mik, "Mikrofon", "Sen bilan ovozda gaplashishi uchun."],
    ["ustga", h.ustga, "Boshqa ilovalar ustida ko'rinish", "O'yin va video ustida ham turishi uchun. Ro'yxatdan Yodla'ni topib yoq."],
    ["quloq", h.quloq, "Musiqa va videoni bilish", "Nima eshitayotganingni bilib, shu haqida gaplashishi uchun. Ro'yxatdan Yodla'ni yoq."],
    ["batareya", h.batareya, "Fonda o'chib qolmaslik", "Telefon uni uxlatib qo'ymasligi uchun: «Cheklovsiz» ni tanla."]];
  const kam = RUX.filter((x) => !x[1]);
  const ruxCard = kam.length ? `<section class="card"><b>⚠ Ruxsat kerak</b>${kam.map((x) => r(...x)).join("")}</section>` : "";
  const xatoCard = h.kalit && h.xato ? `<details class="card"><summary><b>⚠ Oxirgi xato</b></summary><span class="muted small" style="white-space:pre-wrap">${esc(h.xato)}</span></details>` : "";
  const B = {
    suhbat: () => `${h.kalit ? "" : kalitCard}
      ${h.kalit && !h.yoniq ? `<button class="btn main" id="rexon" type="button">${ism}ni yoqish</button>` : ""}
      ${h.kalit ? ruxCard : ""}
      ${h.kalit ? `<section class="card"><div class="rexchat" id="rexchat">${rexChat(h)}</div>
        <div class="rexrow"><input class="rexin" id="rext" type="text" placeholder="Yoz yoki 🎙 ni bos..."><button class="btn ghost rexsq" id="rexs" type="button" aria-label="Yuborish">➤</button><button class="btn main rexsq" id="rexg" type="button" aria-label="Gapirish">🎙</button></div>
        ${jon && h.sozlar ? `<button class="btn ghost" id="rexin" type="button">🇬🇧 Inglizcha gaplashamiz</button>` : ""}
        ${jon && h.animeBor ? `<button class="btn ghost" id="rexkd" type="button">📖 Kei bilan dars</button>${rexAnime(h)}` : ""}${jon ? rexSpike(h) : ""}</section>` : ""}
      ${(h.eslatmalar || []).length ? `<details class="card"><summary><b>⏰ Eslatmalar (${h.eslatmalar.length})</b></summary>${h.eslatmalar.map((x, i) => `<div class="rexfakt"><span><small class="muted">${x.har ? "har kuni, " : ""}${esc(rexVaqtMatn(x.at))}</small><br>${esc(x.t)}</span><button class="yg" data-ro="eslatmalar:${i}" type="button" aria-label="O'chirish">✕</button></div>`).join("")}</details>` : ""}
      ${(h.sozlar || []).length ? `<details class="card"><summary><b>📚 Kei o'rgatgan so'zlar (${h.sozlar.length})</b></summary>${h.sozlar.map((x, i) => [x, i]).reverse().map(([x, i]) => `<div class="rexfakt"><span><b>${esc(x.en)}</b> — ${esc(x.uz)}${x.m ? `<br><small class="muted">${esc(x.m)}</small>` : ""}</span><button class="yg" data-ro="keiSoz:${i}" type="button" aria-label="O'chirish">✕</button></div>`).join("")}</details>` : ""}
      ${(h.xatolar || []).length ? `<details class="card"><summary><b>✏️ Inglizcha xatolarim (${h.xatolar.length})</b></summary>${h.xatolar.map((x, i) => [x, i]).reverse().map(([x, i]) => `<div class="rexfakt"><span><s class="muted">${esc(x.x)}</s><br><b>${esc(x.t)}</b></span><button class="yg" data-ro="keiXato:${i}" type="button" aria-label="O'chirish">✕</button></div>`).join("")}</details>` : ""}
      ${(h.kundalik || []).length ? `<details class="card"><summary><b>📔 ${ism} kundaligi</b></summary>${h.kundalik.slice(-6).reverse().map((x) => `<div class="rexfakt"><span><small class="muted">${esc(x.d)}</small><br>${esc(x.t)}</span></div>`).join("")}</details>` : ""}
      ${(h.xotira || []).length ? `<details class="card"><summary><b>🧠 Sen haqingda bilganlari (${h.xotira.length})</b></summary>${h.xotira.map((x, i) => `<div class="rexfakt"><span>${esc(x)}</span><button class="yg" data-ru="${i}" type="button" aria-label="O'chirish">✕</button></div>`).join("")}</details>` : ""}
      <details class="card"><summary><b>❔ Qanday ishlatiladi</b></summary><span class="muted small">${jon ? "Ekrandagi qahramonni bir marta bos va gapir. U gapirayotganda bossang, jim bo'ladi. Jim turganda bossang, suhbat tugaydi." : "Qahramonni bos va gapir. Yana bossang, gaping tugaydi."} Uzoq bossang, shu sahifa ochiladi. Pastga tashlasang, yashirinadi.</span></details>
      ${xatoCard}`,
    ovoz: () => `<section class="card"><b>O'zbekchani qaysi ovoz o'qisin?</b>
        <button class="opt rextg ${usul === "uz" ? "sel" : ""}" data-ru2="uz" type="button"><span>📱 Telefon ovozi<small>Limiti yo'q, toza o'zbekcha.</small></span><i>${usul === "uz" ? "✓" : "Tanlash"}</i></button>
        ${usul === "uz" ? `<div id="rexuzh" style="display:grid;gap:8px">${rexUzHtml(rexUz())}</div>` : ""}
        <button class="opt rextg ${usul === "" ? "sel" : ""}" data-ru2="" type="button"><span>⚡ Jonli ovoz<small>Eng tez va hissiyotli, lekin aksenti bor.</small></span><i>${usul === "" ? "✓" : "Tanlash"}</i></button>
        ${usul === "uz" && rexUz().tayyor || usul === "gemini" ? `<button class="btn ghost" id="rexgs" type="button">▶ Namunani eshitish</button>` : ""}
        ${rexVaqt(h, usul)}
        ${jon ? "" : `<span class="muted small">«Jonli suhbat» o'chiq. Uni Sozlash bo'limida yoqsang, tezroq javob beradi.</span>`}</section>
      ${jon ? `<section class="card"><b>Jonli ovoz turi</b><span class="muted small">${usul === "" ? "Hamma gapini shu ovoz aytadi." : "Inglizcha gaplarni shu ovoz aytadi."}</span>${grid("rj", Object.entries(REX_JONLI), h.jonliOvoz)}</section>` : ""}
      <details class="card"><summary><b>Qo'shimcha</b></summary>
        ${jon ? `<label class="muted small">Jonli suhbat modeli${h.jonliModel ? ` (hozir: ${esc(h.jonliModel)})` : ""}</label>${grid("rm", Object.entries(REX_JMODEL), h.jonliTanlov || "")}` : ""}
        <button class="opt rextg ${usul === "gemini" ? "sel" : ""}" data-ru2="gemini" type="button"><span>Google ovozi<small>Toza, lekin sekinroq va kunlik limiti kichik.</small></span><i>${usul === "gemini" ? "✓" : "Tanlash"}</i></button>
        ${usul === "neuron" ? rexNeuronCard(h) : ""}
        <label class="muted small">Zaxira ovoz (jonli suhbat ishlamaganda)</label>${grid("rv", Object.entries(REX_OVOZ), h.ovozUz)}</details>
      <p class="muted small" style="text-align:center;opacity:.7">Telefon ovozi: Gapiring by Gapi (gapi.uz), an adaptation of Kyutai Pocket TTS, CC BY 4.0.</p>`,
    qahramon: () => `<section class="card">${tg("kei", h.kei !== false, "Anime qahramon", "O'chirsang, o'rnida oddiy pufakcha turadi.")}</section>
      ${h.xarakter ? `<section class="card"><b>Fe'li</b>${grid("rfe", [["shox", "Sho'x va qaysar"], ["mehribon", "Mehribon"]], h.xarakter)}
        <span class="muted small">${h.xarakter === "shox" ? "Hazillashib bahslashadi. Charchagan yoki xafa bo'lsang, to'xtaydi." : "Yumshoq va g'amxo'r, kamroq bahslashadi."}</span></section>` : ""}
      ${rexQahramonCard(h)}
      <p class="muted small" style="text-align:center;opacity:.7">Kei: This content uses sample data owned and copyrighted by Live2D Inc.</p>`,
    sozla: () => `<section class="card"><b>Suhbat</b>
        ${tg("jonli", jon, "Jonli suhbat", "Bosib gaplashasan, u darhol javob beradi.")}
        ${tg("ozi", h.ozi, "O'zi gap boshlasin", "Ertalab salom, dars vaqti va kun davomida.")}
        ${h.ozi ? `${grid("rt", [[45, "Kamroq"], [25, "O'rtacha"], [12, "Ko'proq"]], h.ozTez || 25, 3)}
        ${tg("musiqada", !!h.musiqada, "Musiqa va video paytida ham", "O'chiq bo'lsa, xalaqit bermaydi.")}` : ""}
        ${tg("pufak", h.pufak && !h.yashirin, "Ekranda ko'rinib tursin", "O'chirsang, faqat bildirishnomadagi «Gapirish» qoladi.")}</section>
      ${rexHeyCard(h, tg, grid)}
      ${rexOvozimCard(tg, grid)}
      ${rexEkranCard(h, tg, r)}${rexBoshqarCard(h, tg, r)}
      <section class="card"><b>Ismi</b><div class="rexrow"><input class="rexin" id="rexi" type="text" maxlength="16" value="${ism}"><button class="btn ghost" id="rexis" type="button">Saqlash</button></div></section>
      ${ruxCard}
      <details class="card"><summary><b>${kam.length ? "Boshqa ruxsatlar" : "✓ Ruxsatlar joyida"}</b></summary>
        ${RUX.filter((x) => x[1]).map((x) => r(x[0], true, x[2], "")).join("")}
        ${r("xiaomi", false, "Avto-ishga tushish (Xiaomi)", "Ro'yxatdan Yodla'ni topib yoq, telefon o'chib-yonsa ham qaytadi.")}
        <span class="muted small">Xiaomi'da: Yodla sozlamalari → Boshqa ruxsatlar → «Fonda oynalarni ochish» ham yoqiq bo'lsin.</span></details>
      ${xatoCard}
      <section class="card"><b>Boshqa</b>
        ${h.kalit ? `<button class="btn ghost" id="rexkn" type="button">Gemini kalitini almashtirish</button>` : ""}
        ${(h.tarix || []).length ? `<button class="btn ghost" id="rexclr" type="button">Suhbat tarixini tozalash</button>` : ""}
        ${h.yoniq ? `<button class="btn ghost" id="rexoff" type="button">${ism}ni o'chirish</button>` : `<button class="btn main" id="rexon" type="button">${ism}ni yoqish</button>`}</section>`,
  };
  const ochiq = [...document.querySelectorAll("#rexv ~ details, #rexv ~ * details")].filter((d) => d.open).map((d) => d.querySelector("summary").textContent);
  const sy = $("rexv") ? window.scrollY : 0;
  html(`<div class="bar" id="rexv"><button class="x" id="quit" type="button" aria-label="Orqaga">←</button><h2>${ism}</h2><span class="rexst ${h.yoniq ? "on" : ""}">${h.yoniq ? holat || "Yoningda" : "O'chiq"}</span></div>
    <div class="rextabs" role="tablist">${REX_TABS.map(([k, i, t]) => `<button class="${k === REX_TAB ? "on" : ""}" data-rtab="${k}" type="button" role="tab" aria-selected="${k === REX_TAB}"><span>${i}</span>${t}</button>`).join("")}</div>
    ${B[REX_TAB]()}`);
  $app.querySelectorAll("details").forEach((d) => { if (ochiq.includes(d.querySelector("summary").textContent)) d.open = true; });
  if (sy) window.scrollTo(0, sy);
  on("[data-rtab]", (e) => rexTab(e.currentTarget.dataset.rtab));
  if (REX_TAB === "ovoz" && usul === "uz") { rexUzBind(); every(rexUzYangila, 1000); }
  $("quit").onclick = rexChiq;
  if ($("rexqt")) $("rexqt").onclick = () => NATIVE.hamrohQahramon && NATIVE.hamrohQahramon("tanla");
  if ($("rexqf")) $("rexqf").onclick = () => NATIVE.hamrohRuxsat("fayl");
  if ($("rexqt2")) $("rexqt2").onclick = () => NATIVE.hamrohQahramon && NATIVE.hamrohQahramon("tanla2");
  if ($("rexqk")) $("rexqk").onclick = () => NATIVE.hamrohQahramon && NATIVE.hamrohQahramon("kei");
  if ($("rexqr")) $("rexqr").onclick = () => { NATIVE.hamrohPoz(JSON.stringify(h.modelYol ? REX_POZ_BOSHQA : REX_POZ_KEI)); setTimeout(rexView, 200); };
  let pozT = 0;
  document.querySelectorAll("[data-rp]").forEach((el) => {
    el.oninput = () => {
      const p = rexPoz(h);
      document.querySelectorAll("[data-rp]").forEach((x) => { p[x.dataset.rp] = +x.value; });
      $("rexpv_" + el.dataset.rp).textContent = el.value;
      h.poz = JSON.stringify(p);
      clearTimeout(pozT); pozT = setTimeout(() => NATIVE.hamrohPoz && NATIVE.hamrohPoz(h.poz), 60);
    };
  });
  const chat = $("rexchat");
  if (chat) chat.scrollTop = chat.scrollHeight;
  if ($("rexks")) $("rexks").onclick = () => {
    const k = ($("rexk").value || "").trim();
    if (k.length < 20) return lateToast("Kalit to'liq emasga o'xshaydi");
    NATIVE.hamrohKalit(k); NATIVE.hamrohYoq(true); rexSync();
    lateToast("Saqlandi ✓"); setTimeout(rexView, 500);
  };
  if ($("rexnks")) $("rexnks").onclick = () => {
    const k = ($("rexnk").value || "").trim();
    if (k.length < 12) return lateToast("Kalit to'liq emasga o'xshaydi");
    NATIVE.hamrohSozla(JSON.stringify({ neuronKalit: k, uzXizmat: "neuron" }));
    lateToast("Saqlandi ✓"); setTimeout(rexView, 300);
  };
  if ($("rexnkn")) $("rexnkn").onclick = () => { NATIVE.hamrohSozla(JSON.stringify({ neuronKalit: "" })); rexView(); };
  if ($("rexnv")) { if (REX_NV) window.rexNeuronOvozlar(REX_NV); else if (NATIVE.neuronOvozlar) NATIVE.neuronOvozlar(); }
  if ($("rexkn")) $("rexkn").onclick = () => { NATIVE.hamrohKalit(""); rexView(); };
  if ($("rexon")) $("rexon").onclick = () => { NATIVE.hamrohYoq(true); rexSync(); setTimeout(rexView, 700); };
  if ($("rexoff")) $("rexoff").onclick = () => { NATIVE.hamrohYoq(false); setTimeout(rexView, 300); };
  const yubor = () => {
    const t = ($("rext").value || "").trim();
    if (!t) return;
    if (!h.yoniq) NATIVE.hamrohYoq(true);
    NATIVE.hamrohYoz(t); $("rext").value = "";
    const c = $("rexchat");
    if (c) { c.insertAdjacentHTML("beforeend", `<div class="rexm sen">${esc(t)}</div><div class="rexm u kut">…</div>`); c.scrollTop = c.scrollHeight; }
  };
  if ($("rexs")) $("rexs").onclick = yubor;
  if ($("rext")) $("rext").onkeydown = (e) => { if (e.key === "Enter") yubor(); };
  if ($("rexg")) $("rexg").onclick = () => { if (!h.yoniq) NATIVE.hamrohYoq(true); if (!h.mik) return NATIVE.hamrohRuxsat("mik"); NATIVE.hamrohGapir(); };
  if ($("rexis")) $("rexis").onclick = () => { const v = ($("rexi").value || "").trim(); if (v) { NATIVE.hamrohSozla(JSON.stringify({ ism: v })); lateToast("Ismi: " + v); rexView(); } };
  on("[data-rt]", (e) => { NATIVE.hamrohSozla(JSON.stringify({ ozTez: +e.currentTarget.dataset.rt })); rexView(); });
  on("[data-rm]", (e) => { NATIVE.hamrohSozla(JSON.stringify({ jonliTanlov: e.currentTarget.dataset.rm })); rexView(); });
  on("[data-rj]", (e) => { const v = e.currentTarget.dataset.rj; NATIVE.hamrohSozla(JSON.stringify({ jonliOvoz: v })); if (/^gemini/.test(h.uzXizmat) && NATIVE.ovozSinov) NATIVE.ovozSinov("gemini", v); rexView(); });
  on("[data-ru2]", (e) => { const v = e.currentTarget.dataset.ru2; NATIVE.hamrohSozla(JSON.stringify({ uzXizmat: v })); if (v === "uz" && !rexUz().tayyor) NATIVE.uzOvozYukla(); rexView(); });
  if ($("rexgs")) $("rexgs").onclick = () => { if (!NATIVE.ovozSinov) return; lateToast("Ovoz kelyapti..."); NATIVE.ovozSinov(usul, h.jonliOvoz || ""); };
  on("[data-rv]", (e) => { NATIVE.hamrohSozla(JSON.stringify({ ovozUz: e.currentTarget.dataset.rv })); rexView(); });
  if ($("rexin")) $("rexin").onclick = () => { if (!h.mik) return NATIVE.hamrohRuxsat("mik"); if (!h.yoniq) return lateToast("Avval Kei'ni yoq"); NATIVE.hamrohIngliz(); lateToast("Hozir boshlaymiz..."); };
  if ($("rexkd")) $("rexkd").onclick = () => kdBoshla("navbatdagi");
  if ($("rexsp")) $("rexsp").onclick = () => { const x = NATIVE.oyinchi("boshla"); if (x) lateToast(x.replace(/^xato: /, "")); };
  if ($("rexspo")) $("rexspo").onclick = () => { const x = NATIVE.oyinchi("usul"); if (x) lateToast(x.replace(/^xato: /, "")); };
  if ($("rexspm")) $("rexspm").onclick = () => { const x = NATIVE.oyinchi("mashq"); if (x) lateToast(x.replace(/^xato: /, "")); };
  if ($("rexspk")) $("rexspk").onclick = () => { const x = NATIVE.oyinchi("kuzat"); if (x) lateToast(x.replace(/^xato: /, "")); };
  if ($("rexspn")) $("rexspn").onclick = () => { const x = NATIVE.oyinchi("jurnal"); if (!x) return lateToast("Hali o'yin yozuvi yo'q"); NATIVE.nusxa(x); lateToast("Nusxalandi, Claude'ga tashlasang xatosini topadi"); };
  if ($("rexspu")) $("rexspu").onclick = () => { if (!confirm("Kei o'yindan o'rgangan hamma narsa o'chsinmi?")) return; NATIVE.oyinchi("unut"); lateToast("O'chirildi"); rexView(); };
  if ($("rexspx")) $("rexspx").onclick = () => { NATIVE.oyinchi("toxta"); setTimeout(rexView, 500); };
  if ($("rexan")) $("rexan").onclick = () => { NATIVE.anime("boshla"); lateToast("Animeni qo'y, men ham qarab turaman 🍿"); setTimeout(rexView, 300); };
  if ($("rexat")) $("rexat").onclick = () => { NATIVE.anime("tugat"); lateToast("Hozir gaplashamiz..."); setTimeout(rexView, 600); };
  if ($("rexab")) $("rexab").onclick = () => { NATIVE.anime("bekor"); setTimeout(rexView, 300); };
  on("[data-ro]", (e) => { const [t, i] = e.currentTarget.dataset.ro.split(":"); NATIVE.hamrohOchir(t, +i); rexView(); });
  on("[data-ru]", (e) => { NATIVE.hamrohUnut(+e.currentTarget.dataset.ru); rexView(); });
  on("[data-rx]", (e) => {
    const k = e.currentTarget.dataset.rx;
    if (k === "pufak") { NATIVE.hamrohSozla(JSON.stringify({ pufak: !(h.pufak && !h.yashirin) })); return rexView(); }
    if (k === "ozi") { NATIVE.hamrohSozla(JSON.stringify({ ozi: !h.ozi })); return rexView(); }
    if (k === "jonli") { NATIVE.hamrohSozla(JSON.stringify({ jonli: !(h.jonli !== false) })); return rexView(); }
    if (k === "quloq") { NATIVE.quloqRuxsat && NATIVE.quloqRuxsat(); return; }
    if (k === "batareya" || k === "xiaomi") { NATIVE.ustozRuxsat && NATIVE.ustozRuxsat(k); return; }
    if (k === "musiqada") { NATIVE.hamrohSozla(JSON.stringify({ musiqada: !h.musiqada })); return rexView(); }
    if (k === "ekran") { NATIVE.hamrohSozla(JSON.stringify({ ekran: !h.ekran })); return rexView(); }
    if (k === "heyKei" || k === "heyDoim") { if (k === "heyKei" && !h.heyKei && !h.mik) return NATIVE.hamrohRuxsat("mik"); NATIVE.hamrohSozla(JSON.stringify({ [k]: !h[k] })); return rexView(); }
    if (k === "boshqar") { NATIVE.hamrohSozla(JSON.stringify({ boshqar: !h.boshqar })); return rexView(); }
    if (k === "fonda") { NATIVE.qulfRuxsat && NATIVE.qulfRuxsat("popup"); return; }
    if (k === "oyin") { NATIVE.hamrohSozla(JSON.stringify({ oyin: !h.oyin })); return rexView(); }
    if (k === "ekranXotira") { NATIVE.hamrohSozla(JSON.stringify({ ekranXotira: !h.ekranXotira })); return rexView(); }
    if (k === "ekranx") { NATIVE.qulfRuxsat && NATIVE.qulfRuxsat("xizmat"); return; }
    if (k === "uzx") { NATIVE.hamrohSozla(JSON.stringify({ uzXizmat: h.uzXizmat === "neuron" ? "" : "neuron" })); return rexView(); }
    if (k === "kei") { NATIVE.hamrohSozla(JSON.stringify({ kei: !(h.kei !== false) })); return rexView(); }
    NATIVE.hamrohRuxsat(k);
  });
  on("[data-rfe]", (e) => { NATIVE.hamrohSozla(JSON.stringify({ xarakter: e.currentTarget.dataset.rfe })); rexView(); });
  on("[data-rxh]", (e) => { NATIVE.hamrohSozla(JSON.stringify({ heySez: +e.currentTarget.dataset.rxh })); rexView(); });
  if ($("rexhb")) every(rexHeyYangila, 400);
  if ($("rexov")) { rexOvozimBind(tg, grid); every(() => rexOvozimYangila(tg, grid), 300); }
  if ($("rexizt")) $("rexizt").onclick = () => { NATIVE.ekranIzTozala(); rexView(); lateToast("Hammasi unutildi"); };
  if ($("rexek")) $("rexek").onclick = () => {
    const v = NATIVE.ekranSinov(), el = $("rexeko");
    el.innerHTML = /^data:image\/jpeg;base64,[A-Za-z0-9+/=]+$/.test(v) ? `<img src="${v}" alt="Kei ko'rayotgan ekran" style="width:120px;border-radius:12px;border:2px solid var(--ink)"><span class="muted small">Kei hozir shuni ko'rdi ✓</span>` : `<span class="small" style="color:#d9534f">⚠ ${esc(v)}</span>`;
  };
  if ($("rexclr")) $("rexclr").onclick = () => { if (confirm("Suhbat tarixi va kundalik o'chirilsinmi? (Eslab qolganlari qoladi)")) { NATIVE.hamrohTozala(); rexView(); } };
}

// xizmatdan kelgan yangiliklar: sahifa ochiq bo'lsa suhbat va holat yangilanadi
window.hamrohHodisa = (o) => {
  if (!$("rexv")) return;
  if (o && o.tur === "xato") { lateToast(o.m || "Xato"); }
  const inp = $("rext"), yozilyapti = inp && document.activeElement === inp && inp.value;
  if (yozilyapti) return;
  const ae = document.activeElement;
  if (ae && ae.dataset && ae.dataset.rp) return; // surgich surilyapti
  rexView();
};
window.yodlaSahifa = (s) => { if (s === "rex") rexView(); };

// Rex qaytgandan keyin (ruxsat berib qaytganda) sahifa yangilanadi
{
  const _rexQ2 = window.yodlaQaytdi;
  window.yodlaQaytdi = () => { try { if (_rexQ2) _rexQ2(); } finally { if ($("rexv")) rexView(); } };
}
document.addEventListener("DOMContentLoaded", () => setTimeout(() => {
  try { rexSync(); const s = NATIVE && NATIVE.sahifaKirish ? NATIVE.sahifaKirish() : ""; if (s) window.yodlaSahifa(s); } catch (e) { console.error(e); }
}, 700));

// Kei sahifasi ochiq paytda ekrandagi Kei tepaga chiqib turadi va tugmalarni to'smaydi (Qahramon bo'limida joyini surish mumkin)
let REX_JOY = false;
function rexJoy() {
  const on = !document.hidden && REX_TAB !== "qahramon" && !!$("rexv");
  if (on === REX_JOY || !NATIVE || !NATIVE.hamrohJoy) return;
  REX_JOY = on; NATIVE.hamrohJoy(on);
}
setInterval(rexJoy, 500);
document.addEventListener("visibilitychange", rexJoy);
