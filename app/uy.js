"use strict";
const $ = (i) => document.getElementById(i), esc = (s) => String(s == null ? "" : s).replace(/[&<>"]/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;" }[c]));
const J = (f, d) => { try { return JSON.parse(f()); } catch (e) { return d; } };
const J2 = (f, d) => { try { return f() || d; } catch (e) { return d; } };
const H = () => J(() => Kei.holat(), {});
const OQ = '<svg class="oq" viewBox="0 0 24 24"><path d="M9 5l7 7-7 7"/></svg>', X = '<svg viewBox="0 0 24 24"><path d="M6 6l12 12M18 6L6 18"/></svg>';
let h = H(), ochiq = [], soat = 0;

function ayt(t) { const x = $("xabar"); x.textContent = t; x.classList.add("on"); clearTimeout(ayt.t); ayt.t = setTimeout(() => x.classList.remove("on"), 3200); }

// ---------- osmon: tashqaridagi vaqtga qarab ----------
function osmon() {
  const z = !!h.zulmat, s = new Date().getHours(), v = z ? "zulmat" : s < 5 || s >= 21 ? "tun" : s < 10 ? "tong" : s < 17 ? "kun" : "shom";
  if (document.body.dataset.v === v) return;
  document.body.dataset.v = v;
  const c = getComputedStyle(document.body);
  Kei.ranglar(c.getPropertyValue("--t1").trim(), c.getPropertyValue("--t2").trim(), v === "tun" || z);
}

// ---------- Kei'ning o'zi ----------
const F = $("kei");
function keiChiz() {
  $("sahna").classList.remove("bor");
  const q = new URLSearchParams({ uy: "1" });
  if (h.modelYol) q.set("m", "/qahramon/" + h.modelYol);
  if (h.uyPoz) q.set("poz", h.uyPoz);
  F.src = h.zulmat ? "kei/dumaloq.html" : "kei/kei.html?" + q;
  clearInterval(keiChiz.t);
  let n = 0;
  keiChiz.t = setInterval(() => {
    const k = F.contentWindow && F.contentWindow.KEI_OK;
    if (k === 1) { $("sahna").classList.add("bor"); keiHolat(); }
    if (k === 1 || k === -1 || ++n > 600) clearInterval(keiChiz.t);
    if (k === -1) ayt("Kei chizilmadi. Sozlamadan «Asl Kei»ga qaytarib ko'r.");
  }, 200);
}
window.keiga = (kod) => { try { F.contentWindow.eval(kod); } catch (e) {} };
// kutubxona hali yuklanayotganda kelgan holat yo'qolmaydi: tayyor bo'lgach keiHolat() o'zi qayta aytadi
const NOMI = ["tinch", "tingla", "oyla", "gapir"];
function keiHolat() { keiga(`kei.holat('${NOMI[h.holat || 0]}')`); }

function holatChiz() {
  document.body.dataset.h = h.holat || 0;
  $("ism").textContent = h.ism || "Kei";
  $("holat").textContent = !h.yoniq ? "Uxlab yotibdi" : ["", "Eshityapman", "O'ylayapman", "Gapiryapman"][h.holat || 0];
}
window.hodisa = (o) => {
  h.holat = o.holat;
  holatChiz();
  if (o.tur === "gap") { if (h.zulmat && h.holat !== 3 && o.m) ayt(o.m); gap("", o.m); }
  if (o.tur === "javob") { const m = J(() => o.m, {}); gap(m.sen, m.u); if (ochiq.at(-1) === "suhbat") chiz(); }
  if (o.tur === "xato" && o.m) ayt(o.m);
};
let senGap = "";
function gap(sen, u) {
  if (sen) senGap = sen;
  $("gap").innerHTML = u ? (sen ? `<small>${esc(sen)}</small>` : "") + esc(u) : sen ? `<small>${esc(sen)}</small>` : "";
  $("gap").scrollTop = 1e6;
  clearTimeout(gap.t);
  if (u) gap.t = setTimeout(() => { if (!h.holat) $("gap").innerHTML = ""; }, 25000);
}

function gapir() {
  if (!h.kalit) return tanish();
  if (!h.rux.mik) return ruxsatSora("mik");
  if (!h.yoniq) { Kei.yoq(true); h.yoniq = true; }
  keiga("kei.tegdi()");
  if (h.holat === 3) Kei.jim(); else Kei.gapir();
}
$("mik").onclick = gapir;
// Zulmatda ekranda faqat dumaloq: o'rtasi bosilsa gaplashadi, boshqa joyi bosilsa tugmalar birozga chiqadi
$("tana").onclick = (e) => {
  if (!h.zulmat || !e.clientY) return gapir();
  if (Math.abs(e.clientY / innerHeight - .5) < .2) return gapir();
  if (document.body.dataset.k) tugmaYop(); else tugmaOch();
};
function tugmaYop() { clearTimeout(tugmaOch.t); delete document.body.dataset.k; $("yoz").hidden = true; }
function tugmaOch() { document.body.dataset.k = 1; clearTimeout(tugmaOch.t); tugmaOch.t = setTimeout(() => $("yoz").hidden && !ochiq.length ? tugmaYop() : tugmaOch(), 6000); }
window.rejim = () => {
  h = H(); osmon(); keiChiz(); $("gap").innerHTML = "";
  if (!h.zulmat) return tugmaYop();
  tugmaOch();
  if (!localStorage.zulmatKo && h.tanishdi) { localStorage.zulmatKo = 1; ayt("O'rtasini bossang, gaplashadi. Chetini bossang, tugmalar chiqadi."); }
};
$("klav").onclick = () => { const y = $("yoz"); y.hidden = !y.hidden; if (!y.hidden) $("matn").focus(); };
$("yoz").onsubmit = (e) => {
  e.preventDefault();
  const m = $("matn").value.trim();
  if (!m) return;
  if (!h.kalit) return tanish();
  $("matn").value = ""; gap(m, ""); Kei.yoz(m);
};

// ---------- varaqlar ----------
const vaqt = (at) => { const d = new Date(at); return String(d.getHours()).padStart(2, "0") + ":" + String(d.getMinutes()).padStart(2, "0"); };
const kun = (at) => { const d = new Date(at).toDateString(); return d === new Date().toDateString() ? "Bugun" : d === new Date(Date.now() - 864e5).toDateString() ? "Kecha" : d === new Date(Date.now() + 864e5).toDateString() ? "Ertaga" : new Date(at).getDate() + "." + String(new Date(at).getMonth() + 1).padStart(2, "0"); };
const qator = (a, nom, izoh, ong = OQ) => `<button class="qator" data-a="${esc(a)}"><span><b>${esc(nom)}</b>${izoh ? `<small>${esc(izoh)}</small>` : ""}</span>${ong}</button>`;
const kalitcha = (a, on, nom, izoh, kerak) => `<button class="qator" role="switch" aria-checked="${!!on}" data-a="${esc(a)}"><span><b>${esc(nom)}</b><small>${esc(izoh)}</small>${kerak ? `<span class="kerak">${esc(kerak)}</span>` : ""}</span><i class="kalit"></i></button>`;
const tanla = (k, hozir, l) => `<div class="tanla">${l.map(([v, n]) => `<button data-a="soz:${k}:${esc(v)}" aria-pressed="${String(v) === String(hozir)}">${esc(n)}</button>`).join("")}</div>`;
const quti = (...x) => `<div class="quti">${x.filter(Boolean).join("")}</div>`;
const olib = (a, matn, tepa) => `<div class="qator"><span>${tepa ? `<small>${esc(tepa)}</small>` : ""}${esc(matn)}</span><button class="x" data-a="${a}" aria-label="O'chirish">${X}</button></div>`;
const JONLI = { Leda: "Leda, yosh", Aoede: "Aoede, yengil", Zephyr: "Zephyr, yorqin", Sulafat: "Sulafat, iliq", Achernar: "Achernar, mayin", Kore: "Kore, qat'iy" };
const OQI = ["Salom Kei, bugun ishdan charchab keldim.", "Kechqurun choy ichib, birga dars qilamiz.", "Menga bitta yaxshi musiqa qo'yib ber.", "Ertaga ertalab soat yettida uyg'otib yubor.", "Bir kun Koreyaga borib, Seulni aylanaman."];
let ovTur = "";

const V = {
  menyu: ["Kei", () => quti(qator("ingliz", "Inglizcha gaplashamiz", "Kei inglizchaga o'tadi, xatoingni yumshoq tuzatadi"),
      h.anime ? qator("anime:tugat", "Ko'rib bo'ldik", `${h.animeDaq} daqiqadan beri birga ko'ryapsiz. Bossang, gaplashasiz`) : qator("anime:boshla", "Birga anime ko'ramiz", "Jim qarab turadi, tugagach muhokama qilasiz"))
    + quti(qator("och:imkon", "Imkoniyatlari", "Nimalarni qila olishi"), qator("och:ovoz", "Ovozi", h.uzXizmat === "uz" ? "Telefon ovozi" : "Jonli ovoz"),
      qator("och:ovozim", "Mening ovozim", "Faqat seni eshitishi uchun"), qator("och:xotira", "Xotirasi", `Sen haqingda ${(h.xotira || []).length} ta narsa biladi`),
      qator("och:saqlangan", "Saqlanganlar", h.tg ? "O'z botingga tushadi" : "Telegramdagi «Saqlangan xabarlar»ga tushadi"),
      qator("och:korinish", "Ko'rinishi va fe'li", h.zulmat ? "Zulmat: " + ["Jarvis", "Ultron"][h.zulTur | 0] : h.xarakter === "shox" ? "Sho'x va qaysar" : "Mehribon"), qator("och:yordam", "Kalit va yordam"))
    + quti(kalitcha("yoq", h.yoniq, "Kei uyg'oq", "O'chirsang, uxlaydi: gapirmaydi va eshitmaydi"))],

  suhbat: ["Suhbatimiz", () => {
    let k = "", s = "";
    for (const x of h.tarix || []) { const b = kun(x.at); if (b !== k) s += `<div class="kun">${k = b}</div>`; s += `<div class="${x.r === "u" ? "sen" : "u"}">${esc(x.t)}</div>`; }
    return s || `<p class="izoh">Hali gaplashmadingiz.</p>`;
  }],

  imkon: ["Imkoniyatlari", () => quti(...(h.imkon || []).map((x) => {
      const kerak = x.on && x.kerak && x.kerak !== "eski" ? "Ruxsat kerak, bos" : "";
      let s = kalitcha("imkon:" + x.k, x.on, x.nom, x.izoh, kerak);
      if (x.on && !kerak) {
        if (x.k === "ozi") s += `<div class="ichki">${tanla("ozTez", h.ozTez, [[45, "Kamroq"], [25, "O'rtacha"], [12, "Ko'proq"]])}</div>`;
        if (x.k === "heyKei") s += `<div class="ichki"><div class="yol"><i id="heyb"></i></div><small id="heyt">«Hey Kei» deb ko'r, chiziq to'lishi kerak.</small>${tanla("heySez", h.heySez, [[0, "Kam adashsin"], [1, "O'rtacha"], [2, "Oson eshitsin"]])}${tanla("heyDoim", h.heyDoim ? 1 : 0, [[0, "Ekran yoniqda"], [1, "Doim"]])}${h.heyXato ? `<small>${esc(h.heyXato)}</small>` : ""}</div>`;
        if (x.k === "ekran") s += `<div class="ichki"><button class="oddiy" data-a="sinov">Nimani ko'rishini ko'rish</button><div id="ek"></div></div>`;
        if (x.k === "ekranXotira") s += qator("och:iz", "Eslab qolganlari");
      }
      return s;
    })) + `<p class="izoh">Bularni ovozda ham so'rasa bo'ladi: «ekranimni ko'r», «kamroq gapir».</p>`],

  iz: ["Ekranda eslab qolganlari", () => {
    const l = J(() => Kei.iz(), []);
    return l.length ? quti(...l.map((x) => `<div class="qator"><span><small>${kun(x.a)}, ${vaqt(x.a)}</small><b>${esc(x.i)}</b>${x.m ? esc(x.m) : ""}</span></div>`)) + `<button class="oddiy" data-a="izt">Hammasini unutsin</button>` : `<p class="izoh">Hozircha bo'sh.</p>`;
  }],

  ovoz: ["Ovozi", () => {
    const u = J(() => Kei.uzOvozHolat(), {}), uz = h.uzXizmat === "uz";
    return quti(qator("soz:uzXizmat:uz", "Telefon ovozi", "Toza o'zbekcha, limiti yo'q", uz ? `<span class="kerak" style="flex:none">Tanlangan</span>` : ""),
        uz && !u.tayyor ? `<div class="ichki" id="uzy">${uzYukla(u)}</div>` : "",
        qator("soz:uzXizmat:", "Jonli ovoz", "Eng tez va hissiyotli, lekin aksenti bor", !h.uzXizmat ? `<span class="kerak" style="flex:none">Tanlangan</span>` : ""))
      + (uz && u.tayyor ? `<button class="oddiy" data-a="namuna">Namunani eshitish</button>` : "")
      + (h.zulmat ? `<p class="izoh">Zulmat rejimida erkak ovozi gapiradi. Jarvis yoki Ultronni «Ko'rinishi va fe'li»dan tanlaysan.</p>` : quti(`<div class="ichki"><b>Jonli ovoz turi</b><small>${uz ? "Inglizcha gaplarni shu ovoz aytadi." : "Hamma gapini shu ovoz aytadi."}</small>${tanla("jonliOvoz", h.jonliOvoz, Object.entries(JONLI))}</div>`))
      + `<p class="izoh">Telefon ovozi: Gapiring by Gapi (gapi.uz), an adaptation of Kyutai Pocket TTS, CC BY 4.0. Jarvis va Ultron ovozi: OpenVoice V2 (MyShell, MIT).</p>`;
  }],

  ovozim: ["Mening ovozim", () => {
    const o = J(() => Kei.ovozimHolat(), {}), s = (o.sinov || "").split(" ");
    return quti(`<div class="ichki">${o.yozyapti
        ? (ovTur === "sinov" ? "<b>Istagan gapingni ayt</b>" : `<b>Shularni odatdagidek ovozda o'qi</b>${OQI.map((x) => `<div>${esc(x)}</div>`).join("")}<small>Chiziq to'lmasa, boshidan o'qiyver.</small>`) + `<div class="yol"><i id="ovb" style="width:${o.foiz || 0}%"></i></div><button class="oddiy" data-a="ov:bekor">Bekor qilish</button>`
        : !o.bor ? `<b>Kei ovozingni eslab qolsin</b><small>Yarim daqiqa gapirasan. Keyin boshqalar va televizor gapirsa, e'tibor bermaydi.</small><button class="asosiy" data-a="ov:organ">Boshlash</button>`
        : `<b>Ovozingni taniydi</b>${s[1] ? `<div>${s[0] === "ha" ? "Bu sensan" : "Bu ovoz seniki emas"} <small>(o'xshashlik ${esc(s[1])}, chegara ${esc(s[2])})</small></div>` : ""}<button class="asosiy" data-a="ov:sinov">Sinab ko'rish</button><button class="oddiy" data-a="ov:organ">Qayta o'rgatish</button>`}
        ${o.xato && !o.yozyapti ? `<small>${esc(o.xato)}</small>` : ""}</div>`,
        o.bor && !o.yozyapti ? kalitcha("imkon:ovozim", o.yoniq, "Faqat meni eshitsin", "Suhbat paytida boshqa ovozlarni o'tkazmaydi") : "",
        o.bor && o.yoniq && !o.yozyapti ? `<div class="ichki">${tanla("ovozimQat", o.qattiq, [[0, "Yumshoq"], [1, "O'rtacha"], [2, "Qattiq"]])}<small>Seni eshitmay qolsa, «Yumshoq»ni tanla.</small></div>` : "")
      + (o.bor && !o.yozyapti ? `<button class="oddiy" data-a="ov:ochir">Ovozimni unutsin</button>` : "")
      + `<p class="izoh">Ovozing izi faqat telefoningda turadi. Model: WeSpeaker CAM++ (CC BY 4.0).</p>`;
  }],

  xotira: ["Xotirasi", () => {
    const f = h.xotira || [], e = h.eslatmalar || [], k = (h.kundalik || []).slice(-6).reverse(), z = h.sozlar || [];
    return (e.length ? `<b class="izoh">Eslatmalar</b>` + quti(...e.map((x, i) => olib("och2:eslatmalar:" + i, x.m || x.matn || x.t, x.at ? kun(x.at) + ", " + vaqt(x.at) : ""))) : "")
      + `<b class="izoh">Sen haqingda</b>` + (f.length ? quti(...f.map((x, i) => olib("unut:" + i, x))) : `<p class="izoh">Hali hech narsa bilmaydi. Gaplashsang, o'zi eslab qoladi.</p>`)
      + (k.length ? `<b class="izoh">Kundaligi</b>` + quti(...k.map((x) => `<div class="qator"><span><small>${esc(x.d)}</small>${esc(x.t)}</span></div>`)) : "")
      + (z.length ? `<b class="izoh">Inglizcha so'zlar</b>` + quti(...z.map((x, i) => olib("och2:keiSoz:" + i, [x.en || x.s, x.uz || x.t].filter(Boolean).join(": ")))) : "")
      + ((h.xatolar || []).length ? `<b class="izoh">Inglizcha xatolarim</b>` + quti(...h.xatolar.map((x, i) => olib("och2:keiXato:" + i, x.t, x.x))) : "")
      + `<button class="oddiy" data-a="tarixt">Suhbatlarni o'chirish</button>`;
  }],

  korinish: ["Ko'rinishi va fe'li", () => {
    const p = Object.assign(h.modelYol ? { s: 1, x: .5, y: .5 } : { s: 1.35, x: .5, y: .44 }, J(() => h.uyPoz || "{}", {}));
    return quti(`<div class="ichki"><b>Ekranda</b>${tanla("zulmat", h.zulmat ? 1 : 0, [[1, "Zulmat"], [0, "Kei"]])}<small>${h.zulmat ? "Qorong'ida ovozga qarab to'lqinlanadigan dumaloq." : "Kei'ning o'zi."}</small></div>`,
        h.zulmat ? `<div class="ichki"><b>Ovozi</b>${tanla("zulTur", h.zulTur, [[0, "Jarvis"], [1, "Ultron"]])}<button class="oddiy" data-a="zulnam">Eshitib ko'rish</button><div id="tusy">${tusYukla(J(() => Kei.tusHolat(), {}))}</div></div><div class="ichki"><b>Fikrlashi</b>${tanla("fikr", h.fikr, [[1, "Aqlliroq"], [0, "Tezroq"]])}<small>${h.fikr ? h.fikrBor ? "O'ylab javob beradi. Qiyin savolda biroz kutasan." : "Aqlli miyasi hozir ulanmadi, oddiysi javob beryapti. O'zi yana urinib ko'radi." : "Darrov javob beradi. Qiyin savolni o'zi kuchliroq miyaga beradi."}</small></div>` : "")
      + (h.zulmat ? "" : quti(`<div class="ichki"><b>Fe'li</b>${tanla("xarakter", h.xarakter, [["shox", "Sho'x va qaysar"], ["mehribon", "Mehribon"]])}</div>`))
      + (h.zulmat ? "" : quti(`<div class="ichki"><b>Joylashuvi</b>${[["s", "Kattaligi", .4, 4], ["y", "Balandligi", 0, 1.2], ["x", "Chap yoki o'ng", 0, 1]].map(([k, n, a, b]) => `<label class="sur">${n}<input type="range" data-poz="${k}" min="${a}" max="${b}" step="0.01" value="${p[k]}"></label>`).join("")}<button class="oddiy" data-a="pozq">Asliga qaytarish</button></div>`)
      + quti(qator("qahramon:tanla", "Boshqa qahramon o'rnatish", "Live2D zip faylini tanla"), h.modelYol ? qator("qahramon:kei", "Asl Kei'ga qaytish") : ""))
      + (h.qahramonXato ? quti(`<div class="ichki"><b>O'rnatilmadi</b><small>${esc(h.qahramonXato === "RUXSAT" ? "Telefon faylni bermadi. Boshqa oyna orqali tanlab ko'r yoki fayllarga ruxsat ber." : h.qahramonXato)}</small><button class="oddiy" data-a="qahramon:tanla2">Boshqa oyna orqali tanlash</button><button class="oddiy" data-a="rux:fayl">Fayllarga ruxsat berish</button></div>`) : "")
      + `<p class="izoh">Kei: This content uses sample data owned and copyrighted by Live2D Inc.</p>`;
  }],

  saqlangan: ["Saqlanganlar", () => {
    const t = J2(() => Kei.tgHolat(), ""), l = (h.saqlangan || []).map((x, i) => [x, i]).reverse();
    return (h.tg ? quti(`<div class="ichki"><b>Telegram ulangan</b><small>«Shuni saqla» desang, Telegram ochilmasdan o'z botingga tushadi.</small><button class="oddiy" data-a="tg:och">Botni ochish</button><button class="oddiy" data-a="tg:uz">Uzish</button></div>`)
      : t.startsWith("kut:") ? quti(`<div class="ichki"><b>Botda «Start» ni bos</b><small>Telegramda @${esc(t.slice(4))} ochildi. «Start» ni bosib, shu yerga qayt.</small></div>`)
      : quti(`<div class="ichki"><b>Yana ham tezroq bo'lsin desang</b><small>Hozir ham ishlaydi: Telegram bir lahza ochilib yopiladi. O'z botingni ulasang, umuman ochilmaydi. Shart emas.<br>1. BotFather'ni ochib, /newbot deb yoz.<br>2. Botga istagan nomingni ber, keyin «bot» bilan tugaydigan manzil yoz.<br>3. U yuborgan uzun kalitni nusxalab, shu yerga qo'y. Uni hech kimga yuborma.</small><button class="oddiy" data-a="tg:father">BotFather'ni ochish</button><input class="kir" id="tgk" type="password" autocomplete="off" placeholder="Bot kalitini shu yerga qo'y"><button class="asosiy" data-a="tg:ula">${t === "tekshiryapman" ? "Tekshiryapman..." : "Ulash"}</button>${t.startsWith("xato: ") ? `<small class="kerak">${esc(t.slice(6))}</small>` : ""}</div>`))
      + (l.length ? quti(...l.map(([x, i]) => qator("tg:h:" + i, x.t.split("\n")[0].slice(0, 80), kun(x.at) + " " + vaqt(x.at) + (x.tg ? ", Telegramda" : ", faqat telefonda")))) : `<p class="izoh">Hali hech narsa saqlanmagan. Instagramda video ko'rayotganda «shuni saqla» de.</p>`);
  }],

  yordam: ["Kalit va yordam", () => {
    const x = [["Oxirgi xato", h.xato], ["Jonli suhbat ulanmadi", h.jonliXato], ["Amallar ulanmadi", h.asbobXato]].filter((y) => y[1]), a = (h.amallar || []).slice(-15).reverse(), kam = ruxlar().filter((r) => !r.bor);
    return (kam.length ? `<b class="izoh">Yetishmayotgan ruxsatlar</b>` + quti(...kam.map((r) => qator("ruxs:" + r.k, r.nom, r.nega))) : "")
      + quti(`<div class="ichki"><b>Gemini kaliti</b><small>${h.kalit ? "Kalit saqlangan, faqat shu telefonda turadi." : "Kalit hali yo'q."}</small><input class="kir" id="kal" type="password" autocomplete="off" placeholder="Yangi kalitni shu yerga qo'y"><button class="oddiy" data-a="kalit">Saqlash</button></div>`)
      + (x.length || a.length ? quti(...x.map((y) => `<div class="qator"><span><b>${y[0]}</b><small>${esc(y[1])}</small></span></div>`), a.length ? `<div class="qator"><span><b>Oxirgi ishlari</b>${a.map((z) => `<small style="display:block">${esc(typeof z === "string" ? z : (z.at ? vaqt(z.at) + " " : "") + (z.n || "") + ": " + (z.t || ""))}</small>`).join("")}</span></div>` : "") + `<button class="oddiy" data-a="nusxa">Claude uchun nusxalash</button>` : "")
      + `<p class="izoh">Kei'ni yoki pastdagi tugmani bos va gapir. Gapirayotganda bossang, jim bo'ladi.</p>`;
  }],
};
// Jarvis va Ultronning o'z ovozi: alohida fayllar, bir marta yuklanadi
function tusYukla(u) {
  if (u.sekin) return `<small>Telefon bu ovozlarni hisoblashga ulgurmadi (${(+u.tez).toFixed(1)}x), hozircha eski ovoz gapiradi.</small>`;
  if (u.tayyor) return u.xato ? `<small>${esc(u.xato)}</small>` : u.birga ? `<small>Telefon tezligi: ${(+u.birga).toFixed(1)}x${u.birga < 1 ? ", gap orasida to'xtab qolishi mumkin" : ""}</small>` : "";
  return u.yuklanyapti ? `<div class="yol"><i style="width:${u.foiz || 0}%"></i></div><small>Yangi ovoz yuklanyapti: ${u.foiz || 0}%. Tugaguncha eski ovoz gapiradi.</small>`
    : `${u.xato ? `<small>${esc(u.xato)}</small>` : ""}<button class="asosiy" data-a="tusy">${u.foiz > 0 ? `Davom ettirish (${u.foiz}%)` : `Yangi ovozni yuklash (${u.mb || 70} MB, bir marta)`}</button>`;
}
function uzYukla(u) { return u.yuklanyapti ? `<div class="yol"><i style="width:${u.foiz || 0}%"></i></div><small>Ovoz yuklanyapti: ${u.foiz || 0}%. Tugaguncha jonli ovoz gapiradi.</small>` : `${u.xato ? `<small>${esc(u.xato)}</small>` : ""}<button class="asosiy" data-a="uzy">${u.foiz > 0 ? `Davom ettirish (${u.foiz}%)` : `Yuklab olish (${u.mb || 117} MB, bir marta)`}</button>`; }

function och(n) { if (ochiq.at(-1) !== n) ochiq.push(n); $("ich").scrollTop = 0; chiz(); if (n === "suhbat") $("ich").scrollTop = 1e7; }
function yop() { ochiq.pop(); chiz(); }
function chiz() {
  h = H(); holatChiz();
  const n = ochiq.at(-1);
  $("varaq").hidden = !n;
  clearInterval(soat);
  if (!n) return;
  const t = $("ich").scrollTop;
  $("sarlavha").textContent = V[n][0]; $("ich").innerHTML = V[n][1](); $("ich").scrollTop = t;
  if (n === "imkon" && $("heyb")) soat = setInterval(() => {
    if (!$("heyb")) return;
    const d = J(() => Kei.heyHolat(), {});
    $("heyb").style.width = (d.ball || 0) + "%";
    $("heyt").textContent = !d.on ? "Hozir eshitmayapti (Kei band yoki uxlab yotibdi)." : d.ball >= 50 ? "Eshitdi!" : "«Hey Kei» deb ko'r, chiziq to'lishi kerak.";
  }, 250);
  if (n === "saqlangan" && !h.tg) { const b = J2(() => Kei.tgHolat(), ""); soat = setInterval(() => { if (J2(() => Kei.tgHolat(), "") !== b) chiz(); }, 700); }
  if (n === "ovozim" && $("ovb")) soat = setInterval(() => { const o = J(() => Kei.ovozimHolat(), {}); if (o.yozyapti && $("ovb")) $("ovb").style.width = (o.foiz || 0) + "%"; else chiz(); }, 300);
  if (n === "ovoz" && J(() => Kei.uzOvozHolat(), {}).yuklanyapti) soat = setInterval(() => { const u = J(() => Kei.uzOvozHolat(), {}); if (u.yuklanyapti && $("uzy")) $("uzy").innerHTML = uzYukla(u); else chiz(); }, 1000);
  if (n === "korinish" && h.zulmat && J(() => Kei.tusHolat(), {}).yuklanyapti) soat = setInterval(() => { const u = J(() => Kei.tusHolat(), {}); if (u.yuklanyapti && $("tusy")) $("tusy").innerHTML = tusYukla(u); else chiz(); }, 1000);
}
$("orqa").onclick = yop;
window.orqaga = () => { if (!$("tanish").hidden && !qadamMajbur) { tanishYop(); return 1; } if (ochiq.length) { yop(); return 1; } if (!$("yoz").hidden) { $("yoz").hidden = true; return 1; } return 0; };

function imkonBos(k) {
  if (k === "ovozim" && !J(() => Kei.ovozimHolat(), {}).bor) return och("ovozim");
  const x = (h.imkon || []).find((y) => y.k === k);
  if (!x) return;
  if (x.on && !x.kerak) { Kei.imkon(k, false); return chiz(); }
  if (x.kerak === "eski") return ayt("Buning uchun Android 11 yoki yangirog'i kerak.");
  if (x.kerak === "ekran") return ayt("Avval «Ekranimni ko'rsin»ni yoq.");
  if (!x.on) Kei.imkon(k, true);
  chiz();
  if (x.kerak) ruxsatSora(x.kerak);
}

const BOS = {
  tg: (a, i) => {
    if (a === "father") Kei.tgBotFather(); else if (a === "och") Kei.tgOch(); else if (a === "h") Kei.havola(+i);
    else if (a === "uz") { if (confirm("Telegram uzilsinmi? Saqlanganlar qoladi.")) { Kei.tgUz(); chiz(); } }
    else if (a === "ula") { const k = $("tgk").value.trim(); if (!k) return ayt("Avval kalitni qo'y."); Kei.tgUla(k); setTimeout(chiz, 150); }
  },
  och: (n) => och(n), ingliz: () => { ochiq = []; chiz(); Kei.ingliz(); },
  anime: (a) => { if (a === "boshla") { const e = (h.imkon || []).find((x) => x.k === "ekran"); if (!e || !e.on || e.kerak) { ayt("Buning uchun «Ekranimni ko'rsin» yoqilishi kerak."); return och("imkon"); } } Kei.anime(a); ochiq = []; chiz(); if (a === "boshla") ayt("Animeni och. Tugagach, shu yerga qayt."); },
  imkon: imkonBos, yoq: () => { Kei.yoq(!h.yoniq); setTimeout(chiz, 150); },
  soz: (k, v) => { Kei.sozla(k, v); if (k === "uzXizmat" && v === "uz" && !J(() => Kei.uzOvozHolat(), {}).tayyor) Kei.uzOvozYukla(); chiz(); },
  zulnam: () => { ayt("Ovoz kelyapti..."); if (h.uzXizmat === "uz" && J(() => Kei.uzOvozHolat(), {}).tayyor) Kei.ovozSinov("uz", ""); else Kei.ovozSinov("gemini", h.zulTur ? "Algenib" : "Charon"); },
  tusy: () => { Kei.tusYukla(); setTimeout(chiz, 200); }, uzy: () => { Kei.uzOvozYukla(); setTimeout(chiz, 200); }, namuna: () => { ayt("Ovoz kelyapti..."); Kei.ovozSinov("uz", ""); },
  ov: (t) => { if (t === "bekor") Kei.ovozimBekor(); else if (t === "ochir") { if (!confirm("Kei ovozingni unutsinmi?")) return; Kei.ovozimOchir(); } else { if (!h.rux.mik) return ruxsatSora("mik"); ovTur = t; Kei.ovozimYoz(t === "sinov"); } setTimeout(chiz, 250); },
  sinov: () => { const x = Kei.ekranSinov(); $("ek").innerHTML = x.startsWith("data:") ? `<img class="ek" alt="Kei ko'rgan ekran" src="${x}">` : `<small>${esc(x)}</small>`; },
  izt: () => { Kei.izTozala(); chiz(); }, unut: (i) => { Kei.unut(+i); chiz(); }, och2: (t, i) => { Kei.ochir(t, +i); chiz(); },
  tarixt: () => { if (confirm("Suhbatlar va kundalik o'chirilsinmi? Sen haqingda bilganlari qoladi.")) { Kei.tarixTozala(); chiz(); ayt("O'chirildi"); } },
  pozq: () => { Kei.sozla("uyPoz", ""); chiz(); keiChiz(); }, qahramon: (k) => Kei.qahramon(k), rux: (k) => Kei.ruxsat(k), ruxs: (k) => ruxsatSora(k),
  kalit: () => { const k = $("kal").value.trim(); if (k.length < 20) return ayt("Kalit to'liq emas, qayta nusxa ol."); Kei.kalit(k); ayt("Kalit saqlandi"); chiz(); },
  nusxa: () => { Kei.nusxa(["xato: " + h.xato, "jonli: " + h.jonliXato, "amal: " + h.asbobXato, "vaqt: " + h.vaqt, "sdk: " + h.sdk, JSON.stringify(h.rux), JSON.stringify((h.amallar || []).slice(-15))].join("\n")); ayt("Nusxalandi, Claude'ga tashla"); },
};
document.addEventListener("click", (e) => {
  const o = e.target.closest("[data-och]"); if (o) return och(o.dataset.och);
  const a = e.target.closest("[data-a]"); if (!a) return;
  const [n, ...q] = a.dataset.a.split(":"); BOS[n](...q);
});
let pozT = 0;
$("ich").addEventListener("input", (e) => {
  const k = e.target.dataset.poz; if (!k) return;
  const p = J(() => h.uyPoz || "{}", {}); p[k] = +e.target.value; h.uyPoz = JSON.stringify(p);
  keiga(`kei.poz(${h.uyPoz})`); $("varaq").style.background = "none"; $("ich").style.opacity = .85;
  clearTimeout(pozT); pozT = setTimeout(() => { Kei.sozla("uyPoz", h.uyPoz); $("varaq").style.background = ""; $("ich").style.opacity = ""; }, 700);
});
window.qahramonKeldi = (x) => { h = H(); if (!x) { ochiq = []; ayt("Tayyor!"); } chiz(); keiChiz(); };

// ---------- ruxsatlar va birinchi tanishuv: har safar bitta qadam ----------
const CHEK = "Yozuv kulrang bo'lib, bosilmasa: ilova sahifasini och, o'ng tepadagi uch nuqtani bos va «Cheklangan sozlamalarga ruxsat» ni yoq. Keyin qaytib kel.";
function ruxlar() {
  const r = h.rux || {}, ekr = (h.imkon || []).some((x) => ["ekran", "boshqar"].includes(x.k) && x.on);
  return [{ k: "mik", bor: r.mik, nom: "Seni eshitay", nega: "Mikrofonga ruxsat bersang, ovozda gaplashamiz." },
    { k: "bildirish", bor: r.bildirish, nom: "Eslatib turay", nega: "Bildirishnoma orqali eslataman va yoningda ekanim ko'rinib turadi." },
    { k: "ustga", bor: r.ustga, nom: "Yoningda yuray", nega: "Boshqa ilovalarda ham ekran burchagida turaman. Ro'yxatdan Kei'ni top va yoq." },
    ekr && { k: "xizmat", bor: r.xizmat, nom: "Ekraningni ko'ray", nega: "Ro'yxatdan «Kei» ni top (ba'zan «Yuklab olingan ilovalar» ichida turadi) va yoq.", chek: 1 },
    { k: "quloq", bor: r.quloq, nom: "Nima eshitayotganingni bilay", nega: "Musiqa va video nomini bilaman, xalaqit ham bermayman. Kei'ni yoq.", chek: 1 },
    { k: "batareya", bor: r.batareya, nom: "Uxlab qolmay", nega: "Telefon meni fonda o'chirib qo'ymasin: «Ruxsat berish» yoki «Cheklovsiz» ni tanla." },
    h.xiaomi && { k: "fonda", bor: r.fonda, nom: "Ilovalarni ocha olay", nega: "Ro'yxatdan «Fonda oynalarni ochish» ni yoq. Shunda musiqa va ilovalarni o'zim ochaman." },
    h.xiaomi && { k: "avto", bor: J(() => localStorage.avto, 0) === 1, nom: "O'zim uyg'onay", nega: "Avto-ishga tushish ro'yxatidan Kei'ni yoq: telefon o'chib yonsa ham qaytaman.", ozi: 1 }].filter(Boolean);
}
let qadam = null, qadamMajbur = false, otkaz = new Set(), bitta = false;
function tanishYop() { qadam = null; bitta = false; $("tanish").hidden = true; delete document.body.dataset.t; }
function oyna(ich, majbur) {
  qadamMajbur = !!majbur; ochiq = bitta ? ochiq : []; if (!bitta) chiz();
  document.body.dataset.t = 1; $("tanish").hidden = false; $("tanish").innerHTML = `<div>${ich}</div>`;
}
function ruxOyna(r) {
  qadam = r.k;
  oyna(`<h2>${esc(r.nom)}</h2><p>${esc(r.nega)}</p>${r.chek && h.sdk >= 33 ? `<small>${esc(CHEK)}</small><button class="oddiy" data-a="t:ilova">Ilova sahifasi</button>` : ""}<button class="asosiy" data-a="t:rux">${r.ozi && otkaz.has("o" + r.k) ? "Yoqdim" : "Ruxsat berish"}</button><button class="oddiy" data-a="t:keyin">Keyinroq</button>`);
}
function ruxsatSora(k) {
  bitta = true;
  if (k === "qayta") { qadam = "qayta"; return oyna(`<h2>Bir marta o'chirib yoq</h2><p>Yangi ruxsat kuchga kirishi uchun ro'yxatdan «Kei» ni o'chir, keyin qayta yoq.</p><button class="asosiy" data-a="t:rux">Ochish</button><button class="oddiy" data-a="t:keyin">Keyinroq</button>`); }
  const r = ruxlar().find((x) => x.k === k);
  if (r && !r.bor) ruxOyna(r); else tanishYop();
}
function tanish() {
  h = H(); bitta = false;
  if (!h.kochdi && !h.tanishdi && !otkaz.has("koch")) {
    const s = Kei.kochishHolat();
    if (s === "bor") {
      if (qadam !== "koch") { qadam = "koch"; oyna(`<h2>Salom! Bu mening yangi uyim</h2><p>Yodla'dan xotiramni va suhbatlarimizni olib kelyapman.</p><div class="yol"><i id="kob"></i></div>`, 1); Kei.kochir(); const t = setInterval(() => { if (qadam !== "koch" || !$("kob")) return clearInterval(t); const f = Kei.kochishFoiz(); if (f) $("kob").style.width = f; }, 200); }
      return;
    }
    if (s === "eski") { qadam = "eski"; return oyna(`<h2>Avval Yodla'ni yangilab ol</h2><p>Xotiram hali Yodla'da. Yangi Yodla'ni o'rnatib, bir marta och. Shunda hammasini o'zim olib kelaman.</p><button class="asosiy" data-a="t:yodla">Yangi Yodla'ni yuklash</button><button class="oddiy" data-a="t:qayta">O'rnatdim, tekshir</button><button class="oddiy" data-a="t:yangi">Yangidan boshlaymiz</button>`, 1); }
  }
  if (!h.kalit) { qadam = "kalit"; return oyna(`<h2>Gapirishim uchun kalit kerak</h2><ol><li>Pastdagi tugma bilan saytni och, Google akkauntingga kir.</li><li>«Create API key» ni bosib, chiqqan kodni nusxa ol.</li><li>Shu yerga qo'y.</li></ol><button class="oddiy" data-a="t:sayt">Saytni ochish</button><input class="kir" id="kal" type="password" autocomplete="off" placeholder="Kalitni shu yerga qo'y"><button class="asosiy" data-a="t:kalit">Saqlash</button>`, 1); }
  if (!h.tanishdi) {
    const r = ruxlar().find((x) => !x.bor && !otkaz.has(x.k));
    if (r) return ruxOyna(r);
    Kei.tanishdi();
  }
  tanishYop();
  if (!h.yoniq) Kei.yoq(true);
  setTimeout(chiz, 200);
}
BOS.t = (a) => {
  if (a === "rux") {
    if (qadam === "avto" && otkaz.has("oavto")) { localStorage.avto = 1; return bitta ? tanishYop() : tanish(); }
    Kei.ruxsat(qadam);
    if (qadam === "avto") { otkaz.add("oavto"); setTimeout(() => ruxOyna(ruxlar().find((x) => x.k === "avto")), 400); }
  }
  if (a === "ilova") Kei.ilovaSahifa();
  if (a === "keyin") { if (bitta) { tanishYop(); return chiz(); } otkaz.add(qadam); tanish(); }
  if (a === "yodla") Kei.och("https://github.com/zaveronlabs/treyder-bot/releases/download/yodla-apk/Yodla.apk");
  if (a === "sayt") Kei.och("https://aistudio.google.com/apikey");
  if (a === "qayta") { tanish(); if (qadam === "eski") ayt("Yodla hali eski. Yangisini o'rnatib, bir marta och."); }
  if (a === "yangi") { otkaz.add("koch"); tanish(); }
  if (a === "kalit") { const k = $("kal").value.trim(); if (k.length < 20) return ayt("Kalit to'liq emas, qayta nusxa ol."); Kei.kalit(k); tanish(); }
};
window.kochdi = (x) => {
  qadam = null;
  if (!x) { h = H(); keiChiz(); ayt("Hammasini olib keldim!"); return tanish(); }
  qadam = "xato"; oyna(`<h2>Ko'chirib bo'lmadi</h2><p>${esc(x)}</p><button class="asosiy" data-a="t:qayta">Yana urinish</button><button class="oddiy" data-a="t:yangi">Yangidan boshlaymiz</button>`, 1);
};

// ilovaga qaytilganda: vaqt, holat, berilgan ruxsatlar
window.qaytdi = () => {
  osmon(); h = H(); holatChiz(); keiHolat();
  for (const t of [250, 1500, 5000]) setTimeout(() => { keiga("kei.uygot()"); if (F.contentWindow && F.contentWindow.KEI_OK === 1) $("sahna").classList.add("bor"); }, t); // uzoq turib qaytganda sahna bo'sh qolmasin
  const k = Kei.kirish();
  if (k) { och("imkon"); const x = (h.imkon || []).find((y) => y.k === k); if (x && (!x.on || x.kerak)) imkonBos(k); return; }
  if (bitta) { const r = ruxlar().find((x) => x.k === qadam); if (!r || r.bor) tanishYop(); return chiz(); }
  if (qadam && !["koch", "kalit", "xato"].includes(qadam) && !(qadam === "avto")) return tanish();
  if (ochiq.length) chiz();
};

osmon(); holatChiz(); keiChiz();
if (h.zulmat && h.tanishdi) rejim();
if (!h.tanishdi || !h.kalit) tanish(); else qaytdi();
