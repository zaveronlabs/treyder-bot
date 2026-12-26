package uz.zaveron.kei;

import android.content.Context;

// "Zulmat" ovozi. Kelgan ovozdan faqat OG'IZ SHAKLI (qaysi harf aytilayotgani) olinadi, tovushning o'zi tashlab yuboriladi
// va o'rniga noldan yasalgan tovush gapiradi: xirillash, mashina g'uvillashi yoki pichirlash. Shuning uchun kim gapirgani bilinmaydi.
// 24 kHz, bir kanalli, 16 bit. Holati bo'laklar orasida saqlanadi: bitta oqimga bitta nusxa. Hammasi telefonda hisoblanadi.
final class Fon {
    static boolean yoniq(Context c) { return Hamroh.zulmat(c); }
    static Fon ol(Context c) { return new Fon(Hamroh.sp(c).getInt("zulOvoz", 0)); }

    private static final int SR = 24000, N = 1024, CH = 256, DUM = SR * 13 / 10;

    // bitta "tomoq": og'iz kattaligi, tovush balandligi (Hz), notekislik, xirillash, shivir ulushi, kuchi, kechikishi (qadam, 10,7 ms)
    private static final class Tomoq {
        final float ogiz, hz, tek, xir, shiv, kuch; final int kech;
        double faza; int juft; float zarb = 1, davr = 1;
        Tomoq(double ogiz, double hz, double tek, double xir, double shiv, double kuch, int kech) { this.ogiz = (float) ogiz; this.hz = (float) hz; this.tek = (float) tek; this.xir = (float) xir; this.shiv = (float) shiv; this.kuch = (float) kuch; this.kech = kech; }
        final float[] tov = new float[N], shu = new float[N], ola = new float[N];
    }

    private final Tomoq[] tomoq;
    private final float sekin, sado, sadoUzun, qisish, titrash;

    Fon(int tur) {
        switch (tur) {
            case 1:     // Mashina: bir xil ohangdagi temir ovoz
                tomoq = new Tomoq[]{new Tomoq(1.22, 65.4, 0, 0, 0.04, 1, 0), new Tomoq(1.22, 65.9, 0, 0, 0, 0.6, 0), new Tomoq(1.3, 98.2, 0, 0, 0, 0.42, 0)};
                sekin = 1.12f; sado = 0.20f; sadoUzun = 0.78f; qisish = 2.0f; titrash = 0; break;
            case 2:     // Shivir: ovozsiz, quloq tagida pichirlagan bir necha og'iz
                tomoq = new Tomoq[]{new Tomoq(1.12, 60, 0, 0, 1, 1, 0), new Tomoq(1.45, 60, 0, 0, 1, 0.55, 15), new Tomoq(1.30, 46, 0.12, 0.6, 0.25, 0.42, 7)};
                sekin = 1.20f; sado = 0.28f; sadoUzun = 0.84f; qisish = 1.6f; titrash = 0; break;
            case 3:     // Ko'pchilik: bir paytda gapirayotgan bir necha mavjudot
                tomoq = new Tomoq[]{new Tomoq(1.32, 55, 0.05, 0.45, 0.08, 1, 4), new Tomoq(1.14, 77.8, 0.04, 0.3, 0.08, 0.5, 5), new Tomoq(1.45, 41.2, 0.08, 0.6, 0.1, 0.55, 3), new Tomoq(1.0, 60, 0, 0, 1, 0.6, 0)};
                sekin = 1.16f; sado = 0.26f; sadoUzun = 0.83f; qisish = 2.0f; titrash = 0.12f; break;
            default:    // Maxluq: juda past, xirillagan tomoq; so'zidan oldin shiviri eshitiladi
                tomoq = new Tomoq[]{new Tomoq(1.38, 46, 0.13, 0.75, 0.12, 1, 6), new Tomoq(1.38, 32.5, 0.16, 0.5, 0.1, 0.5, 6), new Tomoq(1.25, 60, 0, 0, 1, 0.5, 0)};
                sekin = 1.20f; sado = 0.24f; sadoUzun = 0.82f; qisish = 2.2f; titrash = 0.18f;
        }
        for (int i = 0; i < N; i++) oyna[i] = (float) Math.sqrt(0.5 - 0.5 * Math.cos(2 * Math.PI * i / N));
        for (float[] e : tarix) java.util.Arrays.fill(e, -14);
        for (int i = 0; i < t.length; i++) t[i] = new float[TAROQ[i]];
        for (int i = 0; i < u.length; i++) u[i] = new float[UTKAZ[i]];
    }

    // ---------- og'iz shakli ----------
    private final float[] oyna = new float[N];
    private float[] kir = new float[SR];
    private int kn;
    private double kp;
    private final float[] re = new float[N], im = new float[N], lg = new float[N], sil = new float[N];
    private static final int TX = 32;
    private final float[][] tarix = new float[TX][N / 2 + 1];      // oxirgi og'iz shakllari (log)
    private final float[] harf = new float[TX];                     // s, sh, f kabi tovushsiz harfmi (0-1)
    private int ti0;

    private void ogiz(int b) {
        double q = 0;
        for (int i = 0; i < N; i++) { re[i] = kir[b + i] * oyna[i] * oyna[i]; im[i] = 0; q += re[i] * re[i]; }
        fft(re, im, false);
        double past = 1e-9, tepa = 1e-9;
        for (int i = 0; i <= N / 2; i++) {
            float p = re[i] * re[i] + im[i] * im[i];
            if (i >= 4 && i < 60) past += p; else if (i >= 120 && i < 420) tepa += p;
            lg[i] = (float) (0.5 * Math.log(p + 1e-10)); if (i > 0 && i < N / 2) lg[N - i] = lg[i];
        }
        // silliq qobiq: tovush balandligi (garmonikalar) izi qolmaydi, faqat og'iz shakli qoladi
        System.arraycopy(lg, 0, sil, 0, N);
        for (int z = 0; z < 4; z++) {
            for (int i = 0; i < N; i++) { re[i] = z == 0 ? lg[i] : Math.max(lg[i], sil[i]); im[i] = 0; }
            fft(re, im, true);
            for (int i = 0; i < N; i++) { int k = Math.min(i, N - i); float w = k < 50 ? 1 : k < 78 ? 0.5f + 0.5f * (float) Math.cos(Math.PI * (k - 50) / 28) : 0; re[i] *= w; im[i] = 0; }
            fft(re, im, false);
            System.arraycopy(re, 0, sil, 0, N);
        }
        ti0 = (ti0 + 1) % TX;
        boolean jim = q / N < 1.2e-6;
        for (int i = 0; i <= N / 2; i++) tarix[ti0][i] = jim ? -14 : sil[i];
        harf[ti0] = jim ? 0 : (float) Math.max(0, Math.min(1, (Math.log(tepa / past) + 0.4) / 1.6));
        baland += ((float) Math.sqrt(q / N) - baland) * 0.3f;
        // gap davomida ohang asta cho'kadi (horg'in), jimlikdan keyin yana boshidan boshlanadi
        if (jim) { if (++jimlik > 12) chok = 1.10f; } else { jimlik = 0; chok += (0.86f - chok) * 0.007f; }
    }
    private float baland, chok = 1.10f; private int jimlik;

    // ---------- yasama tovush ----------
    private final java.util.Random tas = new java.util.Random(11);
    private double tit;

    private void tovush(Tomoq x, float[] o) {
        System.arraycopy(x.tov, CH, x.tov, 0, N - CH); System.arraycopy(x.shu, CH, x.shu, 0, N - CH);
        final float hz = x.hz * chok * (1 + titrash * 0.25f * (float) Math.sin(tit * 0.7));
        final float a = (float) Math.sqrt(SR / hz);       // urilishlar siyrak bo'lsa ham bir xil kuch
        for (int i = N - CH; i < N; i++) {
            x.faza += hz / SR * x.davr;
            float v = 0;
            if (x.faza >= 1) {
                x.faza -= 1; x.juft++;
                x.davr = 1 + x.tek * (tas.nextFloat() * 2 - 1) * 1.6f;                                  // tomoq notekis uriladi
                x.zarb = 1 - x.xir * (x.juft % 2 == 0 ? 0.55f : 0) - x.xir * 0.4f * tas.nextFloat();     // har ikkinchisi sust: xirillash
                v = a * x.zarb;
            } else if (x.xir > 0 && x.faza < 0.35) v = x.xir * 0.55f * (float) tas.nextGaussian() * (float) (1 - x.faza / 0.35);   // urilish orasidagi g'ijirlash
            x.tov[i] = v; x.shu[i] = (float) tas.nextGaussian();
        }
        for (int i = 0; i < N; i++) { re[i] = x.tov[i] * oyna[i]; im[i] = x.shu[i] * oyna[i]; }          // ikki haqiqiy signal bitta FFT da
        fft(re, im, false);
        final int h = Math.floorMod(ti0 - x.kech, TX);
        final float[] e = tarix[h]; final float uv = harf[h];
        final float[] R = lg, I = sil;
        for (int k = 0; k <= N / 2; k++) {
            int m = (N - k) % N;
            float tr = 0.5f * (re[k] + re[m]), tj = 0.5f * (im[k] - im[m]), sr = 0.5f * (im[k] + im[m]), sj = 0.5f * (re[m] - re[k]);
            float f = k * SR / (float) N, y = Math.max(0, Math.min(1, (f - 2600) / 4200)) * 0.55f;
            float s = Math.max(x.shiv, Math.max(uv, y)), g = (float) Math.sqrt(1 - s * s * 0.96f);
            // tovushsiz harflarda og'iz kattalashtirilmaydi: s va sh aniq qolsin
            float j = k * (x.ogiz + (1.08f - x.ogiz) * uv); int q = (int) j; float l = q >= N / 2 ? -12 : e[q] + (e[q + 1] - e[q]) * (j - q);
            float w = (float) Math.exp(l) * x.kuch / 19.6f * (x.shiv >= 1 ? tekis(f) : ochiq(f));
            R[k] = (tr * g + sr * s) * w; I[k] = (tj * g + sj * s) * w;
            if (k > 0 && k < N / 2) { R[m] = R[k]; I[m] = -I[k]; }
        }
        I[0] = I[N / 2] = 0;
        fft(R, I, true);
        for (int i = 0; i < N; i++) x.ola[i] += R[i] * oyna[i] * 0.5f;
        for (int i = 0; i < CH; i++) o[i] += x.ola[i];
        System.arraycopy(x.ola, CH, x.ola, 0, N - CH); java.util.Arrays.fill(x.ola, N - CH, N, 0);
    }
    // past g'uvillash so'zni bosib ketmasin: harfni harf qiladigan tasma (0,7-4 kHz) ko'tariladi
    private static float ochiq(float f) { return f < 250 ? 0.7f : f < 700 ? 0.7f + (f - 250) / 450f * 0.7f : f < 1400 ? 1.4f + (f - 700) / 700f * 1.4f : f < 4200 ? 2.8f : 2.0f; }
    private static float tekis(float f) { return f < 500 ? 0.25f + 0.75f * f / 500 : f < 1500 ? 1 : 1.7f; }     // shivirda past tovush bo'lmaydi

    // ---------- xona ----------
    private static final int[] TAROQ = {1187, 1361, 1523, 1709, 1907, 2111}, UTKAZ = {241, 83, 337};
    private final float[][] t = new float[TAROQ.length][], u = new float[UTKAZ.length][];
    private final int[] ti = new int[TAROQ.length], ui = new int[UTKAZ.length];
    private final float[] tl = new float[TAROQ.length], old = new float[840];
    private int oi;
    private float yuq, p1, p2, siq = 1;

    private float xona(float a) {
        yuq += 0.012f * (a - yuq); a -= yuq * 0.9f;
        siq += (Math.max(0.05f, Math.abs(a)) - siq) * (Math.abs(a) > siq ? 0.02f : 0.00012f);          // ovoz balandligi tekislanadi
        a = (float) Math.tanh(a / (siq * 1.5f + 0.02f) * 0.5f * qisish) * 0.5f;
        p1 += 0.80f * (a - p1); p2 += 0.80f * (p1 - p2);
        float kech = old[oi]; old[oi] = p2; if (++oi == old.length) oi = 0;
        float s = 0;
        for (int i = 0; i < t.length; i++) {
            float v = t[i][ti[i]];
            tl[i] += 0.32f * (v - tl[i]);
            t[i][ti[i]] = kech + tl[i] * sadoUzun;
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
        return (float) Math.tanh((p2 + s * sado * 2.2f) * 1.5f) * 0.88f;
    }

    private byte[] yur() {
        java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream();
        float[] b = new float[CH]; byte[] c = new byte[CH * 2];
        while (kp + N <= kn) {
            ogiz((int) kp);
            kp += CH / sekin;                   // og'iz sekinroq yuradi, tovushning o'zi esa buzilmaydi
            java.util.Arrays.fill(b, 0);
            tit += 2 * Math.PI * 5.2 * CH / SR;
            for (Tomoq x : tomoq) tovush(x, b);
            for (int i = 0; i < CH; i++) { int v = Math.round(xona(b[i]) * 32767); c[2 * i] = (byte) v; c[2 * i + 1] = (byte) (v >> 8); }
            o.write(c, 0, c.length);
        }
        int ol = Math.min((int) kp, kn); System.arraycopy(kir, ol, kir, 0, kn - ol); kn -= ol; kp -= ol;
        return o.toByteArray();
    }

    private void qosh(byte[] b, int n) {
        if (kir.length < kn + n) kir = java.util.Arrays.copyOf(kir, Math.max(kn + n, kir.length * 2));
        for (int i = 0; i < n; i++) kir[kn++] = b == null ? 0 : (short) ((b[2 * i] & 0xFF) | (b[2 * i + 1] << 8)) / 32768f;
    }

    byte[] ishla(byte[] b) { qosh(b, b.length / 2); return yur(); }

    // gap tugadi: ichida qolgan ovoz va so'nayotgan aks-sado
    byte[] tugat() { qosh(null, DUM); return yur(); }

    static byte[] butun(Context c, byte[] b) {
        Fon f = ol(c); byte[] q = f.ishla(b), w = f.tugat(), o = java.util.Arrays.copyOf(q, q.length + w.length);
        System.arraycopy(w, 0, o, q.length, w.length);
        return o;
    }

    private static final float[] KOS = new float[N / 2], SIN = new float[N / 2];
    static { for (int i = 0; i < N / 2; i++) { KOS[i] = (float) Math.cos(2 * Math.PI * i / N); SIN[i] = (float) Math.sin(2 * Math.PI * i / N); } }
    private static void fft(float[] a, float[] b, boolean teskari) {
        for (int i = 1, j = 0; i < N; i++) { int bit = N >> 1; for (; (j & bit) != 0; bit >>= 1) j ^= bit; j ^= bit; if (i < j) { float q = a[i]; a[i] = a[j]; a[j] = q; q = b[i]; b[i] = b[j]; b[j] = q; } }
        for (int l = 2; l <= N; l <<= 1) {
            int y = l / 2, qad = N / l;
            for (int i = 0; i < N; i += l) for (int k = 0; k < y; k++) {
                float c = KOS[k * qad], s = teskari ? SIN[k * qad] : -SIN[k * qad];
                int p = i + k, q = p + y;
                float r = a[q] * c - b[q] * s, m = a[q] * s + b[q] * c;
                a[q] = a[p] - r; b[q] = b[p] - m; a[p] += r; b[p] += m;
            }
        }
        if (teskari) for (int i = 0; i < N; i++) { a[i] /= N; b[i] /= N; }
    }
}
