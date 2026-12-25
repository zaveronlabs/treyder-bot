// ---------- Ovozli javob ----------
// Mashq ekranlarida 🎤 tugmasi: javobni ovoz chiqarib aytasan, Yodla o'zi mos variantni bosadi,
// so'zlardan gap tuzadi, harflarni teradi yoki javobni yozib, tekshiradi. Yoqilgan bo'lsa, har bir
// savoldan keyin o'zi yana tinglaydi ("next" desang, keyingisiga o'tadi).
(function () {
  if (typeof hear !== "function" || !canHear) return;
  // doim yoniq: faqat 🎤 ni bosib o'chirilgan bo'lsa o'chiq turadi
  let on = true;
  try { on = localStorage.getItem("ovozJavob") !== "0"; } catch {}
  let busy = false, jim = 0, kut = null;

  const st = document.createElement("style");
  st.textContent = `
  #vjmic{position:fixed;right:16px;bottom:92px;z-index:40;width:58px;height:58px;border-radius:50%;border:0;display:none;
    align-items:center;justify-content:center;font-size:26px;background:var(--k-a1,#14B8A6);color:var(--k-a1ink,#fff);
    box-shadow:0 6px 18px rgba(0,0,0,.25);cursor:pointer}
  #vjmic.off{background:var(--k-card,#fff);color:var(--k-ink,#053B36);opacity:.9}
  #vjmic.eshit{animation:vjp 1.1s ease-in-out infinite}
  @keyframes vjp{0%,100%{transform:scale(1)}50%{transform:scale(1.12)}}
  #vjmsg{position:fixed;left:16px;right:88px;bottom:100px;z-index:40;background:rgba(0,0,0,.78);color:#fff;font-size:14px;
    padding:8px 12px;border-radius:12px;display:none}
  .sheet ~ #vjmic, .sheet ~ #vjmsg{z-index:60}`;
  document.head.appendChild(st);
  const btn = document.createElement("button");
  btn.id = "vjmic"; btn.type = "button"; btn.textContent = "🎤";
  btn.setAttribute("aria-label", "Ovozli javob");
  document.body.appendChild(btn);
  const msg = document.createElement("div");
  msg.id = "vjmsg"; msg.setAttribute("role", "status");
  document.body.appendChild(msg);
  let msgT = null;
  function xabar(t) {
    msg.textContent = t; msg.style.display = "block";
    clearTimeout(msgT); msgT = setTimeout(() => { msg.style.display = "none"; }, 2600);
  }

  const vis = (el) => el && el.offsetParent !== null && !el.disabled;
  const all = (sel) => [...$app.querySelectorAll(sel)].filter(vis);
  const sheetBtn = () => { const b = document.querySelector(".sheet button"); return vis(b) ? b : null; };

  // ekran turi
  function holat() {
    if (sheetBtn()) return "davom";
    if (!$app.querySelector(".task-title") || $app.querySelector(".match")) return davomBtn() ? "davom" : null;
    const mic = $("mic");
    if (mic) return davomBtn() ? "davom" : vis(mic) ? "mic" : null;
    if (all(".spot .wchip").length && !$app.querySelector(".spot .wchip.hit") && $("chk")) return "spot";
    const opts = all(".opts .opt");
    if (opts.length && !$app.querySelector(".opts .opt.right, .opts .opt.wrong")) return "variant";
    if (all("#bank .wchip").length && $("chk") && $("chk").offsetParent !== null) return "gap";
    if (all(".tilebtn:not(.used)").length && $("chk")) return "harf";
    const inp = $("inp");
    if (inp && !inp.disabled && inp.offsetParent !== null) return "yoz";
    return davomBtn() ? "davom" : null;
  }
  function davomBtn() {
    for (const id of ["next", "nx", "go", "bk"]) { const b = $(id); if (vis(b)) return b; }
    return null;
  }

  // solishtirish yordamchilari
  const nw = (s) => normWords(s);
  const sim = (a, b) => { const x = a.join(" "), y = b.join(" "); const m = Math.max(x.length, y.length); return m ? 1 - lev(x, y) / m : 0; };
  const ichida = (a, w) => { if (!w.length) return false; for (let i = 0; i + w.length <= a.length; i++) if (w.every((x, j) => a[i + j] === x)) return true; return false; };
  const TARTIB = { a: 0, one: 0, first: 0, "1": 0, b: 1, be: 1, bee: 1, to: 1, second: 1, "2": 1, c: 2, see: 2, sea: 2, three: 2, third: 2, "3": 2, d: 3, de: 3, for: 3, fourth: 3, "4": 3 };
  const DAVOM = /^(next|continue|okay|ok|go|done|check|yes|keyingi|davom)\b/;

  function variant(alts) {
    const opts = all(".opts .opt");
    const ow = opts.map((o) => nw(o.textContent));
    let best = -1, bs = 0, second = 0;
    ow.forEach((w, k) => {
      let s = 0;
      for (const a of alts) s = Math.max(s, ichida(a, w) ? 1 + w.length * 0.02 : sim(a, w));
      if (s > bs) { second = bs; bs = s; best = k; } else if (s > second) second = s;
    });
    if (best >= 0 && (bs >= 1 || (bs >= 0.68 && bs - second >= 0.1))) { opts[best].click(); return true; }
    // "birinchi / ikkinchi" o'rniga: one, two, three yoki A, B, C
    for (const a of alts) {
      if (a.length > 2) continue;
      const k = TARTIB[a[a.length - 1]];
      if (k !== undefined && opts[k]) { opts[k].click(); return true; }
    }
    return false;
  }

  function gap(alts) {
    // avval tanlanganlarni qaytaramiz
    let g = 0;
    while ($app.querySelector("#ans .wchip") && g++ < 40) $app.querySelector("#ans .wchip").click();
    const chips = all("#bank .wchip").map((el) => ({ el, w: nw(el.textContent) }));
    let eng = null;
    for (const a of alts) {
      const used = new Set(), order = [];
      let i = 0, miss = 0;
      while (i < a.length) {
        const c = chips.find((x, j) => !used.has(j) && x.w.length && x.w.every((y, t) => a[i + t] === y));
        if (c) { used.add(chips.indexOf(c)); order.push(c.el); i += c.w.length; } else { miss++; i++; }
      }
      if (!eng || order.length - miss > eng.order.length - eng.miss) eng = { order, miss };
    }
    if (!eng || !eng.order.length) return false;
    eng.order.forEach((el) => el.click());
    if (eng.miss === 0) setTimeout(() => { const c = $("chk"); if (vis(c)) c.click(); }, 350);
    else xabar("Bir nechta so'zni topa olmadim. Qolganini qo'lda qo'sh yoki qaytadan ayt.");
    return true;
  }

  // "Payqa va belgila": aytilgan so'zlarni gapdan topib belgilaydi
  function spot(alts) {
    const chips = all(".spot .wchip");
    const cw = chips.map((el) => nw(el.textContent).join(" "));
    for (const a of alts) {
      const pick = new Set();
      a.forEach((w) => cw.forEach((c, k) => { if (c && (c === w || (c.length >= 4 && lev(c, w) <= 1))) pick.add(k); }));
      if (!pick.size || pick.size >= chips.length) continue;   // butun gapni aytsa, qaysi biri ekani noma'lum
      chips.forEach((el, k) => { if (el.classList.contains("sel") !== pick.has(k)) el.click(); });
      setTimeout(() => { const c = $("chk"); if (vis(c)) c.click(); }, 450);
      return true;
    }
    return false;
  }

  // gapirish mashqlari: o'zining mikrofon tugmasini o'zi bosadi (har ekranda ko'pi bilan 3 marta)
  const micKorildi = new WeakMap(), micBosildi = new WeakMap();
  function micBos() {
    const m = $("mic");
    if (!vis(m)) return;
    if (m.classList.contains("on")) return navbat(1500);
    if (!micKorildi.has(m)) micKorildi.set(m, Date.now());
    if (Date.now() - micKorildi.get(m) < 1300) return navbat(500);   // Andrew gapira boshlashini kutamiz
    const n = micBosildi.get(m) || 0;
    if (n >= 3) return;
    micBosildi.set(m, n + 1);
    m.click();
    navbat(2500);
  }

  // faqat sening ovozing: yaqindan, sen odatda gapiradigan balandlikdagi ovozni qabul qiladi.
  // Uzoqdagi televizor, boshqa xonadagi odamlar past eshitiladi va e'tiborsiz qoladi.
  let daraja = [];
  try { daraja = JSON.parse(localStorage.getItem("ovozDaraja") || "[]"); } catch {}
  const median = (a) => { const b = a.slice().sort((x, y) => x - y); return b[Math.floor(b.length / 2)]; };
  function ovozMeniki(rms) {
    if (typeof rms !== "number" || daraja.length < 4) return true;
    return rms >= median(daraja) - 3;
  }
  function ovozOrgan(rms) {
    if (typeof rms !== "number") return;
    daraja.push(Math.round(rms * 10) / 10);
    if (daraja.length > 15) daraja.shift();
    try { localStorage.setItem("ovozDaraja", JSON.stringify(daraja)); } catch {}
  }
  let uzoqT = 0;

  function harf(alts, raw) {
    const tiles = all(".tilebtn:not(.used)");
    const need = tiles.length;
    for (const r of raw) {
      const letters = [...String(r).toLowerCase().replace(/[^a-z]/g, "")];
      if (letters.length !== need) continue;
      const pool = tiles.slice(), seq = [];
      let ok = true;
      for (const ch of letters) {
        const k = pool.findIndex((t) => t.textContent.trim().toLowerCase() === ch);
        if (k < 0) { ok = false; break; }
        seq.push(pool.splice(k, 1)[0]);
      }
      if (!ok) continue;
      seq.forEach((t) => t.click());
      setTimeout(() => { const c = $("chk"); if (vis(c)) c.click(); }, 350);
      return true;
    }
    return false;
  }

  function yoz(alts, raw) {
    const inp = $("inp");
    const bl = $("blank"), sent = bl && bl.closest(".sent");
    let javob = raw[0] || "";
    if (sent) {
      let oldin = "", keyin = "", oldi = true;
      sent.childNodes.forEach((n) => { if (n === bl) { oldi = false; return; } if (oldi) oldin += n.textContent; else keyin += n.textContent; });
      const A = nw(oldin), B = nw(keyin);
      let w = String(javob).replace(/[.!?]+$/, "").split(/\s+/).filter(Boolean);
      // gapning bosh va oxirgi qismi aytilgan bo'lsa, faqat bo'sh joydagi qismni qoldiramiz
      let i = 0;
      while (i < A.length && w.length && nw(w[0]).join(" ") === A[i]) { w.shift(); i++; }
      let j = B.length - 1;
      while (j >= 0 && w.length && nw(w[w.length - 1]).join(" ") === B[j]) { w.pop(); j--; }
      javob = w.join(" ");
    }
    if (!javob) return false;
    inp.value = javob;
    inp.dispatchEvent(new Event("input", { bubbles: true }));
    setTimeout(() => { const c = $("chk"); if (vis(c)) c.click(); }, 450);
    return true;
  }

  function bajar(raw) {
    const alts = raw.map(nw).filter((a) => a.length);
    if (!alts.length) return false;
    const h = holat();
    if (h !== "variant" && h !== "harf" && alts.some((a) => DAVOM.test(a.join(" ")))) {
      const b = sheetBtn() || davomBtn() || (h === "gap" || h === "yoz" || h === "spot" ? $("chk") : null);
      if (b && vis(b)) { b.click(); return true; }
    }
    if (h === "variant") return variant(alts);
    if (h === "gap") return gap(alts);
    if (h === "spot") return spot(alts);
    if (h === "harf") return harf(alts, raw);
    if (h === "yoz") return yoz(alts, raw);
    return false;
  }

  // ovozli javobda "dit" tovushisiz tinglash (telefonda bo'lsa)
  let meniki = null;
  function eshit(cb) {
    meniki = cb;
    if (NATIVE && NATIVE.tinglaJim) {
      try { if (curAudio) curAudio.pause(); } catch {}
      hearCb = cb;
      try { NATIVE.tinglaJim("en-US"); } catch { hearCb = null; hear(cb); }
      return;
    }
    hear(cb);
  }

  // audio tugaguncha kutamiz, keyin tinglaymiz
  const gapiryapti = () => { try { if (curAudio && !curAudio.paused && !curAudio.ended) return true; } catch {} try { return speechSynthesis.speaking; } catch { return false; } };
  function navbat(ms) {
    clearTimeout(kut);
    kut = setTimeout(tsikl, ms == null ? 700 : ms);
  }
  function tsikl() {
    if (busy && hearCb !== meniki) { busy = false; btn.classList.remove("eshit"); }   // ekran almashib, tinglash bekor qilingan
    if (!on || busy || document.hidden) return;
    const h0 = holat();
    if (!h0) return;
    if (gapiryapti() || (window.kdBand && window.kdBand())) return navbat(400);
    if (h0 === "mic") return micBos();
    try {
      if (!localStorage.getItem("ovozJavobIzoh") && holat() !== "davom") {
        localStorage.setItem("ovozJavobIzoh", "1");
        xabar("🎤 Javobni ovoz chiqarib ayt. Variant uchun \"one, two, three\", keyingisi uchun \"next\".");
      }
    } catch {}
    busy = true; btn.classList.add("eshit");
    eshit((err, list) => {
      busy = false; btn.classList.remove("eshit");
      if (!on) return;
      if (err) {
        if (/^(9|ruxsat|not-allowed|service-not-allowed|mavjud-emas)$/.test(err)) { xabar(hearError(err)); ochir(true); return; }
        // jimlikda ham o'chmaydi, faqat biroz sekinroq qayta tinglaydi
        return navbat(++jim >= 3 ? 1500 : 400);
      }
      jim = 0;
      const rms = hearRms;
      if (!ovozMeniki(rms)) {
        if (Date.now() - uzoqT > 20000) { uzoqT = Date.now(); xabar("Uzoqdan kelgan ovozni e'tiborsiz qoldirdim. Telefonga yaqinroq gapir."); }
        return navbat(400);
      }
      if (bajar(list)) { ovozOrgan(rms); return navbat(1400); }
      xabar(`Eshitdim: "${list[0] || ""}". Mos javob topilmadi, yana ayt.`);
      navbat(1200);
    });
  }
  function ochir(vaqtincha) { on = false; if (vaqtincha) { clearTimeout(kut); stopHear(); busy = false; korinish(); return; } try { localStorage.setItem("ovozJavob", "0"); } catch {} clearTimeout(kut); stopHear(); busy = false; korinish(); }
  function yoq() { on = true; jim = 0; try { localStorage.setItem("ovozJavob", "1"); } catch {} korinish(); navbat(200); }
  btn.onclick = () => {
    if (on) { ochir(); xabar("Ovozli javob o'chirildi."); }
    else { yoq(); xabar("Ovozli javob yoqildi."); }
  };

  function korinish() {
    const h = holat();
    const kerak = !!h && h !== "davom" || (on && h === "davom");
    const d = kerak ? "flex" : "none", t = on ? "🎤" : "🎙️";
    if (btn.style.display !== d) btn.style.display = d;
    btn.classList.toggle("off", !on);
    if (btn.textContent !== t) btn.textContent = t;
  }
  // tinglayotganda biror narsani bossang (masalan 🔊), tinglash to'xtaydi: ovoz o'chib qolmasin
  document.addEventListener("pointerdown", (e) => {
    if (!busy || e.target.closest("#vjmic")) return;
    stopHear(); busy = false; btn.classList.remove("eshit"); navbat(1200);
  }, true);
  let rT = null;
  new MutationObserver((ms) => {
    if (ms.every((m) => m.target === btn || m.target === msg || btn.contains(m.target) || msg.contains(m.target))) return;
    clearTimeout(rT);
    rT = setTimeout(() => {
      if (busy && hearCb !== meniki) { busy = false; btn.classList.remove("eshit"); }
      korinish(); if (on && !busy) navbat(600);
    }, 150);
  }).observe(document.body, { childList: true, subtree: true, attributes: true, attributeFilter: ["class", "disabled"] });
  document.addEventListener("visibilitychange", () => { if (document.hidden) { clearTimeout(kut); if (busy) { stopHear(); busy = false; } } else if (on) navbat(600); });
  korinish();
})();
