package uz.zaveron.kei;

import android.content.Context;

// "Zulmat" ovozi: qanday ovoz kelsa ham past, horg'in, robotdek ovozga aylanadi va tubsizlikdan kelgandek aks-sado beradi.
// 24 kHz, bir kanalli, 16 bit. Holati bo'laklar orasida saqlanadi: bitta oqimga bitta nusxa. Hammasi telefonda hisoblanadi.
final class Fon {
    static boolean yoniq(Context c) { return Hamroh.zulmat(c); }
    static Fon ol(Context c) { return new Fon(Hamroh.sp(c).getInt("qorongi", 1)); }

    //                                   yengil  o'rtacha  kuchli
    private static final float[] QIZ   = {1.55f, 1.80f, 2.05f};     // qiz ovozi shuncha marta pasayadi
    private static final float[] YIGIT = {1.08f, 1.20f, 1.36f};     // yigit ovozi
    private static final float[] SEKIN = {1.05f, 1.10f, 1.16f};     // shuncha marta sekinroq
    private static final float[] DIRIL = {0.16f, 0.30f, 0.44f};     // xirillash
    private static final float[] TEMIR = {0.22f, 0.36f, 0.48f};     // temirdek jaranglash
    private static final float[] SADO  = {0.20f, 0.28f, 0.36f};     // aks-sado
    private static final int SR = 24000, QADAM = 360, ULASH = 240, IZLA = 200, DUM = SR * 9 / 10;

    private final int k;
    private float past, maqsad;
    Fon(int kuch) { k = Math.max(0, Math.min(2, kuch)); maqsad = past = QIZ[k]; for (int i = 0; i < t.length; i++) t[i] = new float[TAROQ[i]]; for (int i = 0; i < u.length; i++) u[i] = new float[UTKAZ[i]]; }

    // ---------- 1. ohang: o'qish sekinlashtirilib ovoz pasaytiriladi, keyin ortiqcha uzunlik mos joyidan ulab qisqartiriladi ----------
    private float[] x = new float[SR], y = new float[SR];
    private int xn, yn;
    private double xp, yp;
    private final float[] davom = new float[ULASH];     // oldingi bo'lakning tabiiy davomi
    private boolean bor;

    private int qizOvoz, yigitOvoz;
    // qiz yoki yigit ovozimi: tovush balandligi ovozli joylarda o'lchanadi
    private void aniqla(float[] b, int n) {
        for (int s = 0; s + 960 <= n; s += 960) {
            double e = 0; for (int i = s; i < s + 960; i++) e += b[i] * b[i];
            if (e / 960 < 500 * 500) continue;
            double eng = 0; int lag = 0;
            for (int l = 70; l <= 320; l += 2) {
                double q = 0, a = 1, c = 1;
                for (int i = s; i + l < s + 960; i += 3) { q += b[i] * b[i + l]; a += b[i] * b[i]; c += b[i + l] * b[i + l]; }
                q /= Math.sqrt(a * c);
                if (q > eng * 1.03) { eng = q; lag = l; }
            }
            if (eng < 0.6) continue;
            if (SR / (double) lag > 158) qizOvoz++; else yigitOvoz++;
        }
        if (qizOvoz + yigitOvoz >= 4) maqsad = qizOvoz >= yigitOvoz ? QIZ[k] : YIGIT[k];
        if (qizOvoz + yigitOvoz > 60) { qizOvoz /= 2; yigitOvoz /= 2; }
    }

    private static float[] keng(float[] a, int n) { return a.length >= n ? a : java.util.Arrays.copyOf(a, Math.max(n, a.length * 2)); }

    private float[] pasayt(float[] b, int n, int[] chiq) {
        x = keng(x, xn + n); System.arraycopy(b, 0, x, xn, n); xn += n;
        y = keng(y, yn + (int) (n * 2.2) + 64);
        while (xp + 1 < xn) {
            int i = (int) xp; float f = (float) (xp - i);
            y[yn++] = x[i] + (x[i + 1] - x[i]) * f;
            past += (maqsad - past) * 0.0004f;
            xp += 1 / past;
            if (yn == y.length) y = java.util.Arrays.copyOf(y, y.length * 2);
        }
        int ol = Math.min((int) xp, xn); System.arraycopy(x, ol, x, 0, xn - ol); xn -= ol; xp -= ol;
        float[] o = new float[(int) (yn * 1.4) + QADAM * 2]; int on = 0;
        final double sakra = QADAM * past / SEKIN[k];
        while (yp + IZLA + QADAM + ULASH + 1 < yn) {
            int m = (int) yp, eng = m;
            if (bor) {
                double engQ = -2;
                for (int d = Math.max(0, m - IZLA); d <= m + IZLA; d += 2) {
                    double q = 0, e = 1;
                    for (int i = 0; i < ULASH; i += 3) { q += davom[i] * y[d + i]; e += y[d + i] * y[d + i]; }
                    q /= Math.sqrt(e);
                    if (d == Math.max(0, m - IZLA) || q > engQ) { engQ = q; eng = d; }
                }
            }
            if (on + QADAM > o.length) o = java.util.Arrays.copyOf(o, o.length * 2);
            for (int i = 0; i < QADAM; i++) {
                float w = bor && i < ULASH ? 0.5f - 0.5f * (float) Math.cos(Math.PI * i / ULASH) : 1;
                o[on++] = i < ULASH && bor ? davom[i] * (1 - w) + y[eng + i] * w : y[eng + i];
            }
            System.arraycopy(y, eng + QADAM, davom, 0, ULASH);
            bor = true;
            yp += sakra;
        }
        int t0 = Math.max(0, Math.min(yn, (int) yp - IZLA)); System.arraycopy(y, t0, y, 0, yn - t0); yn -= t0; yp -= t0;
        chiq[0] = on;
        return o;
    }

    // ---------- 2. tus: xirillash, temir jarangi, nafas, qorong'i xona ----------
    private static final int[] TAROQ = {1187, 1361, 1523, 1709}, UTKAZ = {241, 83};
    private final float[][] t = new float[TAROQ.length][], u = new float[UTKAZ.length][];
    private final int[] ti = new int[TAROQ.length], ui = new int[UTKAZ.length];
    private final float[] tl = new float[TAROQ.length], tm = new float[4096], old = new float[720];
    private int tmi, oi;
    private double fz, sek;
    private float yuq, p1, p2, qob, sh;
    private final java.util.Random tas = new java.util.Random(7);

    private float tus(float a) {
        a /= 32768f;
        // juda past g'uvillash olib tashlanadi: telefon karnayi baribir chiqarolmaydi
        yuq += 0.018f * (a - yuq); a -= yuq * 0.8f;
        qob += (Math.abs(a) > qob ? 0.02f : 0.0012f) * (Math.abs(a) - qob);
        fz += 2 * Math.PI * 47 / SR; sek += 2 * Math.PI * 0.31 / SR;
        if (fz > 2 * Math.PI) fz -= 2 * Math.PI; if (sek > 2 * Math.PI) sek -= 2 * Math.PI;
        a *= 1 - DIRIL[k] + DIRIL[k] * (float) (1 + Math.sin(fz) + 0.5 * Math.sin(2 * fz + 1)) ;
        float n = tas.nextFloat() * 2 - 1; sh += 0.45f * (n - sh); a += (n - sh) * qob * 0.05f;      // horg'in nafas
        // temir: 6,4 ms qaytma jarang va sal buzilgan ikkinchi ovoz
        float jar = tm[(tmi - 154) & 4095];
        double dk = 420 + 60 * Math.sin(sek); int di = (int) dk; float df = (float) (dk - di);
        float ikki = tm[(tmi - di) & 4095] * (1 - df) + tm[(tmi - di - 1) & 4095] * df;
        float m = a + jar * TEMIR[k];
        tm[tmi] = m; tmi = (tmi + 1) & 4095;
        m = m * (1 - TEMIR[k] * 0.35f) + ikki * 0.32f;
        m = (float) Math.tanh(m * 2.6f) * 0.52f;
        p1 += 0.72f * (m - p1); p2 += 0.72f * (p1 - p2);
        float kech = old[oi]; old[oi] = p2; if (++oi == old.length) oi = 0;                         // 30 ms: so'zning o'zi tiniq qoladi
        float s = 0;
        for (int i = 0; i < t.length; i++) {
            float v = t[i][ti[i]];
            tl[i] += 0.38f * (v - tl[i]);
            t[i][ti[i]] = kech + tl[i] * 0.78f;
            if (++ti[i] == t[i].length) ti[i] = 0;
            s += v;
        }
        s *= 0.25f;
        for (int i = 0; i < u.length; i++) {
            float d = u[i][ui[i]], v = d - 0.5f * s;
            u[i][ui[i]] = s + 0.5f * v;
            if (++ui[i] == u[i].length) ui[i] = 0;
            s = v;
        }
        return (float) Math.tanh((p2 + s * SADO[k] * 1.6f) * 1.35f) * 0.86f;
    }

    private byte[] chiqar(float[] a, int n) {
        byte[] o = new byte[n * 2];
        for (int i = 0; i < n; i++) { int v = Math.round(tus(a[i]) * 32767); o[2 * i] = (byte) v; o[2 * i + 1] = (byte) (v >> 8); }
        return o;
    }

    byte[] ishla(byte[] b) {
        int n = b.length / 2; float[] a = new float[n];
        for (int i = 0; i < n; i++) a[i] = (short) ((b[2 * i] & 0xFF) | (b[2 * i + 1] << 8));
        aniqla(a, n);
        int[] on = {0}; float[] c = pasayt(a, n, on);
        return chiqar(c, on[0]);
    }

    // gap tugadi: ichida qolgan ovoz va so'nayotgan aks-sado
    byte[] tugat() {
        int[] on = {0};
        float[] c = pasayt(new float[QADAM * 5], QADAM * 5, on);
        byte[] o = chiqar(java.util.Arrays.copyOf(c, on[0] + DUM), on[0] + DUM);
        xn = yn = 0; xp = yp = 0; bor = false;
        return o;
    }

    static byte[] butun(Context c, byte[] b) {
        Fon f = ol(c); byte[] q = f.ishla(b), w = f.tugat(), o = java.util.Arrays.copyOf(q, q.length + w.length);
        System.arraycopy(w, 0, o, q.length, w.length);
        return o;
    }
}
