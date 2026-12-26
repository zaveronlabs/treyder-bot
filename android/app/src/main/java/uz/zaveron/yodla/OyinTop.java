package uz.zaveron.yodla;

/**
 * To'pni kadrdan kadrga kuzatadi va qachon qayerga tushishini oldindan hisoblaydi.
 * Koordinatalar «dunyo»niki: x = ekran x + kamera, y = ekran y - pol chizig'i (manfiy = baland).
 */
final class OyinTop {
    static final double GODDIY = 620, NURLI = 450;
    private double G0 = GODDIY;
    double G = G0;                   // shu uchishning og'irlik kuchi (maxsus uzatmada sekinroq)
    private static final int N = 20;
    private final double[] ht = new double[N], hx = new double[N], hy = new double[N];
    private int n, yoq; private double oxirgi = -9;
    boolean bor, tepada;             // tepada = ekrandan yuqorida, hisob bilan kuzatilyapti
    double t, x, y, vx, vy, boshi;   // boshi = shu uchish boshlangan payt
    int uchish;                      // har yangi zarbada oshadi

    // boshlash uchun oldingi nomzodlar
    private final double[][] on = new double[3][72]; private final int[] onN = new int[3]; private final double[] onT = new double[3];

    private double nurT = -9, qx, qy, qT = -9;     // qx, qy: to'pga o'xshab qolgan qimirlamas narsa

    void tozala() { bor = false; shT = -1; n = 0; onN[0] = onN[1] = onN[2] = 0; }

    void kadr(OyinKoz z, double now) {
        if (z.polY < 0) { if (bor && now - oxirgi > .35) tozala(); return; }
        double k = z.kamera, p = z.pol;
        if (z.nurBor) nurT = now;
        G0 = now - nurT < .5 || bor && nurT > boshi ? NURLI : GODDIY;
        if (bor) {
            double d = now - t, px = x + vx * d, py = y + vy * d + G * d * d / 2;
            double eng = 26 + Math.min(40, Math.hypot(vx, vy) * .035) + yoq * 9; int qi = -1; boolean sh = shT > 0 && now - shT < .12;
            for (int i = 0; i < z.nTop; i++) {
                double dx = z.topX[i] + k - px, dy = z.topY[i] - p - py;
                if (yaroqsiz(z.topX[i] + k, z.topY[i] - p, now)) continue;
                double h = Math.hypot(dx, dy) - z.topB[i] * 7;
                if (sh) h = Math.min(h, Math.hypot(z.topX[i] + k - shX, z.topY[i] - p - shY) * .7 - z.topB[i] * 7);
                if (h < eng) { eng = h; qi = i; }
            }
            if (qi >= 0) { qosh(now, z.topX[qi] + k, z.topY[qi] - p); yoq = 0; tepada = false; oxirgi = now; }
            else {
                yoq++;
                tepada = py + p < 14;
                if (tepada && z.oqX > 0 && Math.abs(z.oqX + k - px) < 140) { double s = z.oqX + k - px; x += s * .3; for (int i = 0; i < n; i++) hx[i] += s * .3; }
                if (now - oxirgi > (tepada || now - oxirgi < 2.4 && py + p < 60 ? 2.4 : .3) || py > 95) bor = false;
            }
        }
        if (!bor || yoq > 2) boshla(z, now, k, p);
        // nomzodlar tarixi
        double[] a = on[2]; on[2] = on[1]; on[1] = on[0]; on[0] = a;
        onN[2] = onN[1]; onN[1] = onN[0]; onT[2] = onT[1]; onT[1] = onT[0];
        onN[0] = Math.min(z.nTop, 24); onT[0] = now;
        for (int i = 0; i < onN[0]; i++) { a[i * 3] = z.topX[i] + k; a[i * 3 + 1] = z.topY[i] - p; a[i * 3 + 2] = z.topB[i]; }
    }

    private boolean yaroqsiz(double cx, double cy, double now) { return cy > 84 || now - qT < 1.5 && Math.hypot(cx - qx, cy - qy) < 12; }

    private void boshla(OyinKoz z, double now, double k, double p) {
        double eng = 7; double[] q = null;
        for (int i = 0; i < z.nTop; i++) {
            if (z.topB[i] < .9) continue;
            double cx = z.topX[i] + k, cy = z.topY[i] - p;
            if (yaroqsiz(cx, cy, now)) continue;
            for (int j = 0; j < onN[0]; j++) for (int l = 0; l < onN[1]; l++) {
                double d1 = now - onT[0], d2 = now - onT[1];
                if (d1 <= 0 || d2 > .24 || d2 <= d1 || on[0][j * 3 + 2] < .8 || on[1][l * 3 + 2] < .8) continue;
                double ax = on[1][l * 3], ay = on[1][l * 3 + 1], ux = (cx - ax) / d2, uy = (cy - ay) / d2 - G * d2 / 2, e = d2 - d1;
                if (Math.hypot(cx - ax, cy - ay) < 5 || Math.hypot(ux, uy) > 1500) continue;
                double h = Math.hypot(ax + ux * e - on[0][j * 3], ay + uy * e + G * e * e / 2 - on[0][j * 3 + 1]) - z.topB[i];
                if (h < eng) { eng = h; q = new double[]{ax, ay, onT[1], on[0][j * 3], on[0][j * 3 + 1], onT[0], cx, cy, now}; }
            }
        }
        if (q == null) return;
        n = 0; G = G0; bor = true; yoq = 0; tepada = false; boshi = q[2]; uchish++; oxirgi = now;
        for (int i = 0; i < 3; i++) { ht[n] = q[i * 3 + 2]; hx[n] = q[i * 3]; hy[n++] = q[i * 3 + 1]; }
        hisob();
    }

    private double shT = -1, shX, shY;      // yo'ldan chiqqan birinchi nuqta: ikkinchisi tasdiqlasa, kimdir tekkan
    private void qosh(double now, double ux, double uy) {
        double d = now - t, ex = ux - (x + vx * d), ey = uy - (y + vy * d + G * d * d / 2);
        double chek = 14 + yoq * 5 + Math.min(16, Math.hypot(vx, vy + G * d) * .02);
        if (n >= 3 && Math.hypot(ex, ey) > chek) {
            if (shT < 0 || now - shT > .15) { shT = now; shX = ux; shY = uy; return; }
            double pt = ht[n - 1], px = hx[n - 1], py = hy[n - 1];                 // ikki kadr ketma-ket: yangi uchish
            n = 0; G = G0; boshi = (pt + shT) / 2;
            if (shT - pt < .12) { ht[n] = pt; hx[n] = px; hy[n++] = py; }
            ht[n] = shT; hx[n] = shX; hy[n++] = shY; uchish++;
        }
        shT = -1;
        if (n == N) { System.arraycopy(ht, 1, ht, 0, N - 1); System.arraycopy(hx, 1, hx, 0, N - 1); System.arraycopy(hy, 1, hy, 0, N - 1); n--; }
        ht[n] = now; hx[n] = ux; hy[n++] = uy; hisob();
        if (n >= 9) {
            double a = 1e9, b = -1e9, c = 1e9, d2 = -1e9;
            for (int i = n - 9; i < n; i++) { a = Math.min(a, hx[i]); b = Math.max(b, hx[i]); c = Math.min(c, hy[i]); d2 = Math.max(d2, hy[i]); }
            if (b - a < 4 && d2 - c < 4) { this.qx = hx[n - 1]; this.qy = hy[n - 1]; qT = now; tozala(); }
        }
    }

    /** Oxirgi nuqtalardan joy, tezlik va og'irlik kuchini topadi (kuch uchun boshlang'ich taxmin bor). */
    private void hisob() {
        double T = ht[n - 1], s = 0, st = 0, stt = 0, sx = 0, stx = 0;
        double[][] a = new double[3][4];
        for (int i = 0; i < n; i++) {
            double d = ht[i] - T, w = n > 2 && i == 0 && ht[i] < boshi ? .1 : 1; double[] v = {1, d, d * d / 2, hy[i]};
            s += w; st += w * d; stt += w * d * d; sx += w * hx[i]; stx += w * d * hx[i];
            for (int j = 0; j < 3; j++) for (int l = 0; l < 4; l++) a[j][l] += w * v[j] * v[l];
        }
        double D = s * stt - st * st; if (D < 1e-9) return;
        vx = (s * stx - st * sx) / D; x = (sx - vx * st) / s; t = T;
        double la = 9 / (80.0 * 80.0);         // o'lchov xatosi ~3 px, kuch taxmini +-80
        a[2][2] += la; a[2][3] += la * G0;
        for (int j = 0; j < 3; j++) {
            for (int l = j + 1; l < 3; l++) { double q = a[l][j] / a[j][j]; for (int m = j; m < 4; m++) a[l][m] -= q * a[j][m]; }
        }
        double g = a[2][3] / a[2][2]; g = Math.max(300, Math.min(950, g));
        vy = (a[1][3] - a[1][2] * g) / a[1][1]; y = (a[0][3] - a[0][2] * g - a[0][1] * vy) / a[0][0]; G = g;
    }

    int nuqta() { return n; }
    /** To'p oxirgi marta haqiqatan ko'ringan payt. */
    double oxirgisi() { return oxirgi; }

    /** To'p pastga tushib, shu balandlikka yetadigan payt (yetmasa -1). */
    double tushish(double h) {
        double D = vy * vy + 2 * G * (h - y);
        return D < 0 ? -1 : t + (-vy + Math.sqrt(D)) / G;
    }
    double xDa(double tt) { return x + vx * (tt - t); }
    double yDa(double tt) { double d = tt - t; return y + vy * d + G * d * d / 2; }
}
