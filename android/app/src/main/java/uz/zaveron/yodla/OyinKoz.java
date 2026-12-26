package uz.zaveron.yodla;

/**
 * Kei'ning o'yindagi ko'zi: The Spike ekranidan (1280x576) to'p, to'r, o'yinchi, tushish halqasi va
 * tugmalar holatini topadi. Android'ga bog'liq emas, shuning uchun video kadrlarida ham sinaladi.
 */
final class OyinKoz {
    static final int W = 1280, H = 576;
    static final int NOMALUM = 0, YER = 1, TOR = 2, HAVO = 3, BLOK = 4, PODACHA = 5;

    /** Kadr: 0xRRGGBB (yuqori bayt ahamiyatsiz). */
    int[] p = new int[W * H];

    // ---- natija ----
    int polY = -1;                 // devor tagi, tik siljishni o'lchash uchun
    double pol;                    // shuning aniqroq (kasr) qiymati
    double kamera;                 // kameraning yig'ilgan yon siljishi (dunyo x = ekran x + kamera)
    int siljish;                   // oxirgi kadrdagi siljish
    boolean torBor; double torX;   // to'r ustuni
    boolean menBor; double menX, menY;
    boolean halqaBor; double halqaX, halqaY;
    int nTop; final double[] topX = new double[24], topY = new double[24], topB = new double[24];
    int oqX = -1;                  // to'p ekrandan chiqib ketganda tepadagi oq belgi
    final float[][] tugma = new float[3][N * N];

    static final int N = 16;
    static final int[] TX = {949, 1069, 1187};
    static final int TY = 488;

    private final int[] st = new int[4096];
    private final byte[] m = new byte[W * H];
    private float[] eski, yangi = new float[W * 3];
    private boolean eskiBor;

    private int[] namuna; boolean takror;          // ekran yangilanmagan, eski kadrning o'zi keldi
    private boolean takrormi() {
        int k = 0, n = 0; boolean b = namuna != null; if (!b) namuna = new int[1500];
        for (int i = 0; i < 1500; i++) { int c = p[(i * 487 + 211) % (W * 430)]; int e = namuna[i]; namuna[i] = c; n++; if (Math.abs(r(c) - r(e)) + Math.abs(g(c) - g(e)) + Math.abs(b(c) - b(e)) > 9) k++; }
        return b && k <= 4;
    }

    void kor() {
        takror = takrormi(); if (takror) { siljish = 0; return; }
        pol(); surish(); tor(); men(); toplar(); nur(); belgi(); halqa(); tugmalar();
    }

    void qayta() { eskiBor = false; kamera = 0; maslahat = -1; }

    private static int r(int c) { return c >> 16 & 255; }
    private static int g(int c) { return c >> 8 & 255; }
    private static int b(int c) { return c & 255; }

    private static boolean polKok(int c) {
        int r = r(c), g = g(c), b = b(c);
        return b - r > 85 && b - g > 35 && b > 120 && r < 95 || tunPol(c);
    }
    /** O'yin ba'zan zalni qorong'i qiladi: ranglar o'sha, faqat to'rt baravar xira. */
    private static boolean tunPol(int c) {
        int r = r(c), g = g(c), b = b(c);
        return b >= 36 && b <= 120 && r * 100 < b * 38 && g * 100 > b * 55 && g * 100 < b * 74;
    }
    private static boolean tunHoshiya(int r, int g, int b) {
        return r >= 34 && r <= 130 && r >= g - 1 && g > b && r - b >= 4 && (r - b) * 100 < r * 50;
    }
    boolean tun;                   // zal qorong'imi

    boolean oynaBor;               // o'yin tugmalari ko'rinib turibdi
    boolean taxminiy; private int polYoq; private double maslahat = -1;
    /** Ismlar qatori: podachada kamera uzoqroq (pol + 84), o'yinda yaqinroq (pol + 105). */
    void ismQatori(int q) { if (q < 400 || q > 462) return; double v = q - Math.max(80, Math.min(108, 84 + (q - 412) * .64)); maslahat = maslahat < 0 ? v : maslahat + (v - maslahat) * .3; }

    private void pol() {
        int[] ovoz = new int[H];
        for (int x = 130; x < W - 10; x += 12) {
            for (int y = 290; y < 420; y++) {
                int c = p[y * W + x], r = r(c), g = g(c), b = b(c);
                boolean xira = tunHoshiya(r, g, b);
                if (r > 130 && r >= g && g > b && r - b > 18 && r - b < 80 || xira && tunPol(p[(y + 9) * W + x])) {
                    int q = 0;
                    for (int k = 5; k < 14; k++) if (polKok(p[(y + k) * W + x])) q++;
                    if (q >= 8 && !polKok(p[(y + 1) * W + x])) { ovoz[y]++; }
                }
            }
        }
        int eng = 0, qayer = -1;
        for (int y = 291; y < 419; y++) {
            int v = ovoz[y - 1] + ovoz[y] + ovoz[y + 1];
            if (v > eng) { eng = v; qayer = y; }
        }
        polY = eng >= 14 ? qayer : -1; boolean edi = taxminiy; taxminiy = false;
        if (polY > 0) polYoq = 0; else if (oynaBor) polYoq++;
        // Boshqa rangli zal: pol chizig'ini ismlar qatoridan bilamiz, u ham bo'lmasa odatdagi joyida deb olamiz
        if (polY < 0 && polYoq > 45) {
            taxminiy = true; if (!edi) { eskiBor = false; tun = false; pol = maslahat > 0 ? maslahat : 333; }
            if (maslahat > 0) pol += (maslahat - pol) * .25;
            polY = (int) Math.round(pol);
        } else if (polY > 0) {
            double a = 0, s = 0;
            for (int y = Math.max(0, qayer - 3); y <= qayer + 3; y++) { a += ovoz[y] * y; s += ovoz[y]; }
            pol = a / s;
            int xira = 0, hammasi = 0;
            for (int x = 130; x < W - 10; x += 12) { int c = p[(qayer + 12) * W + x]; if (polKok(c)) { hammasi++; if (b(c) < 90) xira++; } }
            boolean endi = xira * 2 > hammasi;
            if (endi != tun) { tun = endi; eskiBor = false; }
        }
    }

    /** Orqa devor naqshi bo'yicha kamera qancha surilganini topadi. */
    private void surish() {
        siljish = 0;
        if (polY < 0) { eskiBor = false; return; }
        int[] q = {polY - 26, polY - 78, polY - 150};
        for (int k = 0; k < 3; k++) for (int x = 0; x < W; x++) {
            float s = 0;
            for (int d = 0; d < 4; d++) { int c = p[(q[k] + d * 2) * W + x]; s += r(c) - b(c) + .5f * g(c); }
            yangi[k * W + x] = tun ? s : s / 4;
        }
        if (eskiBor) {
            float eng = Float.MAX_VALUE; int bd = 0;
            for (int d = -44; d <= 44; d++) {
                float s = 0; int n = 0;
                for (int k = 0; k < 3; k++) for (int x = 140; x < W - 60; x += 3) {
                    int z = x + d;
                    if (z < 110 || z >= W) continue;
                    float a = Math.abs(yangi[k * W + x] - eski[k * W + z]);
                    s += a > 45 ? 45 : a; n++;
                }
                s = s / n + Math.abs(d) * .01f;
                if (s < eng) { eng = s; bd = d; }
            }
            siljish = bd; kamera += bd;
        }
        float[] t = eski == null ? new float[W * 3] : eski; eski = yangi; yangi = t; eskiBor = true;
    }

    private void tor() {
        torBor = false;
        int a = Math.max(polY < 0 ? 400 : polY + 55, 390), z = Math.min(a + 95, H - 30), run = 0;
        double eng = 0;
        for (int x = 4; x < W; x++) {
            int n = 0;
            for (int y = a; y < z; y += 3) {
                int c = p[y * W + x], r = r(c), g = g(c), b = b(c);
                if (r < 60 && b - g > 32 && b - r > 60 && g < 108 && b < 185) n++;
            }
            boolean ha = n * 3 > (z - a) * .8;
            if (ha) run++;
            if (!ha || x == W - 1) {
                if (run >= 12 && run <= 27 && run > eng) { eng = run; torBor = true; torX = x - run / 2.0 - .5; }
                run = 0;
            }
        }
        if (!torBor) torUmumiy(Math.max(392, polY < 0 ? 392 : polY + 46), 446);
    }

    private final int[] ur = new int[W], ug = new int[W], ub = new int[W]; private final boolean[] tekis = new boolean[W];
    /** Boshqa zal: ustun rangi har xil, lekin u doim tik, bir tekis va ikki yonidagi poldan ajralib turadi. */
    private void torUmumiy(int a, int z) {
        if (z - a < 30) return;
        for (int x = 0; x < W; x++) {
            int r = 0, g = 0, b = 0, n = 0;
            for (int y = a; y < z; y += 3) { int c = p[y * W + x]; r += r(c); g += g(c); b += b(c); n++; }
            r /= n; g /= n; b /= n; int yomon = 0;
            for (int y = a; y < z; y += 3) { int c = p[y * W + x]; if (Math.abs(r(c) - r) + Math.abs(g(c) - g) + Math.abs(b(c) - b) > 48) yomon++; }
            ur[x] = r; ug[x] = g; ub[x] = b; tekis[x] = yomon <= 1 && Math.min(r, Math.min(g, b)) < 190;
        }
        int bosh = -1; double eng = 60;
        for (int x = 30; x < W - 30; x++) {
            boolean ulan = tekis[x] && bosh >= 0 && farq(x, bosh + (x - bosh) / 2) < 50;
            if (ulan) continue;
            if (bosh >= 0) {
                int en = x - bosh;
                if (en >= 12 && en <= 28) {
                    int o = bosh + en / 2, l = bosh - 9, q = x + 8;
                    double f = Math.min(farq(o, l), farq(o, q));
                    if (farq(l, q) < 60 && f > eng) { eng = f; torBor = true; torX = bosh + en / 2.0 - .5; }
                }
            }
            bosh = tekis[x] ? x : -1;
        }
    }
    private int farq(int a, int b) { return Math.abs(ur[a] - ur[b]) + Math.abs(ug[a] - ug[b]) + Math.abs(ub[a] - ub[b]); }

    // ---- dog'lar ----
    private int bn, bx0, bx1, by0, by1; private double bsx, bsy;
    private void dog(int s, byte tur) {
        int k = 0; st[k++] = s; m[s] = 0;
        bn = 0; bx0 = W; bx1 = 0; by0 = H; by1 = 0; bsx = bsy = 0;
        while (k > 0) {
            int i = st[--k], x = i % W, y = i / W;
            bn++; bsx += x; bsy += y;
            if (x < bx0) bx0 = x; if (x > bx1) bx1 = x; if (y < by0) by0 = y; if (y > by1) by1 = y;
            for (int d = 0; d < 4; d++) {
                int nx = x + (d == 0 ? 1 : d == 1 ? -1 : 0), ny = y + (d == 2 ? 1 : d == 3 ? -1 : 0);
                if (nx < 0 || ny < 0 || nx >= W || ny >= H) continue;
                int j = ny * W + nx;
                if (m[j] == tur && k < st.length) { m[j] = 0; st[k++] = j; }
            }
        }
        bsx /= bn; bsy /= bn;
    }

    static volatile int panelX, panelY;     // o'rgatish paneli chap tepada shu joygacha yopib turadi
    private static boolean uiJoy(int x, int y) {
        return x < panelX && y < panelY || y < 78 && x > 340 && x < 950 || y < 92 && x > 1020 || x < 104 && y > 130 && y < 372
            || y > 430 && x > 880 || y > 440 && x < 325;
    }

    private double yulduzX, yulduzY; private boolean yulduz;
    private int oldMen; private double oldX, oldY;
    private void men() {
        menBor = false; yulduz = false;
        int eng = 0;
        for (int i = 0; i < W * 470; i++) {
            int c = p[i], r = r(c), g = g(c), b = b(c);
            m[i] = (byte) (b > 205 && b - r > 48 && r > 95 && r < 185 && g > 150 && g < 216 && g - r > 14 && b - g > 18 ? 1
                : r > 195 && g > 215 && b < 130 && g - b > 110 && g >= r - 4 ? 2 : 0);
        }
        for (int i = 0; i < W * 470; i++) if (m[i] == 2) {
            dog(i, (byte) 2);
            int w = bx1 - bx0 + 1, h = by1 - by0 + 1;
            if (by0 < 66 && bsx > 550 && bsx < 730) continue;
            if (bn >= 24 && bn <= 170 && w >= 7 && w <= 21 && h >= 7 && h <= 24 && bn < w * h * .72 && bn > eng) {
                eng = bn; yulduz = true; yulduzX = bsx; yulduzY = bsy;
            }
        }
        double ball = 0;
        for (int i = 0; i < W * 470; i++) if (m[i] == 1) {
            dog(i, (byte) 1);
            int w = bx1 - bx0 + 1, h = by1 - by0 + 1;
            if (bn < 14 || bn > 130 || w < 5 || w > 24 || h < 4 || h > 17) continue;
            // «V»: pastki uchi o'rtada, tepasi ikki chetda
            if (by1 < 48 && bsx > 340 && bsx < 950 || bsx < 104 && bsy > 130 && bsy < 310) continue;
            double o = (bx0 + bx1) / 2.0, q = 1 + Math.min(bn, 80) / 80.0;
            if (Math.abs(bsx - o) > 3) q -= .6;
            int tepaOrta = 0;
            for (int x = (int) o - 1; x <= o + 1; x++) { int c = p[by0 * W + x]; if (b(c) > 222 && b(c) - r(c) > 58) tepaOrta++; }
            if (tepaOrta > 0) q -= .5;
            if (yulduz) { double d = Math.hypot(Math.abs(bsx - yulduzX) - 20, bsy - yulduzY + 6); q += d < 9 ? 2 : -1; }
            if (bn < 30) q -= .3;
            if (oldMen > 0) { double d = Math.hypot(bsx + kamera - oldX, (bsy - pol - oldY) * .7); q += d < 30 + 14 * oldMen ? .6 : d > 160 ? -.5 : 0; }
            if (q > ball) { ball = q; menBor = true; menX = o; menY = by1; }
        }
        if (yulduz && ball < 1.8) { menBor = true; menX = yulduzX - 20; menY = yulduzY; }
        else if (ball < 1.05) menBor = false;
        if (menBor) { oldMen = 1; oldX = menX + kamera; oldY = menY - pol; } else if (oldMen > 0 && ++oldMen > 25) oldMen = 0;
    }

    private void toplar() {
        nTop = 0;
        int past = polY < 0 ? 400 : polY + 100;
        for (int i = 0; i < W * past; i++) {
            int c = p[i], r = r(c), g = g(c), b = b(c), mn = Math.min(r, Math.min(g, b)), mx = Math.max(r, Math.max(g, b));
            m[i] = (byte) (mn > 158 && mx - mn < 40 ? 3 : 0);
        }
        for (int i = 0; i < W * past; i++) if (m[i] == 3) {
            dog(i, (byte) 3);
            int w = bx1 - bx0 + 1, h = by1 - by0 + 1;
            if (bn < 45 || bn > 260 || w < 8 || w > 24 || h < 6 || h > 24) continue;
            double cx = (bx0 + bx1) / 2.0, cy = (by0 + by1) / 2.0;
            boolean tablo = cy < 78 && cx > 340 && cx < 950;
            if (!tablo && uiJoy((int) cx, (int) cy)) continue;
            double tol = bn / (double) (w * h);
            if (tol < .42) continue;
            // atrofi oq bo'lmasligi, ichida yoki chetida qizil bo'lishi kerak
            int oq = 0, qiz = 0, n = 0;
            for (int k = 0; k < 24; k++) {
                int x = (int) (cx + 12 * Math.cos(k * Math.PI / 12)), y = (int) (cy + 12 * Math.sin(k * Math.PI / 12));
                if (x < 0 || y < 0 || x >= W || y >= H) continue;
                int c = p[y * W + x]; n++;
                if (Math.min(r(c), Math.min(g(c), b(c))) > 150) oq++;
            }
            for (int y = Math.max(0, by0 - 2); y <= Math.min(H - 1, by1 + 2); y++)
                for (int x = Math.max(0, bx0 - 2); x <= Math.min(W - 1, bx1 + 2); x++) {
                    int c = p[y * W + x]; if (r(c) > 120 && r(c) - g(c) > 45 && r(c) - b(c) > 35) qiz++;
                }
            double q = 1 - oq * 1.6 / Math.max(1, n) + Math.min(qiz, 30) / 30.0 - Math.abs(w - h) * .05 - Math.abs(w - 13) * .04;
            if (tablo) q -= .35;
            if (q < .55 || nTop >= topX.length) continue;
            topX[nTop] = cx; topY[nTop] = cy; topB[nTop++] = q;
        }
    }

    private final int[] kat = new int[160 * 60];
    /** Maxsus uzatmada to'p oq-binafsha nur ichida uchadi. */
    boolean nurBor;
    private void nur() {
        nurBor = false;
        java.util.Arrays.fill(kat, 0);
        for (int y = 0; y < 330; y++) for (int x = 0; x < W; x++) {
            int c = p[y * W + x], g = g(c);
            if (r(c) > 198 && b(c) > 208 && g > 170 && b(c) - g > 7 && r(c) - g > 4) kat[(y >> 3) * 160 + (x >> 3)]++;
        }
        int eng = 0, bx = 0, by = 0;
        for (int y = 0; y < 38; y++) for (int x = 0; x < 155; x++) {
            int s = 0; for (int j = 0; j < 5; j++) for (int i = 0; i < 5; i++) s += kat[(y + j) * 160 + x + i];
            if (s > eng) { eng = s; bx = x; by = y; }
        }
        if (eng < 70) return;
        double sx = 0, sy = 0; int n = 0;
        for (int y = Math.max(0, by * 8 - 8); y < by * 8 + 48; y++) for (int x = Math.max(0, bx * 8 - 8); x < Math.min(W, bx * 8 + 48); x++) {
            int c = p[y * W + x], g = g(c);
            if (r(c) > 198 && b(c) > 208 && g > 170 && b(c) - g > 7 && r(c) - g > 4) { sx += x; sy += y; n++; }
        }
        sx /= n; sy /= n;
        if (sy < 15 || sx < panelX && sy < panelY || (sy > 78 || sx > 950) && uiJoy((int) sx, (int) sy) || nTop >= topX.length) return;
        for (int i = 0; i < nTop; i++) if (Math.hypot(topX[i] - sx, topY[i] - sy) < 24) { topB[i] = 1.5; nurBor = true; return; }
        topX[nTop] = sx; topY[nTop] = sy; topB[nTop++] = 1.4; nurBor = true;
    }

    /** To'p tepadan chiqib ketsa, ekranning tepasida kichik oq uchburchak turadi. */
    private void belgi() {
        oqX = -1; int eng = 0;
        for (int x = 660; x < 1000; x++) {
            int n = 0;
            for (int y = 1; y < 14; y++) for (int d = -6; d <= 6; d++) {
                int c = p[y * W + x + d]; if (Math.min(r(c), Math.min(g(c), b(c))) > 225) n++;
            }
            if (n > eng) { eng = n; oqX = x; }
        }
        if (eng < 34 || eng > 120) oqX = -1;
    }

    private boolean oq(int x, int y) {
        for (int d = -1; d <= 1; d++) {
            int c = p[(y + d) * W + x];
            if (r(c) > 205 && g(c) > 215 && b(c) > 205) return true;
        }
        return false;
    }

    private static final double[] EX = new double[16], EY = new double[16];
    static { for (int k = 0; k < 16; k++) { EX[k] = Math.cos(k * Math.PI / 8); EY[k] = Math.sin(k * Math.PI / 8); } }

    private void halqa() {
        halqaBor = false;
        double eng = 11.5;
        int a = polY < 0 ? 400 : polY + 48, z = Math.min(a + 60, H - 20);
        for (int y = a; y < z; y++) for (int x = 20; x < W - 20; x++) {
            int c = p[y * W + x];
            if (!oq(x - 15, y) && !oq(x - 14, y) && !oq(x - 13, y)) continue;
            if (!oq(x + 15, y) && !oq(x + 14, y) && !oq(x + 13, y)) continue;
            if (uiJoy(x, y)) continue;
            int n = 0, ich = 0;
            for (int k = 0; k < 16; k++) {
                if (oq((int) Math.round(x + 14 * EX[k]), (int) Math.round(y + 6.5 * EY[k]))) n++;
                if (oq((int) Math.round(x + 21 * EX[k]), (int) Math.round(y + 11 * EY[k]))) ich++;
            }
            if (n < 11) continue;
            int o = 0; for (int d = -6; d <= 6; d += 3) if (r(p[y * W + x + d]) > 205) o++;
            double q = n - ich * .9 - (o > 0 && o < 5 ? o * .4 : 0);
            if (q > eng) { eng = q; halqaBor = true; halqaX = x; halqaY = y; }
        }
    }

    private void tugmalar() {
        for (int k = 0; k < 3; k++) {
            float[] t = tugma[k]; double s = 0, s2 = 0;
            for (int j = 0; j < N; j++) for (int i = 0; i < N; i++) {
                int x0 = TX[k] - 32 + i * 4, y0 = TY - 34 + j * 4; float v = 0;
                for (int y = 0; y < 4; y++) for (int x = 0; x < 4; x++) {
                    int c = p[(y0 + y) * W + x0 + x]; v += Math.min(r(c), Math.min(g(c), b(c)));
                }
                t[j * N + i] = v / 16;
            }
            // mahalliy fonni ayirish
            float[] f = new float[N * N];
            for (int j = 0; j < N; j++) for (int i = 0; i < N; i++) {
                float v = 0; int n = 0;
                for (int y = Math.max(0, j - 3); y <= Math.min(N - 1, j + 3); y++)
                    for (int x = Math.max(0, i - 3); x <= Math.min(N - 1, i + 3); x++) { v += t[y * N + x]; n++; }
                f[j * N + i] = Math.max(-6, Math.min(60, t[j * N + i] - v / n));
            }
            for (float v : f) { s += v; } s /= f.length;
            for (float v : f) s2 += (v - s) * (v - s);
            double d = Math.sqrt(s2) + 1e-6;
            for (int i = 0; i < f.length; i++) t[i] = (float) ((f[i] - s) / d);
        }
    }
}
