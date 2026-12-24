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
  const sub = !h.kalit ? "Bir marta sozlaysan, keyin kun bo'yi yoningda bo'ladi." : h.yoniq ? "Yoningda. Pufakchani bos va gapir." : "Hozir o'chiq.";
  return `<button class="card rexc" id="rexo" type="button"><span class="rexav">${ism.slice(0, 1)}</span><span><b>${ism} — do'sting va ustozing</b><br><small class="muted">${sub}</small></span></button>`;
}
if (typeof qHomeCard === "function") {
  const _rexQ = qHomeCard;
  qHomeCard = function () { return rexCard() + _rexQ.apply(this, arguments); };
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
  return `<section class="card"><b>🇺🇿 Toza o'zbekcha ovoz</b>
    <button class="opt rextg ${on ? "sel" : ""}" data-rx="uzx" type="button"><span>NeuronAI ovozi<small>Kei o'ylaydi, javobini ona tilidek o'zbekcha ovoz o'qiydi. Kulishni ham biladi.</small></span><i>${on ? "Yoqiq" : "O'chiq"}</i></button>
    ${kalit}
    ${h.neuronKalit ? `<label class="muted small">Ovozni bos: tanlanadi va namunasi eshitiladi</label><div class="grid3" id="rexnv" style="grid-template-columns:repeat(2,minmax(0,1fr))"><span class="muted small">Ovozlar yuklanyapti...</span></div>` : ""}
  </section>`;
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
  return `<section class="card"><b>🎎 Qahramon</b>
    <span class="muted small">Hozir: ${h.modelYol ? esc(h.modelYol.split("/").pop().replace(/\.model3\.json$/i, "")) : "Kei"}</span>
    <button class="btn main" id="rexqt" type="button">📁 Fayl menejeridan zip tanlash</button>
    <button class="btn ghost" id="rexqt2" type="button">📂 Boshqa oyna orqali tanlash</button>
    ${h.modelYol ? `<button class="btn ghost" id="rexqk" type="button">Kei'ga qaytish</button>` : ""}
    ${h.qahramonXato === "RUXSAT" ? `<span class="small" style="color:#d9534f">⚠ Telefon bu faylni Yodla'ga bermadi.</span>` : h.qahramonXato ? `<span class="small" style="color:#d9534f;white-space:pre-wrap">⚠ ${esc(h.qahramonXato)}</span>` : ""}
    ${h.faylRuxsat ? "" : `<button class="btn ${h.qahramonXato === "RUXSAT" ? "main" : "ghost"}" id="rexqf" type="button">🔓 Barcha fayllarga ruxsat berish</button><span class="muted small">Ro'yxatda Yodla'ni yoq, keyin qaytib zip'ni qayta tanla.</span>`}
    <span class="muted small">Yoki: <b>Fayllar</b> ilovasida zip'ni uzoq bos → <b>Ulashish</b> → <b>Kei qahramoni</b>.</span>
    <span class="muted small">Booth yoki itch.io'dan yuklagan Live2D zip faylini tanla. Keyin pastdagi surgichlar bilan sozla, o'zgarish darhol ekranda ko'rinadi.</span>
    ${REX_SURG.map(([k, t, a, b, st]) => `<label class="muted small">${t}: <b id="rexpv_${k}">${p[k]}</b></label><input type="range" class="rexsl" data-rp="${k}" min="${a}" max="${b}" step="${st}" value="${p[k]}" style="width:100%">`).join("")}
    <button class="btn ghost" id="rexqr" type="button">Joyini tiklash</button></section>`;
}
function rexView() {
  if (!NATIVE || !NATIVE.hamrohHolat) return lateToast("Rex faqat telefondagi Yodla ilovasida ishlaydi");
  if (!$("rexv") && !REX_ORQA) {
    const onUst = !!document.querySelector(".tab.on[data-t=ustoz]");
    REX_ORQA = onUst ? () => ustozHome() : null;
  }
  const h = rexH(), ism = esc(h.ism || "Rex");
  const tg = (k, ok, t, d) => `<button class="opt rextg ${ok ? "sel" : ""}" data-rx="${k}" type="button"><span>${t}<small>${d}</small></span><i>${ok ? "Yoqiq" : "O'chiq"}</i></button>`;
  const r = (k, ok, t, d) => `<button class="mrow ${ok ? "on" : ""}" data-rx="${k}" type="button"><span class="mchk">${ok ? CHECK : ""}</span><span>${t}${d ? `<br><small class="muted">${d}</small>` : ""}</span></button>`;
  const kalitCard = `<section class="card"><b>🔑 Gemini kaliti</b>
      <ol class="urules"><li>Telefonda <b>aistudio.google.com</b> saytini och, Google akkauntingga kir.</li><li><b>Get API key</b> → <b>Create API key</b>, chiqqan kodni nusxa ol.</li><li>Shu yerga qo'y va saqla. Kalit faqat shu telefonda turadi.</li></ol>
      <input class="rexin" id="rexk" type="password" autocomplete="off" placeholder="Kalitni shu yerga qo'y"><button class="btn main" id="rexks" type="button">Saqlash</button></section>`;
  const holat = ["", "🎙 Eshityapti...", "💭 O'ylayapti...", "🔊 Gapiryapti..."][h.holat || 0] || "";
  html(`<div class="bar" id="rexv"><button class="x" id="quit" type="button" aria-label="Orqaga">←</button><h2>${ism}</h2></div>
    <section class="panel hero rexhero"><div class="rexbig">${ism.slice(0, 1)}</div>
      <div><h2>${ism}</h2><p>${h.yoniq ? (holat || "Yoningda. Pufakcha ekran chetida turadi.") : "O'chiq"}</p></div></section>
    ${h.kalit ? "" : kalitCard}
    ${h.kalit && h.xato ? `<section class="card"><b>⚠ Oxirgi xato</b><span class="muted small" style="white-space:pre-wrap">${esc(h.xato)}</span></section>` : ""}
    ${h.kalit && !h.yoniq ? `<button class="btn main" id="rexon" type="button">${ism}ni yoqish</button>` : ""}
    ${h.kalit ? `<section class="card"><b>Suhbat</b><div class="rexchat" id="rexchat">${rexChat(h)}</div>
      <div class="rexrow"><input class="rexin" id="rext" type="text" placeholder="Yoz yoki 🎙 ni bos..."><button class="btn ghost rexsq" id="rexs" type="button">➤</button><button class="btn main rexsq" id="rexg" type="button">🎙</button></div>
      <small class="muted">${h.jonli !== false ? "Qahramonni bos va gaplash, u darhol javob beradi. U gapirayotganda bossang jim bo'ladi, jim turganda bossang suhbat tugaydi." : "Pufakchani bos: gapir. Yana bossang, gaping tugaydi."} Uzoq bossang, shu sahifa ochiladi. Pastga tashlasang, yashirinadi.</small></section>` : ""}
    <section class="card"><b>Ruxsatlar</b>
      ${r("mik", h.mik, "1. Mikrofon", "Sen bilan ovozda gaplashishi uchun.")}
      ${r("ustga", h.ustga, "2. Boshqa ilovalar ustida ko'rinish", "Pufakcha o'yin va video ustida ham turishi uchun. Ro'yxatdan Yodla'ni topib yoq.")}
      ${r("quloq", h.quloq, "3. Musiqa va videoni bilish", "Nima eshitayotganingni bilib, shu haqida gaplashishi uchun. Ro'yxatdan Yodla'ni yoq.")}
      ${r("batareya", h.batareya, "4. Fonda o'chib qolmaslik", "Telefon Kei'ni uxlatib qo'ymasligi uchun: «Cheklovsiz» ni tanla.")}
      ${r("xiaomi", false, "5. Avto-ishga tushish (Xiaomi)", "Ro'yxatdan Yodla'ni topib yoq, telefon o'chib-yonsa ham Kei qaytadi.")}
      ${h.xiaomi === false ? "" : `<span class="muted small">Xiaomi'da: Yodla sozlamalari → Boshqa ruxsatlar → «Fonda oynalarni ochish» ham yoqiq bo'lsin.</span>`}</section>
    <section class="card"><b>Sozlamalar</b>
      <label class="muted small">Ismi</label><div class="rexrow"><input class="rexin" id="rexi" type="text" maxlength="16" value="${ism}"><button class="btn ghost" id="rexis" type="button">Saqlash</button></div>
      <label class="muted small">O'zbekcha ovozi (inglizchasi: Andrew)</label>
      <div class="grid3" style="grid-template-columns:repeat(2,minmax(0,1fr))">${Object.keys(REX_OVOZ).map((k) => `<button class="opt ${k === h.ovozUz ? "sel" : ""}" data-rv="${k}" type="button">${REX_OVOZ[k]}</button>`).join("")}</div>
      ${tg("pufak", h.pufak && !h.yashirin, "Ekrandagi pufakcha", "O'chirsang, faqat bildirishnomadagi «Gapirish» qoladi.")}
      ${tg("ozi", h.ozi, "O'zi gap boshlasin", "Ertalab salom, dars vaqti, uzoq o'yin va kechki suhbat.")}
      ${h.ozi ? `<label class="muted small">Qanchalik tez-tez o'zi gap qo'shsin</label><div class="grid3">${[[45, "Kamroq"], [25, "O'rtacha"], [12, "Ko'proq"]].map(([v, t]) => `<button class="opt ${v === (h.ozTez || 25) ? "sel" : ""}" data-rt="${v}" type="button">${t}</button>`).join("")}</div>
      ${tg("musiqada", !!h.musiqada, "Musiqa va video paytida ham", "O'chiq bo'lsa, qo'shiq yoki video o'ynayotganda o'zi gap boshlamaydi.")}` : ""}
      ${tg("jonli", h.jonli !== false, "Jonli suhbat", "Tez javob va tabiiy, his-tuyg'uli ovoz. Bosib gaplashasan, u ham darhol javob beradi.")}
      ${h.jonli !== false ? `<label class="muted small">Jonli ovozi</label><div class="grid3" style="grid-template-columns:repeat(2,minmax(0,1fr))">${Object.keys(REX_JONLI).map((k) => `<button class="opt ${k === h.jonliOvoz ? "sel" : ""}" data-rj="${k}" type="button">${REX_JONLI[k]}</button>`).join("")}</div>
      <label class="muted small">O'zbekcha talaffuzi</label><div class="grid3">${[["", "⚡ Eng tez"], ["gemini-lite", "🇺🇿 Aniq, yengil"], ["gemini", "🇺🇿 Aniq"]].map(([k, t]) => `<button class="opt ${k === (/^gemini/.test(h.uzXizmat) ? h.uzXizmat : "") ? "sel" : ""}" data-ru2="${k}" type="button">${t}</button>`).join("")}</div>
      <button class="btn ghost" id="rexgs" type="button">▶ Aniq ovozni eshitib ko'rish</button>
      <span class="muted small">Aniq ovozlar bepul, lekin kunlik chegarasi bor. Tugasa, o'zi eng tez ovozga qaytadi.${/^gemini/.test(h.uzXizmat) && h.ovozMs ? ` Oxirgi javobda ovoz ${(h.ovozMs / 1000).toFixed(1)} soniyada chiqdi.` : ""}</span>
      <label class="muted small">Ovoz modeli${h.jonliModel ? ` (hozir: ${esc(h.jonliModel)})` : ""}</label><div class="grid3" style="grid-template-columns:repeat(2,minmax(0,1fr))">${Object.keys(REX_JMODEL).map((k) => `<button class="opt ${k === (h.jonliTanlov || "") ? "sel" : ""}" data-rm="${k}" type="button">${REX_JMODEL[k]}</button>`).join("")}</div>` : ""}
      ${tg("kei", h.kei !== false, "Kei qizcha", "Pufakcha o'rniga ekran burchagidagi anime qizcha.")}
      ${h.kalit ? `<button class="btn ghost" id="rexkn" type="button">Kalitni almashtirish</button>` : ""}
      ${h.yoniq ? `<button class="btn ghost" id="rexoff" type="button">${ism}ni o'chirish</button>` : ""}</section>
    ${rexNeuronCard(h)}
    ${rexQahramonCard(h)}
    ${(h.xotira || []).length ? `<section class="card"><b>Sen haqingda eslab qolganlari</b>${h.xotira.map((x, i) => `<div class="rexfakt"><span>${esc(x)}</span><button class="yg" data-ru="${i}" type="button">✕</button></div>`).join("")}</section>` : ""}
    ${(h.kundalik || []).length ? `<section class="card"><b>📔 ${ism} kundaligi</b>${h.kundalik.slice(-6).reverse().map((x) => `<div class="rexfakt"><span><small class="muted">${esc(x.d)}</small><br>${esc(x.t)}</span></div>`).join("")}</section>` : ""}
    ${(h.tarix || []).length ? `<button class="btn ghost" id="rexclr" type="button">Suhbat tarixini tozalash</button>` : ""}
    <p class="muted small" style="text-align:center;opacity:.7">Kei: This content uses sample data owned and copyrighted by Live2D Inc.</p>
  `);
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
  on("[data-rj]", (e) => { const v = e.currentTarget.dataset.rj; NATIVE.hamrohSozla(JSON.stringify({ jonliOvoz: v })); if (/^gemini/.test(h.uzXizmat) && NATIVE.geminiSinov) NATIVE.geminiSinov(v); rexView(); });
  on("[data-ru2]", (e) => { NATIVE.hamrohSozla(JSON.stringify({ uzXizmat: e.currentTarget.dataset.ru2 })); rexView(); });
  if ($("rexgs")) $("rexgs").onclick = () => { if (!NATIVE.geminiSinov) return; lateToast("Ovoz kelyapti..."); NATIVE.geminiSinov(h.jonliOvoz || ""); };
  on("[data-rv]", (e) => { NATIVE.hamrohSozla(JSON.stringify({ ovozUz: e.currentTarget.dataset.rv })); rexView(); });
  on("[data-ru]", (e) => { NATIVE.hamrohUnut(+e.currentTarget.dataset.ru); rexView(); });
  on("[data-rx]", (e) => {
    const k = e.currentTarget.dataset.rx;
    if (k === "pufak") { NATIVE.hamrohSozla(JSON.stringify({ pufak: !(h.pufak && !h.yashirin) })); return rexView(); }
    if (k === "ozi") { NATIVE.hamrohSozla(JSON.stringify({ ozi: !h.ozi })); return rexView(); }
    if (k === "jonli") { NATIVE.hamrohSozla(JSON.stringify({ jonli: !(h.jonli !== false) })); return rexView(); }
    if (k === "quloq") { NATIVE.quloqRuxsat && NATIVE.quloqRuxsat(); return; }
    if (k === "batareya" || k === "xiaomi") { NATIVE.ustozRuxsat && NATIVE.ustozRuxsat(k); return; }
    if (k === "musiqada") { NATIVE.hamrohSozla(JSON.stringify({ musiqada: !h.musiqada })); return rexView(); }
    if (k === "uzx") { NATIVE.hamrohSozla(JSON.stringify({ uzXizmat: h.uzXizmat === "neuron" ? "" : "neuron" })); return rexView(); }
    if (k === "kei") { NATIVE.hamrohSozla(JSON.stringify({ kei: !(h.kei !== false) })); return rexView(); }
    NATIVE.hamrohRuxsat(k);
  });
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
  try { rexSync(); const s = NATIVE && NATIVE.sahifaKirish ? NATIVE.sahifaKirish() : ""; if (s === "rex") rexView(); } catch (e) { console.error(e); }
}, 700));
