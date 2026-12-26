package uz.zaveron.kei;

import android.content.Context;

// "Zulmat" rejimining ovozi. Asosi haqiqiy erkak ovozi (UzOvoz m1 yoki jonli suhbatdagi erkak ovozi), bu yerda unga faqat tus beriladi:
//  0 Jarvis: deyarli toza, yaqin va sokin; 1 Ultron: yo'g'onroq, sekinroq, temir ichidan chiqqandek jarangli.
// 24 kHz, bir kanalli, 16 bit. Holati bo'laklar orasida saqlanadi: bitta oqimga bitta nusxa. Hammasi telefonda hisoblanadi.
final class Fon {
    static boolean yoniq(Context c) { return Hamroh.zulmat(c); }
    static int tur(Context c) { return Hamroh.sp(c).getInt("zulTur", 0); }
    static Fon ol(Context c) { return new Fon(tur(c)); }

    private static final int SR = 24000;
    private final boolean temir;
    private final float sekin, sado, sadoUzun;

    Fon(int tur) {
        temir = tur == 1;
        sekin = temir ? 0.92f : 0.95f;          // plastinka sekin aylangandek: ovoz ham, ko'krak ham kattalashadi, buzilmaydi
        sado = temir ? 0.20f : 0.07f; sadoUzun = temir ? 0.74f : 0.55f;
        kesim = new Filtr(0, 75, 0.7, 0);
        kokrak = new Filtr(1, temir ? 150 : 170, 0.8, temir ? 4.5 : 1.5);
        burun = new Filtr(1, 480, 0.9, temir ? -3 : -2);
        aniq = new Filtr(1, temir ? 2600 : 2800, 0.8, temir ? 4 : 1);
        for (int i = 0; i < t.length; i++) t[i] = new float[TAROQ[i]];
        for (int i = 0; i < u.length; i++) u[i] = new float[UTKAZ[i]];
        for (int i = 0; i < q.length; i++) q[i] = new float[QUVUR[i]];
    }

    // ikkinchi tartibli filtr: 0 = pastini kesadi, 1 = bitta joyini ko'taradi yoki tushiradi
    private static final class Filtr {
        final double b0, b1, b2, a1, a2; double x1, x2, y1, y2;
        Filtr(int tur, double hz, double Q, double db) {
            double w = 2 * Math.PI * hz / SR, c = Math.cos(w), al = Math.sin(w) / (2 * Q), A = Math.pow(10, db / 40), a0;
            if (tur == 0) { a0 = 1 + al; b0 = b2 = (1 + c) / 2 / a0; b1 = -(1 + c) / a0; a1 = -2 * c / a0; a2 = (1 - al) / a0; }
            else { a0 = 1 + al / A; b0 = (1 + al * A) / a0; b1 = a1 = -2 * c / a0; b2 = (1 - al * A) / a0; a2 = (1 - al / A) / a0; }
        }
        float yur(float x) {
            double y = b0 * x + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2;
            x2 = x1; x1 = x; y2 = y1; y1 = y;
            return (float) y;
        }
    }
    private final Filtr kesim, kokrak, burun, aniq;

    // temir quvurlar: juda qisqa aks-sado bir necha balandlikda jaranglaydi
    private static final int[] QUVUR = {89, 131, 173};
    private final float[][] q = new float[QUVUR.length][];
    private final int[] qi = new int[QUVUR.length];
    private final float[] ql = new float[QUVUR.length];
    private final float[] juft = new float[1024];
    private int ji;
    private double tit;

    private float jarang(float a) {
        float s = 0;
        for (int i = 0; i < q.length; i++) {
            float v = q[i][qi[i]];
            ql[i] += 0.7f * (v - ql[i]);
            q[i][qi[i]] = a - ql[i] * 0.62f;
            if (++qi[i] == q[i].length) qi[i] = 0;
            s += v;
        }
        // yonida yana bitta shunday ovoz: sal kechikib, sal suzib turadi
        juft[ji] = a;
        tit += 2 * Math.PI * 0.37 / SR; if (tit > 2 * Math.PI) tit -= 2 * Math.PI;
        double k = 290 + 45 * Math.sin(tit), o = ji - k; if (o < 0) o += juft.length;
        int b = (int) o; float d = juft[b] + (juft[(b + 1) % juft.length] - juft[b]) * (float) (o - b);
        ji = (ji + 1) % juft.length;
        return a * 0.80f + s * 0.17f + d * 0.38f;
    }

    // ---------- muhit ----------
    // gapirganda ostida past, asta suzib turadigan akkord yonadi, gap boshida va oxirida qisqa kompyuter tovushi chalinadi
    private static final double[][] AKKORD = {{65.4, 130.8, 196, 261.6, 392, 523.3}, {55, 110, 130.8, 164.8, 220, 440}};
    private static final float[] KUCH = {0.050f, 0.042f, 0.020f, 0.022f, 0.009f, 0.007f};
    private final double[] fz = new double[12];
    private float yonish; private boolean yoniq, sonish;
    private int vaqt, belgi = -1, belgiTur;

    private float muhit() {
        yonish += ((yoniq && !sonish ? 1f : 0f) - yonish) * (sonish ? 0.00011f : 0.00006f);
        float o = 0;
        if (yonish > 0.0005f) {
            vaqt++;
            double[] ak = AKKORD[temir ? 1 : 0];
            for (int i = 0; i < ak.length; i++) for (int j = 0; j < 2; j++) {        // har nota ikkita, sal farqli: jonli suzadi
                int k = 2 * i + j;
                fz[k] += ak[i] * (j == 0 ? 0.9985 : 1.0015) / SR; if (fz[k] >= 1) fz[k] -= 1;
                o += KUCH[i] * 0.6f * (1 + 0.35f * (float) Math.sin(vaqt * (0.9 + 0.23 * i) * 2 * Math.PI / SR / 2 + i)) * (float) Math.sin(2 * Math.PI * fz[k]);
            }
            o *= yonish;
        }
        if (belgi >= 0) {
            double[] n = belgiTur == 0 ? temir ? new double[]{587.3, 440} : new double[]{1046.5, 1568} : temir ? new double[]{440, 293.7} : new double[]{1568, 1174.7};
            for (int i = 0; i < 2; i++) {
                double d = (belgi - i * 0.075 * SR) / SR;
                if (d >= 0) o += (float) (0.055 * Math.min(1, d / 0.004) * Math.exp(-d / 0.07) * (Math.sin(2 * Math.PI * n[i] * d) + 0.3 * Math.sin(4 * Math.PI * n[i] * d)));
            }
            if (++belgi > SR * 0.6) belgi = -1;
        }
        return o;
    }

    // xona
    private static final int[] TAROQ = {1187, 1361, 1523, 1709}, UTKAZ = {241, 83};
    private final float[][] t = new float[TAROQ.length][], u = new float[UTKAZ.length][];
    private final int[] ti = new int[TAROQ.length], ui = new int[UTKAZ.length];
    private final float[] tl = new float[TAROQ.length];
    private float siq = 0.1f;

    private float yur(float a) {
        a = aniq.yur(burun.yur(kokrak.yur(kesim.yur(a))));
        // balandligi tekislanadi: pichirlagan joyi ham eshitiladi
        float m = Math.abs(a);
        siq += (Math.max(0.06f, m) - siq) * (m > siq ? 0.01f : 0.00008f);
        a = a / (float) Math.pow(siq, 0.55) * 0.42f;
        if (temir) a = (float) Math.tanh(jarang(a) * 1.5f) * 0.72f;
        float s = 0;
        for (int i = 0; i < t.length; i++) {
            float v = t[i][ti[i]];
            tl[i] += 0.4f * (v - tl[i]);
            t[i][ti[i]] = a + tl[i] * sadoUzun;
            if (++ti[i] == t[i].length) ti[i] = 0;
            s += v;
        }
        s /= t.length;
        for (int i = 0; i < u.length; i++) {
            float d = u[i][ui[i]], v = d - 0.5f * s;
            u[i][ui[i]] = s + 0.5f * v;
            if (++ui[i] == u[i].length) ui[i] = 0;
            s = v;
        }
        a += s * sado + muhit();
        m = Math.abs(a);
        return m < 0.7f ? a : Math.signum(a) * (0.7f + 0.28f * (float) Math.tanh((m - 0.7f) / 0.28f));      // qarsillamaydi
    }

    // ---------- oqim ----------
    private float[] kir = new float[SR];
    private int kn = 1;             // kir[0] = o'tgan bo'lakning oxirgi namunasi (egri chiziq uchun)
    private double kp = 1;

    private byte[] chiq() {
        byte[] c = new byte[Math.max(0, (int) ((kn - 2 - kp) / sekin) + 2) * 2];
        int n = 0;
        while (kp + 2 < kn && n + 2 <= c.length) {
            int i = (int) kp; float f = (float) (kp - i), a = kir[i - 1], b = kir[i], d = kir[i + 1], e = kir[i + 2];
            float x = f == 0 ? b : b + 0.5f * f * (d - a + f * (2 * a - 5 * b + 4 * d - e + f * (3 * (b - d) + e - a)));
            int v = Math.round(yur(x) * 32767);
            c[n++] = (byte) v; c[n++] = (byte) (v >> 8);
            kp += sekin;
        }
        int ol = (int) kp - 1; System.arraycopy(kir, ol, kir, 0, kn - ol); kn -= ol; kp -= ol;
        return n == c.length ? c : java.util.Arrays.copyOf(c, n);
    }

    private void qosh(byte[] b, int n) {
        if (kir.length < kn + n) kir = java.util.Arrays.copyOf(kir, Math.max(kn + n, kir.length * 2));
        for (int i = 0; i < n; i++) kir[kn++] = b == null ? 0 : (short) ((b[2 * i] & 0xFF) | (b[2 * i + 1] << 8)) / 32768f;
    }

    byte[] ishla(byte[] b) { if (!yoniq) { yoniq = true; sonish = false; belgi = belgiTur = 0; } qosh(b, b.length / 2); return chiq(); }

    // gap tugadi: so'nayotgan aks-sado
    byte[] tugat() {
        qosh(null, SR / 8); byte[] a = chiq();
        sonish = true; belgi = 0; belgiTur = 1;
        qosh(null, SR * 13 / 10); byte[] b = chiq();
        for (int i = b.length / 2 - 2400, n = 0; n < 2400; i++, n++) { int v = (short) ((b[2 * i] & 0xFF) | (b[2 * i + 1] << 8)) * (2400 - n) / 2400; b[2 * i] = (byte) v; b[2 * i + 1] = (byte) (v >> 8); }
        yoniq = false; yonish = 0;
        byte[] o = java.util.Arrays.copyOf(a, a.length + b.length); System.arraycopy(b, 0, o, a.length, b.length);
        return o;
    }

    static byte[] butun(Context c, byte[] b) {
        Fon f = ol(c); byte[] x = f.ishla(b), w = f.tugat(), o = java.util.Arrays.copyOf(x, x.length + w.length);
        System.arraycopy(w, 0, o, x.length, w.length);
        return o;
    }
}
