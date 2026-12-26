package uz.zaveron.yodla;

/**
 * Kei'ning The Spike'dagi miyasi. Ikki ish qiladi:
 *  - Gojo o'ynaganda kuzatadi: qanday vaziyatda nima bosganini OyinTajriba'ga yozib boradi;
 *  - o'zi o'ynaganda har vaziyatga eng o'xshash tajribadan nima qilish, qayerda turish va qachon bosishni topadi,
 *    raqib o'yinchining odatiga moslashadi va har urinishdan keyin o'z xatosini tuzatadi.
 * Android'ga bog'liq emas, shuning uchun Gojo'ning videolarida ham sinaladi.
 */
final class OyinMiya {
    interface Barmoq {
        void yur(int d);                 // joystik: -1 chap, 0 qo'yib yuborish, 1 o'ng
        void bos(int tugma, double s);   // 0 chap, 1 o'rta, 2 o'ng tugmani s soniya bosish
        void ushla(int tugma);           // bosib turish
        void qoy();                      // bosib turilganini qo'yib yuborish
        void ayt(String s);              // jurnal
    }

    final OyinKoz koz = new OyinKoz();
    final OyinTop top = new OyinTop();
    final OyinKirish kirish = new OyinKirish();
    final OyinJamoa jamoa = new OyinJamoa();
    final OyinTajriba taj;
    private final Barmoq b;
    boolean kuzat;                       // true: Gojo o'ynayapti, Kei o'rganyapti
    boolean mashq;                       // true: mashq zali: faqat podacha va tepaga tashlangan to'pni urish, har safar o'zini to'g'rilaydi
    OyinTaqlid taqlid;                   // bo'lsa: faqat Gojo ko'rsatgan bitta usul takrorlanadi, boshqa hech narsa qilinmaydi
    int mashqBor, mashqTegdi;            // shu mashqda nechta podacha urdi, nechtasi tegdi

    int holat = OyinKoz.NOMALUM; double holatdan, oxHolat;
    double kechik = .06;                 // buyruqdan tugma ekranda bosilib ko'ringuncha
    double olchangan = -1;
    double zarbaBaland = -222, ularBaland = -200;
    int korilgan, organilgan;            // kuzatishda yozilgan harakatlar

    private int xom, xomN; private double oldT, uiT, davr = .033;
    private boolean torBilinadi, torTaxmin; private double torW;
    double menX = -200, menY; boolean men; private double menT, menVX, menV;
    int biz, ular; private double oxTegish = -9; private int oxUchish = -1; private boolean hisoblandi;
    private String men0() { return jamoa.menNom == null ? "" : jamoa.menNom.ism; }

    OyinMiya(Barmoq b) { this(b, new OyinTajriba()); }
    OyinMiya(Barmoq b, OyinTajriba t) { this.b = b; taj = t; tuzPod = t.qiymat("tuzPod"); tuzOldin = t.qiymat("tuzOldin"); tuzJoy = t.qiymat("tuzJoy"); }

    void uzildi() { yon = 0; ushlab = false; sakrash = -1; podQadam = 0; blokda = false; }
    void yangi() { mashqBor = mashqTegdi = 0; kutZ = -1; uzildi(); koz.qayta(); top.tozala(); torBilinadi = men = false; biz = ular = 0; holat = xom = 0; xomN = 0; oxHolat = 0; reja = -1; tanlov = null; jSak = jPod = null; }

    void kadr(double t) {
        koz.kor(); if (koz.takror) {                  // manzara qotib turgan bo'lsa ham tugma bosilgan bo'lishi mumkin
            if (taqlid != null) { kirish.kor(koz.p); taqlid.kadr(t); } else if (!kuzat) qaror(t);
            return;
        }
        kirish.kor(koz.p); koz.oynaBor = kirish.bor; top.kadr(koz, t);
        if (oldT > 0 && t > oldT && t - oldT < .3) davr += (t - oldT - davr) * .1;
        if (Math.abs(koz.siljish) >= 43 || oldT > 0 && t - oldT > .5) { torBilinadi = false; men = false; }      // kamera sakradi
        oldT = t;
        if (kirish.bor) { if (uiT > 0 && t - uiT > 6) { jamoa.yangi(); oB = oU = 0; qilingan.clear(); } uiT = t; }        // yangi match: raqiblar boshqa
        holatniTop(t); tomon(t);
        jamoa.kadr(koz.p, koz, kirish.bor, t, torW, torBilinadi && !torTaxmin);
        if (taqlid != null) { joylar(t); taqlid.kadr(t); return; }
        joylar(t); teginish(t); bosishlar(t); natijalar(t);
        if (!kuzat) qaror(t);
    }

    // ================= ekranda nima bor =================
    private void holatniTop(double t) {
        int h = OyinNaqsh.top(koz.tugma[0], koz.tugma[1]);
        if (kirish.bor && h == 0) {                                              // boshqa ko'rinish: tugmalar sonidan bilamiz
            if (kirish.tug[0] == OyinKirish.YOQ && kirish.tug[2] != OyinKirish.YOQ) h = OyinKoz.HAVO;
        } else if (!kirish.bor) h = 0;
        if (h == xom) xomN++; else { xom = h; xomN = 1; }
        if (xomN >= 2 && h != holat && (h != 0 || xomN >= 6)) { holat = h; holatdan = t; }
        if (holat != 0) oxHolat = t;
    }

    private void tomon(double t) {
        if (!koz.torBor) return;
        double w = koz.torX + koz.kamera;
        if (torTaxmin) { torTaxmin = false; torBilinadi = false; men = false; }
        torW = !torBilinadi || Math.abs(w - torW) > 25 ? w : torW + (w - torW) * .4; torBilinadi = true;
    }

    private void joylar(double t) {
        if (koz.menBor && kirish.bor) jamoa.belgi(koz.menX + koz.kamera, t);
        OyinJamoa.Odam o = jamoa.men(); boolean y = o != null && o.kor == t;
        double x = 0, yy = menY; boolean bor = false;
        if (koz.menBor) { x = koz.menX + koz.kamera; yy = koz.menY - koz.pol; bor = true; }
        if (y && (!bor || Math.abs(x - o.x) > 45)) { x = o.x; if (!bor || holat == OyinKoz.YER || holat == OyinKoz.TOR) yy = -3; bor = true; }     // belgi adashsa, ismimga ishonaman
        // podachada to'r ekranda bo'lmasligi mumkin: to'pga nisbatan o'rnim yetarli, to'rni taxmin qilib turaman
        if (bor && !torBilinadi && (taqlid != null || !kuzat) && (taqlid != null || mashq || holat == OyinKoz.PODACHA || sakrash >= 0 && podachaniki)) { torW = x + 560; torBilinadi = torTaxmin = true; }
        if (bor && torBilinadi) {
            x -= torW; double d = t - menT;
            if (men && d > 0 && d < .2) { menV += ((yy - menY) / d - menV) * .5; menVX += (Math.max(-900, Math.min(900, (x - menX) / d)) - menVX) * .6; } else menV = menVX = 0;
            menX = x; menY = yy; menT = t; men = true;
        } else if (t - menT > .6) men = false;
    }

    /** To'p menga nisbatan: c = {dx, dy, tushish tezligi}. */
    boolean topgaNisbatan(double t, double[] c) {
        if (!top.bor || !men || top.nuqta() < 3) return false;
        c[0] = topX(t) - menX; c[1] = top.yDa(t) - menY; c[2] = top.vy + top.G * (t - top.t); return Math.abs(c[0]) < 900;
    }
    private double topX(double t) { return top.xDa(t) - torW; }

    // ================= teginishlar va raqib odati =================
    private double hujTez; private String hujKim = ""; private double topT = -9;
    private double uchBoshi, uchCho, uchVaqt, uchX;               // joriy uchish: boshi, cho'qqisi, zarba balandligiga tushguncha vaqt, joyi
    private double oldBoshi, oldCho, oldVaqt, oldX; private int oldUlar;

    private void teginish(double t) {
        if (!top.bor || !torBilinadi) { if (t - topT > 1.3) biz = ular = 0; return; }
        topT = t;
        if (top.uchish != oxUchish) { oxUchish = top.uchish; hisoblandi = false; }
        if (hisoblandi || top.nuqta() < 4) return;
        hisoblandi = true;
        double x = top.xDa(top.boshi) - torW, v0 = top.vy - top.G * (top.t - top.boshi);
        oldBoshi = uchBoshi; oldCho = uchCho; oldVaqt = uchVaqt; oldX = uchX; oldUlar = ular;
        uchBoshi = top.boshi; double th = top.tushish(x > 0 ? ularBaland : zarbaBaland); uchVaqt = th < 0 ? .1 : th - top.boshi; uchX = th < 0 ? x : topX(th);
        uchCho = v0 < 0 ? top.yDa(top.boshi) - v0 * v0 / (2 * top.G) : top.yDa(top.boshi);
        // raqib urdimi: to'p ular tomonidan bizga tez ketdi
        double tl = top.tushish(60), xl = tl < 0 ? -300 : topX(tl);
        if (x > 0 && top.vx < -230 && xl < -10 && oldUlar >= 1 && uchBoshi - oldBoshi < 3) {
            OyinJamoa.Odam k = jamoa.yaqin(x + torW, true, torW, 75);
            hujTez = Math.hypot(top.vx, top.vy); hujKim = k == null || k.nom == null ? "" : k.nom.ism;
            taj.qosh(OyinTajriba.HUJUM, "", hujKim, new double[]{oldCho, oldVaqt, oldX}, new double[]{uchBoshi - oldBoshi, top.yDa(uchBoshi), x, xl, hujTez}, 1);
            b.ayt("raqib urdi: " + (hujKim.isEmpty() ? "?" : hujKim)); blokYakun(uchBoshi);
        }
        reja = -1;                                                                  // yangi uchish: qayta o'ylaymiz
        if (top.boshi - oxTegish >= .25) {
            oxTegish = top.boshi;
            if (x < 0) { ular = 0; if (v0 < -100 && x > -900) biz++; else if (top.vx > 150) biz = 0; }
            else { biz = 0; if (v0 < -100) ular++; else if (top.vx < -150) ular = 0; }
        }
        tanlovBoshla(t);
    }

    /** Vaziyat: tomon, teginish, zarba balandligidagi joyi, ungacha vaqt, men, polga tushish joyi. */
    private double[] vaziyat(double t) {
        boolean u = topX(t) > 0; double th = top.tushish(u ? ularBaland : zarbaBaland), tl = top.tushish(60);
        return new double[]{u ? 1 : 0, Math.min(3, u ? ular : biz), clamp(th < 0 ? topX(t) : topX(th), -700, 700), th < 0 ? 0 : clamp(th - t, 0, 3), men ? menX : -200, clamp(tl < 0 ? 0 : topX(tl), -900, 900)};
    }
    private double[] yurishVaziyat(double t) {
        double[] v = vaziyat(t); return new double[]{v[0], v[1], clamp(topX(t), -900, 900), v[2], v[3], v[4], holat == OyinKoz.TOR ? 1 : 0};
    }
    private static double clamp(double v, double a, double z) { return Math.max(a, Math.min(z, v)); }

    // ================= bosishlarni o'qish (Gojo'niki ham, o'ziniki ham) =================
    static final int HECH = 0, SAKRA = 1, QABULQIL = 2, SIRPAN = 3, BLOKQIL = 4;
    private final int[] oldTug = {-1, -1, -1}; private final double[] bosB = {-9, -9, -9}; private final boolean[] bosAytildi = new boolean[3];
    private double[] tanlov; private int tanlandi; private double tanlovT;
    private double jSakT; private double[] jSak, jSakO; private double jPodB = -1; private double[] jPod; private double blokB = -9, blokQ = -9; private double[] blokC;
    private double yurT = -9; private final java.util.ArrayDeque<double[]> yurKut = new java.util.ArrayDeque<>();
    private int podTur = 1; private double podX;

    private void tanlovBoshla(double t) {
        tanlovYop(t); if (!men || holat == OyinKoz.PODACHA || jPod != null || jPodB > 0) return;
        tanlov = vaziyat(t); tanlandi = HECH; tanlovT = t;
    }
    private void tanlovYop(double t) {
        if (tanlov != null && kuzat && t - tanlovT > .25) taj.qosh(OyinTajriba.TANLOV, men0(), "", tanlov, new double[]{tanlandi}, 1);
        tanlov = null;
    }

    private void bosishlar(double t) {
        boolean oyin = holat == OyinKoz.YER || holat == OyinKoz.TOR || holat == OyinKoz.HAVO;
        int nb = 0; for (int v : kirish.tug) if (v == OyinKirish.BOSILGAN) nb++;
        for (int k = 0; k < 3; k++) {
            int y = kirish.tug[k], e = oldTug[k]; if (nb > 1 && y == OyinKirish.BOSILGAN && e != OyinKirish.BOSILGAN) y = e;    // ekran chaqnashi, barmoq emas
            oldTug[k] = y;
            if (y == OyinKirish.BOSILGAN && e != OyinKirish.BOSILGAN) { boolean meniki = kuzat || buyruq[k] > 0 && t - buyruq[k] < .6; olch(k, t); bosB[k] = t; bosAytildi[k] = !meniki; }
            if (y == OyinKirish.BOSILGAN && !bosAytildi[k] && (t > bosB[k] || davr > .05)) { bosAytildi[k] = true; bosildi(k, bosB[k]); }
            else if (e == OyinKirish.BOSILGAN && y != OyinKirish.BOSILGAN && bosAytildi[k]) qoyildi(k, t);
        }
        // sakrash tugadi
        if (jSak != null && t - jSakT > 1.7) sakrashYakun(t);
        if (jPod != null && t - jPod[2] > 2.2) podachaYakun();
        // yurish: hozirgi vaziyatda yarim soniyadan keyin qayerda bo'ldi
        if (kuzat && men && jPod == null && jPodB < 0 && top.bor && oyin && holat != OyinKoz.HAVO && t - yurT > .22) { yurT = t; double[] c = yurishVaziyat(t); double[] q = java.util.Arrays.copyOf(c, c.length + 1); q[c.length] = t; yurKut.add(q); }
        while (!yurKut.isEmpty() && t - yurKut.peek()[7] >= .5) {
            double[] q = yurKut.poll(); if (men && t - q[7] < .7) taj.qosh(OyinTajriba.YURISH, men0(), "", java.util.Arrays.copyOf(q, 7), new double[]{menX}, 1);
        }
    }

    /** O'zi bosgan tugma qachon ekranda ko'rindi: haqiqiy kechikish shu. */
    private final double[] buyruq = {-9, -9, -9};
    private void olch(int k, double t) {
        if (kuzat || buyruq[k] < 0) return;
        double v = t - buyruq[k] - davr / 2 + .010; buyruq[k] = -9; if (v < .005 || v > .5) return;
        olchangan = olchangan < 0 ? v : olchangan + (v - olchangan) * .25; kechik = clamp(olchangan, .02, .40);
    }

    private void bosildi(int k, double t) {
        if (holat == OyinKoz.PODACHA) { jPodB = t; podTur = k; podX = menX; jPod = null; return; }
        if (jPod != null && k == 2) {                                                // podachadan keyingi sakrash, kuchlanish, zarba
            if (jPod[3] < 0) jPod[3] = t - jPod[2]; else if (jPod[4] < 0) jPod[4] = t - jPod[2] - jPod[3]; else if (jPod[5] < 0) { jPod[5] = t - jPod[2] - jPod[3]; if (kuzat) zarbaKorildi(t, true); }
            return;
        }
        if (holat == OyinKoz.HAVO || jSak != null && t - jSakT < 1.6) {
            if (jSak == null) return;
            if (k == 2 && jSakO[2] < 0) { jSakO[2] = t - jSakT; return; }
            if (k == 0) { jSak = null; return; }                                    // bekor qildi
            jSakO[3] = t - jSakT; jSakO[4] = k;
            if (top.bor && men) { jSakO[5] = top.yDa(t) - menY; jSakO[6] = topX(t) - menX; }
            if (kuzat) zarbaKorildi(t, false); return;
        }
        if (k == 2 && top.bor && men) {
            tanla(SAKRA); jSakT = t; double th = top.tushish(zarbaBaland);
            if (th > 0) { jSak = new double[]{clamp(topX(th), -700, 200), uchCho, top.G}; jSakO = new double[]{th - t, topX(th) - menX, -1, -1, 2, 0, 0, kirish.joy == 2 ? 0 : kirish.joy}; }
        } else if (k == 1 && holat == OyinKoz.TOR) { tanla(BLOKQIL); blokB = t; blokQ = -9; }
        else if (k == 1 || k == 0) {
            tanla(k == 1 ? QABULQIL : SIRPAN);
            if (top.bor && men) { double tl = top.tushish(60); if (tl > 0) taj.qoshAgar(kuzat, OyinTajriba.QABUL, men0(), new double[]{top.vx, top.vy, topX(tl) - menX}, new double[]{tl - t, k}); }
        }
    }
    private void tanla(int k) { if (tanlov != null) tanlandi = k; if (kuzat) korilgan++; }

    private void qoyildi(int k, double t) {
        if (holat == OyinKoz.PODACHA || jPodB > 0 && t - jPodB < 2 && k == podTur && jPod == null) { if (jPodB > 0 && t - jPodB > .25) jPod = new double[]{podTur, t - jPodB, t, -1, -1, -1, podX}; jPodB = -1; return; }
        if (k == 1 && blokB > 0) { blokQ = t; blokB = -9; double th = top.bor ? top.tushish(ularBaland) : -1; blokC = top.bor ? new double[]{th < 0 ? topX(t) : topX(th), uchCho, uchVaqt} : null; }
    }

    private void sakrashYakun(double t) {
        if (kuzat && jSak != null && jSakO[3] > 0) { taj.qosh(OyinTajriba.SAKRASH, men0(), "", jSak, jSakO, tegdi ? 1.3 : .5); organilgan++; }
        jSak = null; tegdi = false;
    }
    private void podachaYakun() {
        if (kuzat && jPod != null && (podTur == 1 ? jPod[3] > 0 && jPod[5] > 0 : true)) { taj.qosh(OyinTajriba.PODACHA, men0(), "", new double[]{podTur}, new double[]{jPod[1], jPod[3], jPod[4], jPod[5], jPod[6]}, tegdi ? 1.3 : .6); organilgan++; }
        jPod = null; tegdi = false;
    }
    /** Raqib urgan payt ma'lum bo'ldi: blok undan qancha oldin qo'yib yuborilgan edi. */
    private void blokYakun(double zarbaVaqti) {
        if (blokC == null || blokQ < 0) return;
        double oldin = zarbaVaqti - blokQ;
        if (kuzat && oldin > -.15 && oldin < 1.0) { taj.qosh(OyinTajriba.BLOK, men0(), hujKim, blokC, new double[]{oldin}, 1); organilgan++; }
        blokC = null;
    }

    // ================= urinish natijasi =================
    private double zarbT = -9; private boolean tegdi, zarbPod, zarbHal = true; private double zXato, zY; private int zUch;
    private double tuzOldin, tuzJoy, tuzPod;                      // o'z xatosidan chiqargan tuzatishi (faqat Kei uchun)
    int zarbaTegdi, zarbaOtdi, blokBoldi, blokOtdi;
    private void zarbaKorildi(double t, boolean pod) { zarbT = t; zarbHal = false; tegdi = false; zarbPod = pod; zUch = top.uchish; zKam = koz.kamera; zKor = top.bor && men; zTez = top.vy + top.G * (t - top.t); if (zKor) { zY = top.yDa(t + .05) - menY; zXato = topX(t + .05) - menX; } else zY = zXato = 0; }

    private int oB, oU; private boolean blokUrindi; private String rejaKalit = "";
    private double kutZ = -1; private boolean kutPod, zKor, aniq; private double zTez, zKam;
    private void natijalar(double t) {
        if (kutZ > 0 && t >= kutZ) { zarbaKorildi(t, kutPod); kutZ = -1; }          // o'z buyrug'i o'yinga yetib borgan payt
        if (!zarbHal) {
            // bosishdan keyin to'p yo'nalishi o'zgarib, raqib tomonga tez ketdimi
            aniq = true; if (top.bor && top.uchish != zUch && top.nuqta() >= 3 && top.boshi > zarbT - .12) { tegdi = top.boshi < zarbT + .24 && top.vx > 150; zarbHal = true; }
            else if (t - zarbT > .55) {
                zarbHal = true;                                                    // to'p eski yo'lida tushib ketyaptimi, yo ko'zdan yo'qoldimi (kuchli zarbada ekran chaqnaydi)
                boolean tushyapti = top.uchish == zUch && top.bor && top.oxirgisi() > zarbT + .3;
                tegdi = !tushyapti && Math.abs(zXato) < (zarbPod ? 80 : 55) && Math.abs(zY) < 60; aniq = tushyapti;
                if (zarbPod && tegdi && koz.kamera - zKam < 170) { tegdi = false; aniq = false; }      // to'pni ko'rmadim va kamera ham uning ortidan ketmadi: tegdi deb o'ylamayman
            }
            if (zarbHal && !kuzat) {
                if (tegdi) { zarbaTegdi++; b.ayt("tegdi"); if (!zarbPod && Math.abs(zXato) > 14 && Math.abs(zXato) < 90) tuzJoy = clamp(tuzJoy - zXato * .2, -110, 110); }
                else { zarbaOtdi++; b.ayt(String.format(java.util.Locale.ROOT, "tegmadi (to'p %.0f, %.0f)", zXato, zY)); if (!zarbPod) xatodan(); }
                if (zarbPod) podachadan();
                taj.qiymat("tuzPod", tuzPod); taj.qiymat("tuzOldin", tuzOldin); taj.qiymat("tuzJoy", tuzJoy);
                if (!zarbPod && tegdi && jSak != null && jSakO[3] > 0) taj.qosh(OyinTajriba.SAKRASH, men0(), "", jSak, jSakO, 1);
            }
        }
        // ochko kimga ketdi
        if (jamoa.ochkoBiz != oB || jamoa.ochkoUlar != oU) {
            boolean yutdi = jamoa.ochkoBiz > oB; oB = jamoa.ochkoBiz; oU = jamoa.ochkoUlar;
            for (String k : new java.util.LinkedHashSet<>(qilingan)) taj.natija(k, yutdi);
            qilingan.clear(); b.ayt(yutdi ? "ochko bizga" : "ochko ularga"); biz = ular = 0;
        }
    }
    private final java.util.ArrayList<String> qilingan = new java.util.ArrayList<>();
    private void belgilab(String k) { if (qilingan.size() < 12) qilingan.add(k); }

    /** Podacha: urish payti to'p qo'limdan qancha yuqori yo past edi, shundan keyingi safar necha soniya erta yo kech bosishni biladi. */
    private static final double[] QIDIR = {0, -.06, .06, -.12, .12, -.18, .18};
    private int kormadi;
    private void podachadan() {
        mashqBor++; if (tegdi) mashqTegdi++; String s;
        if (tegdi && !zKor) s = "tegdi";
        else if (zKor && Math.abs(zY) < 320) {
            double q = zY + 8, v = Math.max(150, Math.abs(zTez)), d = zTez > 0 ? -q / v : 0;                 // musbat q: to'p pastda, demak kech bosildi
            d = clamp(d, -.12, .12) * (tegdi || !aniq ? .3 : .7); if (Math.abs(q) < 10) d = 0;
            tuzPod = clamp(tuzPod + d, -.35, .30);
            s = (tegdi ? "tegdi" : aniq ? "tegmadi" : "tegdimi, bilolmadim") + (d < -.012 ? ", kech bosdim, endi ertaroq" : d > .012 ? ", erta bosdim, endi kechroq" : Math.abs(zXato) > 45 ? zXato > 0 ? ", to'p oldinda qoldi" : ", to'p orqada qoldi" : "");
        } else { tuzPod = QIDIR[++kormadi % QIDIR.length]; s = "tegmadi, to'pni ko'rmay qoldim, boshqacha vaqtda bosib ko'raman"; }
        b.ayt("podacha natijasi: " + s + String.format(java.util.Locale.ROOT, " [%.2f]", tuzPod));
    }

    /** To'p tepamdan o'tgan bo'lsa ertaroq, hali baland bo'lsa kechroq sakrash; yonidan o'tsa joyni surish. */
    private void xatodan() {
        if (Math.abs(zXato) > 260 || Math.abs(zY) > 260) return;
        double v = Math.max(120, Math.abs(top.vy));
        if (zY < -30) tuzOldin = clamp(tuzOldin - Math.min(.10, (-zY - 12) / v * .5), -.35, .35); else if (zY > 30) tuzOldin = clamp(tuzOldin + Math.min(.10, (zY - 12) / v * .5), -.35, .35);
        if (Math.abs(zXato) > 34) tuzJoy = clamp(tuzJoy - zXato * .5, -110, 110);
    }

    // ================= qaror (Kei o'ynaganda) =================
    private int yon; private boolean ushlab, blokda; private double sakrash = -1, bosilgan = -9; private boolean podachaniki; private int qadam;
    private double podT; private int podQadam; private OyinTajriba.Javob podJ; private int podK = 1;
    private int reja = -1; private double rejaX, rejaOldin, kuchV = .55, zarV = 1.08, zarY = -10; private int zarK = 2; private int rejaUch = -1; private double rejaT;

    private void yur(int d) { if (d != yon) { yon = d; b.yur(d); } }
    private double borar() { return menX + menVX * kechik; }
    private void bor(double x, double bag) { double d = x - borar(); yur(!men || Math.abs(d) < bag ? 0 : d > 0 ? 1 : -1); }
    private void bos(int k, double s, double t) { buyruq[k] = t; bosilgan = t; b.bos(k, s); }

    private void qaror(double t) {
        if (!kirish.bor && holat == 0) { yur(0); return; }
        if (sakrash >= 0) { havoda(t); return; }
        if (holat == OyinKoz.PODACHA || podQadam >= 1) { podachaQil(t); return; }
        podQadam = 0;
        if (holat == OyinKoz.HAVO) { yur(0); return; }
        if (holat != OyinKoz.YER && holat != OyinKoz.TOR) { yur(0); return; }
        if (!top.bor || !torBilinadi) { if (ushlab && t - blokBosh > 2.5) blokQoy(t, "bo'shatdim"); if (t - bosilgan > 1) yur(0); return; }
        if (topX(t) > 0) { if (mashq) yur(0); else ularda(t); } else bizda(t);
    }

    // ---- to'p bizda ----
    private void bizda(double t) {
        if (ushlab) { if (top.nuqta() > 4) blokQoy(t, "blok kerakmas"); return; }
        double[] v = vaziyat(t); double tl = top.tushish(60), th = top.tushish(zarbaBaland);
        if (reja < 0 && top.nuqta() >= 5 || rejaUch != top.uchish || t - rejaT > .35 && reja >= 0 && reja != SAKRA) rejala(t, v);
        if (reja == SAKRA) {
            if (th < 0) { reja = HECH; return; }
            double x = topX(th), q = th - t - rejaOldin - tuzOldin, kerak = Math.min(x, -14) - rejaX - tuzJoy;
            if (q - kechik <= davr / 2 && q > -.16 && Math.abs(borar() - kerak) < 100) { sakra(t, false); return; }
            if (q < -.16) { reja = HECH; b.ayt("ulgurmadim"); return; }
            bor(kerak, q > .5 ? 14 : 24); return;
        }
        if ((reja == QABULQIL || reja == SIRPAN) && tl > 0) {
            double x = topX(tl), d = x - borar(); OyinTajriba.Javob j = taj.sora(OyinTajriba.QABUL, men0(), "", new double[]{top.vx, top.vy, x - menX});
            double old = j.kuch > .3 ? clamp(j.o[0], .10, .9) : .30;
            if (tl - t - old - kechik <= davr / 2) {
                boolean uzoq = Math.abs(d) > 60; if (Math.abs(d) < 220) { bos(uzoq ? 0 : 1, .12, t); b.ayt(uzoq ? "sirpanish" : "qabul"); } reja = HECH; return;
            }
            bor(x, 18); return;
        }
        joylash(t);
    }

    private void rejala(double t, double[] v) {
        rejaUch = top.uchish; rejaT = t; if (top.nuqta() < 4) { reja = -1; return; }
        double[] u = taj.ulush(OyinTajriba.TANLOV, men0(), "", v, 5); double jami = u[5];
        int e = HECH; for (int i = 1; i < 5; i++) if (u[i] > u[e]) e = i;
        boolean uraman = v[0] == 0 && (v[1] >= 2 || mashq && uchCho < -210) && v[3] > .35 && v[2] < -8 && v[2] > -430 && v[5] < 140;     // sherik ko'tarib berdi
        boolean olaman = !mashq && v[0] == 0 && v[1] < 1 && men && Math.abs(v[5] - menX) < 150 && engYaqinman(v[5]);
        if (jami < .6) e = uraman ? SAKRA : olaman ? QABULQIL : HECH;                          // hali bunaqasini ko'rmagan
        if (e == HECH && uraman) e = SAKRA;                                                    // tayyor to'pni bekor qoldirmaydi
        if (e == HECH && olaman) e = QABULQIL;
        if (e == SAKRA && !(v[0] == 0 && v[3] > .3)) e = HECH;
        if (e == BLOKQIL) e = HECH;
        if ((e == QABULQIL || e == SIRPAN) && !(men && Math.abs(v[5] - menX) < 260)) e = HECH;
        if (e == SAKRA) {
            OyinTajriba.Javob j = taj.sora(OyinTajriba.SAKRASH, men0(), "", new double[]{v[2], uchCho, top.G});
            double k = Math.min(1, j.kuch / .5); double[] a = {1.13, 110, .55, 1.08, 2, -5, 5, 1};
            if (j.o != null) for (int i = 0; i < 8; i++) a[i] += (j.o[i] - a[i]) * k;
            rejaOldin = a[0]; rejaX = a[1]; kuchV = a[2] > .2 ? a[2] : .55; zarV = clamp(a[3], .8, 1.5); zarY = a[5]; zarK = zarbaTuri();
        }
        if (e != reja) b.ayt(new String[]{"kutaman", "zarbaga tayyorlanaman", "qabulga boraman", "sirpanaman", "blok"}[e]);
        reja = e;
    }

    /** To'r oldida nechta to'suvchi bor va shunda nima ko'proq ish bergan: kuchli zarba yoki aldash. */
    private int zarbaTuri() {
        int n = 0; for (OyinJamoa.Odam o : jamoa.odam) if (o.x > torW + 4 && o.x < torW + 95) n++;
        rejaKalit = jamoa.raqibJamoa + "tosiq" + Math.min(2, n);
        double z = taj.foyda(rejaKalit + "zarba", .62, 4), f = taj.foyda(rejaKalit + "aldash", n >= 2 ? .5 : .4, 4);
        return f > z ? 1 : 2;
    }
    private boolean engYaqinman(double x) {
        for (OyinJamoa.Odam o : jamoa.odam) if (o.nom != null && o.nom != jamoa.menNom && o.x < torW && Math.abs(o.x - torW - x) + 20 < Math.abs(menX - x)) return false;
        return true;
    }

    // ---- to'p ularda ----
    private double blokBosh;
    private void ularda(double t) {
        if (holat == OyinKoz.TOR || ushlab) {
            OyinJamoa.Odam h = uradigan(t); String kim = h == null || h.nom == null ? "" : h.nom.ism;
            if (!ushlab) {
                if (t - bosilgan > .6 && blokmi(kim)) { ushlab = true; blokBosh = bosilgan = t; buyruq[1] = t; b.ushla(1); yur(0); b.ayt("blokka tayyor" + (kim.isEmpty() ? "" : ": " + kim)); return; }
                if (!blokmi(kim)) { joylash(t); return; }
                yur(0); return;
            }
            double zv = zarbaVaqti(t, kim); if (zv < 0) return;
            OyinTajriba.Javob j = taj.sora(OyinTajriba.BLOK, men0(), kim, new double[]{uchX, uchCho, uchVaqt});
            double old = j.kuch > .25 ? clamp(j.o[0], .05, .8) : .40;
            if (zv - t - old - kechik <= davr / 2) { blokUrindi = true; belgilab(kim + "blok"); blokQoy(t, "blok" + (kim.isEmpty() ? "" : ": " + kim)); }
            return;
        }
        if (t - bosilgan < .3) return;
        joylash(t);
    }
    private void blokQoy(double t, String s) { ushlab = false; b.qoy(); bosilgan = t; b.ayt(s); }

    /** Kim uradi: to'p zarba balandligiga tushadigan joyga eng yaqin raqib. */
    private OyinJamoa.Odam uradigan(double t) { double th = top.tushish(ularBaland); return th < 0 ? null : jamoa.yaqin(top.xDa(th), true, torW, 190); }

    /** Shu o'yinchi to'pni qachon uradi: uning oldingi hujumlaridan. */
    private double zarbaVaqti(double t, String kim) {
        if (top.nuqta() < 5) return -1;
        double th = top.tushish(ularBaland), x = th < 0 ? topX(t) : topX(th); if (th < 0 || x < 5 || x > 620) return -1;
        if (ular < 2) return -1;
        OyinTajriba.Javob j = taj.sora(OyinTajriba.HUJUM, "", kim, new double[]{uchCho, uchVaqt, uchX});
        double k = Math.min(1, j.kuch / .8); return j.o == null ? th : th + (uchBoshi + j.o[0] - th) * k;
    }
    /** Shu raqibga qarshi blok foyda beryaptimi yoki orqada kutgan yaxshimi. */
    private boolean blokmi(String kim) { return taj.foyda(kim + "blok", .6, 5) + .12 >= taj.foyda(kim + "orqada", .45, 5); }

    /** Bo'sh paytda qayerda turish: Gojo shunday vaziyatda qayerda bo'lgan bo'lsa. */
    private void joylash(double t) {
        double[] c = yurishVaziyat(t); OyinTajriba.Javob j = taj.sora(OyinTajriba.YURISH, men0(), "", c); boolean u = c[0] == 1; double x;
        double oddiy = u ? -14 : biz >= 1 ? -200 : clamp(menX, -420, -120);
        x = j.kuch > .4 ? j.o[0] : oddiy;
        if (u && ular >= 1 && blokmi("")) x = Math.max(x, -30);
        if (x > -34) { yur(menX > -22 ? 0 : 1); return; }
        bor(x, 26);
    }

    // ---- podacha ----
    private double podHold, podSak, podKuch, podZar;
    private void podachaQil(double t) {
        double d = t - holatdan;
        if (podQadam == 0) {
            biz = ular = 0; reja = -1; sakrash = -1; if (ushlab) blokQoy(t, "");
            OyinTajriba.Javob j = podK == 1 ? taj.sora(OyinTajriba.PODACHA, men0(), "", new double[]{1}) : null; double[] a = {.70, .53, .55, 1.08, -560};
            if (j != null && j.o != null && j.kuch > .3) for (int i = 0; i < 4; i++) if (j.o[i] > 0) a[i] = j.o[i];
            podHold = clamp(a[0], .4, 1.2); podSak = clamp(a[1], .3, 1.2); podKuch = clamp(a[2], .3, .9); podZar = clamp(a[3], .8, 1.5);
            if (d < .35) yur(0); else if (d < .75) yur(-1); else { yur(0); if (d > .95) { podQadam = 1; ushlab = true; podT = t; buyruq[1] = t; b.ushla(1); b.ayt("podacha"); belgilab(jamoa.raqibJamoa + "podacha"); } }
        }
        else if (podQadam == 1 && t - podT >= podHold - davr / 2) { podQadam = 2; ushlab = false; b.qoy(); podT = t; }
        else if (podQadam == 2 && t - podT >= podSak - davr / 2) { podQadam = 0; kuchV = podKuch; zarV = podZar + tuzPod; zarY = -5; zarK = 2; sakra(t, true); }
    }

    // ---- sakrash va zarba ----
    private void sakra(double t, boolean pod) { sakrash = t; podachaniki = pod; qadam = 0; yur(1); bos(2, .10, t); b.ayt(pod ? "podachaga sakrash" : "zarbaga sakrash"); }

    private void havoda(double t) {
        double d = t - sakrash;                                                      // buyruqlar orasidagi vaqt: kechikish ikkalasida bir xil
        if (qadam == 0 && d >= kuchV - davr / 2) { qadam = 1; bos(2, .10, t); b.ayt("kuchlanish"); }
        if (qadam < 2 && !podachaniki && top.bor && men && torBilinadi && d > .15) {      // havoda ham to'pga qarab yuradi
            double q = Math.max(.02, zarV + .05 - d), f = topX(t + kechik + q) - (menX + menVX * Math.min(.25, q));
            yur(f < -28 ? 0 : 1);
        }
        if (qadam == 1 && d > zarV - .28) {
            double k = kechik + .05; boolean tay = false;
            if (top.bor && men && torBilinadi) { double y = top.yDa(t + k) - (menY + menV * k); tay = top.vy + top.G * k > 0 && y >= zarY - 8 && Math.abs(topX(t + k) - menX - menVX * k) < 80; }
            if (tay && d > zarV - .16 || d >= zarV + (podachaniki || !top.bor ? 0 : .16) - davr / 2) {
                qadam = 2; bos(zarK, .08, t); kutZ = t + kechik; kutPod = podachaniki; b.ayt(zarK == 1 ? "aldash" : tay ? "zarba" : "zarba (vaqt bo'yicha)");
                if (!podachaniki) belgilab(rejaKalit + (zarK == 1 ? "aldash" : "zarba"));
            }
        }
        if (d > zarV + .5 || d > .95 && (holat == OyinKoz.YER || holat == OyinKoz.TOR) && t - holatdan < .3) { sakrash = -1; bosilgan = t; biz = 0; reja = -1; yur(0); }
    }

    /** Jurnal uchun bir qator: Kei hozir nimani ko'ryapti. */
    String holatMatn() {
        StringBuilder s = new StringBuilder("= ").append(new String[]{"?", "yer", "tor", "havo", "podacha"}[Math.min(4, Math.max(0, holatTartib()))]);
        s.append(men ? String.format(java.util.Locale.ROOT, " men %.0f", menX) : " men yo'q").append(torBilinadi ? "" : " to'r yo'q");
        s.append(top.bor ? String.format(java.util.Locale.ROOT, " to'p %.0f,%.0f v%.0f,%.0f n%d", topX(top.t), top.y, top.vx, top.vy, top.nuqta()) : " to'p yo'q").append(" biz").append(biz).append(" ular").append(ular);
        for (OyinJamoa.Odam o : jamoa.odam) if (o.nom != null && torBilinadi) s.append(' ').append(o.nom == jamoa.menNom ? "*" : "").append(o.nom.ism).append(Math.round(o.x - torW));
        return s.toString();
    }
    private int holatTartib() { return holat == OyinKoz.YER ? 1 : holat == OyinKoz.TOR ? 2 : holat == OyinKoz.HAVO ? 3 : holat == OyinKoz.PODACHA ? 4 : 0; }

    String xulosa() { return String.format(java.util.Locale.ROOT, "zarba %d/%d", zarbaTegdi, zarbaTegdi + zarbaOtdi); }
}
