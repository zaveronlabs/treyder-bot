package uz.zaveron.yodla;

/**
 * Maydondagi o'yinchilarni topadi: har birining oyog'i tagida ismi qora harflar bilan yozilgan.
 * Yozuv o'yinchi sakraganda ham yerda qoladi, shuning uchun har doim o'rnini bildiradi.
 */
final class OyinKishi {
    static final int MAX = 14, BO = 15;          // BO: yozuv balandligi
    int n; final int[] x0 = new int[MAX], x1 = new int[MAX];
    int qator = -1;                               // yozuvlar turgan qator (o'rtasi)
    private static final int Y0 = 396, Y1 = 480, W = OyinKoz.W;
    private final int[] ust = new int[W], hist = new int[Y1 - Y0];
    private final int[] yo = new int[W], chap = new int[W], ong = new int[W];
    private final byte[] m = new byte[W * (Y1 - Y0)];

    /** pol: devor tagi chizig'i, bilinmasa -1. */
    void kor(int[] p, int pol) {
        n = 0;
        int a = pol > 0 ? Math.max(Y0, pol + 72) : Y0, b = pol > 0 ? Math.min(Y1, pol + 122) : Y1;
        java.util.Arrays.fill(hist, 0);
        for (int y = a; y < b; y++) {
            int o = y * W, q = (y - Y0) * W, s = 0;
            for (int x = 0; x < W; x++) { int c = p[o + x]; yo[x] = ((c >> 16 & 255) + 2 * (c >> 8 & 255) + (c & 255)) >> 2; }
            for (int x = 0; x < W; x++) {
                m[q + x] = 0;
                int v = yo[x]; if (v > 104 || x < 5 || x >= W - 5) continue;
                int c = p[o + x], r = c >> 16 & 255, g = c >> 8 & 255, bb = c & 255;
                if (r > g + 24 || Math.max(g, bb) - r > 104) continue;                    // qora yozuv, rangli kiyim emas
                int l = 0, z = 0; for (int d = 1; d <= 5; d++) { l = Math.max(l, yo[x - d]); z = Math.max(z, yo[x + d]); }
                int f = Math.min(l, z);
                if (f - v > 38 || f < 110 && f - v > 14 && v * 10 < f * 6) { m[q + x] = 1; s++; }
            }
            hist[y - Y0] = s;
        }
        int eng = 24; qator = -1;
        for (int y = a + 7; y < b - 7; y++) {
            int s = 0, c = 0; for (int d = -4; d <= 4; d++) s += hist[y + d - Y0];
            c = hist[y - 7 - Y0] + hist[y + 7 - Y0];
            if (s - c * 2 > eng) { eng = s - c * 2; qator = y; }
        }
        if (qator < 0) return;
        int y0 = qator - 7, y1 = Math.min(Y1, qator + 8);
        java.util.Arrays.fill(ust, 0);
        for (int y = Math.max(a, y0); y < y1; y++) for (int x = 0; x < W; x++) ust[x] += m[(y - Y0) * W + x];
        int bosh = -1, ox = -99;
        for (int x = 0; x <= W; x++) {
            boolean h = x < W && ust[x] > 0;
            if (h) { if (bosh < 0) bosh = x; ox = x; }
            else if (bosh >= 0 && x - ox > 7) { qosh(bosh, ox); bosh = -1; }
        }
        if (bosh >= 0) qosh(bosh, ox);
    }

    private void qosh(int a, int b) {
        int en = b - a + 1; if (en < 15 || en > 130 || n >= MAX) return;
        int s = 0, bosh = 0; for (int x = a; x <= b; x++) { s += ust[x]; if (ust[x] == 0) bosh++; }
        if (s < en * 1.2 || s > en * 7 || bosh > en * .55) return;
        x0[n] = a; x1[n] = b; n++;
    }
}
