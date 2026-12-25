package uz.zaveron.yodla;

// O'qilgan har gapning boshida ~0.25 s, oxirida ~0.45 s bo'sh jimlik bo'ladi: gaplar ulanganda uzoq to'xtalish chiqadi.
// Ovoz oqib kelayotgan paytda ortiqchasini kesadi: boshini deyarli butunlay, o'rtadagi va oxiridagisini tabiiy pauzagacha.
final class Jimlik {
    private static final int OYNA = 240;             // 10 ms (24 kHz)
    private static final float CHEGARA = 0.006f;
    private static final int BOSH = 4 * OYNA, ORTA = 26 * OYNA;
    private float[] kut = new float[0];              // hali chiqarilmagan jimlik
    private boolean gapirdi = false;

    float[] ber(float[] a) {
        float[] o = new float[kut.length + a.length];
        int n = 0;
        for (int i = 0; i < a.length; i += OYNA) {
            int u = Math.min(OYNA, a.length - i);
            double q = 0;
            for (int j = i; j < i + u; j++) q += a[j] * a[j];
            if (Math.sqrt(q / u) < CHEGARA) {
                float[] y = java.util.Arrays.copyOf(kut, kut.length + u);
                System.arraycopy(a, i, y, kut.length, u);
                kut = y;
                continue;
            }
            float[] p = qisqa(kut, gapirdi ? ORTA : BOSH, !gapirdi);
            kut = new float[0];
            gapirdi = true;
            System.arraycopy(p, 0, o, n, p.length); n += p.length;
            System.arraycopy(a, i, o, n, u); n += u;
        }
        return java.util.Arrays.copyOf(o, n);
    }

    // gap oxiridagi pauza: vergulda qisqa, nuqtada biroz uzunroq
    float[] tugat(String gap) {
        if (!gapirdi) return new float[0];
        String t = gap.trim();
        char c = t.isEmpty() ? '.' : t.charAt(t.length() - 1);
        int kerak = (c == ',' || c == ';' || c == ':' ? 8 : 17) * OYNA;
        float[] p = qisqa(kut, kerak, false);
        kut = new float[0];
        return p;
    }

    // uzun jimlikning so'zga yopishgan tomonlari qoladi, o'rtasi olib tashlanadi
    private static float[] qisqa(float[] j, int k, boolean oxiri) {
        if (j.length <= k) return j;
        if (oxiri) return java.util.Arrays.copyOfRange(j, j.length - k, j.length);
        float[] r = new float[k];
        int b = k * 2 / 3;
        System.arraycopy(j, 0, r, 0, b);
        System.arraycopy(j, j.length - (k - b), r, b, k - b);
        return r;
    }
}
