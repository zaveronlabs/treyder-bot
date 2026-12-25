package uz.zaveron.yodla;

/**
 * Kei'ning The Spike'dagi qarorlari: podacha, to'siq (blok), zarba va qabul.
 * Vaqtlar Gojo o'ynagan videolardan o'lchangan. Android'ga bog'liq emas.
 */
final class OyinMiya {
    interface Barmoq {
        void yur(int d);                 // joystik: -1 chap, 0 qo'yib yuborish, 1 o'ng
        void bos(int tugma, double s);   // 0 chap, 1 o'rta, 2 o'ng tugmani s soniya bosish
        void ushla(int tugma);           // bosib turish
        void qoy();                      // bosib turilganini qo'yib yuborish
        void ayt(String s);              // jurnal
    }

    // ---- Gojo'ning vaqtlari (soniya) ----
    double podachaKuch = .70, podachaSakra = .53, kuchlan = .55, sakrashZarba = 1.13, blokOldin = .40;
    double kechik = .06;                 // ko'rishdan bosishgacha ketadigan vaqt
    double zarbaBaland = -222;           // to'pga tegadigan balandlik
    double yugurish = 160;               // sakrash bosilgandan zarbagacha oldinga siljish

    final OyinKoz koz = new OyinKoz();
    final OyinTop top = new OyinTop();
    private final Barmoq b;
    int holat = OyinKoz.NOMALUM; double holatdan;
    private int xom; private int xomN;
    private boolean torBilinadi; private double torW;
    double menX = -200, menY, menV; boolean men; private double menT;
    int biz, ular;                       // shu hujumda har tomonning teginishlari
    private double oxTegish = -9; private int oxUchish = -1; private boolean hisoblandi;
    private double podacha = -1, sakrash = -1, zarba = -1, qabul = -9, bosilgan = -9; private int qadam; private boolean ushlab, podachaniki;
    private int yon;
    double oxHolat;

    OyinMiya(Barmoq b) { this.b = b; }

    /** Barmoq uzilib qoldi (Gojo ekranga tegdi): hammasini qaytadan boshlaymiz. */
    void uzildi() { yon = 0; ushlab = false; sakrash = podacha = -1; qadam = 0; }
    void yangi() { uzildi(); koz.qayta(); top.tozala(); torBilinadi = men = false; biz = ular = 0; holat = xom = 0; xomN = 0; oxHolat = 0; }

    void kadr(double t) {
        koz.kor(); top.kadr(koz, t);
        if (oldT > 0 && t > oldT && t - oldT < .3) davr += (t - oldT - davr) * .1;
        oldT = t;
        holatniTop(t); joylar(t); teginish();
        qaror(t);
    }

    // ---- ekranda nima bor ----
    private void holatniTop(double t) {
        int h = OyinNaqsh.top(koz.tugma[0], koz.tugma[1]);
        if (h == xom) xomN++; else { xom = h; xomN = 1; xomT = t; }
        if (xomN >= 2 && h != holat && (h != 0 || xomN >= 6)) { olch(holat, h); holat = h; holatdan = t; }
        if (holat != 0) oxHolat = t;
    }

    /** Haqiqiy kechikish: buyruqdan natija ekranda ko'ringuncha (o'yinning o'z vaqti chiqarib tashlanadi). Har podachada aniqlashadi. */
    private double otildi = -9, davr = .033, oldT, xomT; double olchangan = -1;
    private void olch(int eski, int yangi) {
        double v;
        if (eski == OyinKoz.PODACHA && yangi == OyinKoz.YER && xomT - otildi < 1.2) v = xomT - otildi - OCHILISH;
        else if (yangi == OyinKoz.HAVO && podachaniki && sakrash >= 0 && xomT - sakrash > .4 && xomT - sakrash < 1.2) v = xomT - sakrash - KOTARILISH;
        else return;
        v -= davr / 2 - .017;
        if (v < -.06 || v > .45) return;
        v = Math.max(.02, v);
        olchangan = olchangan < 0 ? v : olchangan + (v - olchangan) * .4;
        kechik = Math.min(.40, olchangan);
    }
    static final double OCHILISH = .44, KOTARILISH = .61;      // Gojo'ning 9 ta podachasidan o'lchangan

    private void joylar(double t) {
        if (koz.torBor) {
            double w = koz.torX + koz.kamera;
            torW = !torBilinadi || Math.abs(w - torW) > 25 ? w : torW + (w - torW) * .4; torBilinadi = true;
        }
        if (koz.menBor) {
            double x = koz.menX + koz.kamera - torW, y = koz.menY - koz.pol, d = t - menT;
            if (men && d > 0 && d < .2) { menV += ((y - menY) / d - menV) * .5; menVX += (Math.max(-900, Math.min(900, (x - menX) / d)) - menVX) * .6; } else menV = menVX = 0;
            menX = x; menY = y; menT = t; men = true;
        } else if (t - menT > .6) men = false;
    }

    private double topX(double t) { return top.xDa(t) - torW; }

    private void teginish() {
        if (!top.bor || !torBilinadi) return;
        if (top.uchish != oxUchish) { oxUchish = top.uchish; hisoblandi = false; }
        if (hisoblandi || top.nuqta() < 3) return;
        hisoblandi = true;
        if (top.boshi - oxTegish < .3) return;
        oxTegish = top.boshi;
        double x = top.x - torW, v0 = top.vy;
        if (x < 0) { ular = 0; if (v0 < -120 && x > -900) { biz++; b.ayt("bizda " + biz + "-teginish"); } }
        else { biz = 0; if (v0 < -120) { if (ular++ == 0) ularT = top.boshi; b.ayt("ularda " + ular + "-teginish"); } }
    }

    private void yur(int d) { if (d != yon) { yon = d; b.yur(d); } }

    /** Barmoq kechikkani uchun: buyruq yetib borguncha qayerda bo'laman. */
    private double borar() { return menX + menVX * kechik; }
    private double menVX;

    private void bor(double x, double bag) { double d = x - borar(); yur(!men || Math.abs(d) < bag ? 0 : d > 0 ? 1 : -1); }

    // ---- qaror ----
    private void qaror(double t) {
        if (sakrash >= 0 && holat == OyinKoz.PODACHA) { if (t - sakrash < .75) havoda(t); else { sakrash = -1; podacha = -1; holatdan = t; yur(0); } return; }
        if (holat == OyinKoz.PODACHA) { podachaQil(t); return; }
        if (podacha >= 0) {                       // to'p tashlandi, sakrash vaqtini kutyapmiz
            if (ushlab) { ushlab = false; b.qoy(); }
            if (t - podacha > 1.4) podacha = -1;
            else if (t - podacha >= podachaSakra - davr / 2) { podacha = -1; podachaniki = true; sakra(t); return; }
            else return;
        }
        if (sakrash >= 0) { havoda(t); return; }
        if (holat == OyinKoz.TOR || ushlab) { blok(t); return; }
        if (holat != OyinKoz.YER) { yur(0); return; }
        if (!top.bor) { if (t - bosilgan > 1.2) yur(0); return; }
        double x = topX(t);
        if (x > 0 || top.vx > 250 && biz >= 3) { if (t - bosilgan > .3) yur(1); return; }   // to'p ularda: to'rga, blokka
        // to'p bizda
        double tc = top.tushish(zarbaBaland), xc = tc < 0 ? 0 : topX(tc);
        if (biz >= 2 && tc > 0 && xc < -12 && xc > -420 && top.nuqta() >= 5) {
            double q = tc - t - sakrashZarba - kechik, kerak = Math.min(xc, -40) - yugurish;
            if (q > -.12) {
                if (q <= .02 && Math.abs(borar() - kerak) < 95) { podachaniki = false; sakra(t); return; }
                bor(kerak, 16); return;
            }
        }
        double tl = top.tushish(60), xl = tl < 0 ? 999 : topX(tl);
        if (biz == 0 && tl > 0 && xl < 0 && Math.abs(xl - menX) < 210 && t - qabul > 1) {      // yaqinimga tushyapti: qabul
            if (tl - t < .30 + kechik && Math.abs(xl - menX) < 90) { yur(0); b.bos(1, .12); qabul = bosilgan = t; b.ayt("qabul"); }
            else bor(xl, 22);
            return;
        }
        if (biz >= 1) bor(-200, 24); else yur(0);
    }

    private void podachaQil(double t) {
        sakrash = -1; biz = ular = 0;
        double d = t - holatdan;
        if (podacha < 0) { podacha = 0; qadam = 0; ushlab = false; }
        if (qadam == 0) { if (d < .35) yur(0); else if (d < .75) yur(-1); else { yur(0); if (d > .9) { qadam = 1; ushlab = true; b.ushla(1); podacha = t; b.ayt("podacha"); } } }
        else if (qadam == 1 && t - podacha >= podachaKuch) { qadam = 2; ushlab = false; b.qoy(); podacha = otildi = t; }
        else if (qadam == 2 && t - podacha >= podachaSakra - davr / 2) { podacha = -1; podachaniki = true; sakra(t); }
        else if (qadam == 2 && t - podacha > 2.5) { qadam = 0; holatdan = t; podacha = -1; }
    }

    private void sakra(double t) { sakrash = t; zarba = -1; qadam = 0; yur(1); b.bos(2, .10); bosilgan = t; b.ayt(podachaniki ? "podachaga sakrash" : "zarbaga sakrash"); }

    private void havoda(double t) {
        double d = t - sakrash;
        if (qadam == 0 && d >= kuchlan - davr / 2) { qadam = 1; b.bos(2, .10); b.ayt("kuchlanish"); }
        if (qadam == 1 && d > .85) {
            double k = .10 + kechik; boolean tay = false;
            if (top.bor && men) tay = top.yDa(t + k) >= menY + menV * k - 8 && Math.abs(topX(t + k) - menX) < 70;
            if (tay && d > .9 || d > (podachaniki ? 1.08 : 1.32) - davr / 2) { qadam = 2; b.bos(2, .08); b.ayt((tay ? "zarba" : "zarba (vaqt bo'yicha)")); }
        }
        if (d > 1.55 || d > .95 && holat == OyinKoz.YER && t - holatdan < .3) { sakrash = -1; bosilgan = t; biz = 0; yur(0); }
    }

    private void blok(double t) {
        if (!top.bor || topX(t) < -30) {
            if (ushlab && top.bor && top.nuqta() > 4 && t - bosilgan > .4) { ushlab = false; b.qoy(); bosilgan = t; }
            if (!ushlab) { if (top.bor && biz >= 1) bor(-200, 24); else yur(0); }
            return;
        }
        if (!ushlab && holat == OyinKoz.TOR && t - bosilgan > .6) { ushlab = true; b.ushla(1); yur(0); bosilgan = t; b.ayt("blokka tayyor"); return; }
        if (!ushlab) return;
        double tc = top.tushish(ularBaland);
        double xc = tc > 0 ? topX(tc) : -1;
        boolean pas = ular >= 2 || ular == 1 && top.nuqta() >= 9 && t - ularT > .75;   // ikkinchi teginish ko'rinmay qolishi mumkin
        if (pas && xc > 25 && xc < 700 && top.nuqta() >= 6 && tc - t <= blokOldin + kechik) { ushlab = false; b.qoy(); bosilgan = t; b.ayt("blok"); }
    }
    private double ularT = -9;
    double ularBaland = -200;            // raqib to'pni uradigan balandlik
}
