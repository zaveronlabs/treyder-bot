package uz.zaveron.yodla;

import android.content.Context;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.FloatBuffer;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtSession;

// Kei faqat Gojo'ning ovozini tinglasin. Ovoz "izi" (bir necha yuz son) faqat telefonda saqlanadi, hech qayerga yuborilmaydi.
final class Ovozim {
    static final int BOLAK = 640;                       // 40 ms
    private static final int KERAK = 16000 * 12;        // o'rganish uchun toza gap (12 soniya)
    static volatile boolean yozyapti = false;
    static volatile String xato = "";
    private static volatile int foiz = 0;
    private static volatile boolean toxta = false;
    private static volatile String sinovNatija = "";
    private static OrtSession ses;
    private static float[][] iz;                        // [toza, shovqinli]

    private static File fayl(Context c) { return new File(c.getNoBackupFilesDir(), "ovozim.bin"); }
    static boolean bor(Context c) { return fayl(c).length() > 100; }
    static boolean yoniq(Context c) { return Hamroh.sp(c).getBoolean("ovozim", false) && bor(c); }

    static String holat(Context c) {
        try {
            return new JSONObject().put("bor", bor(c)).put("yoniq", Hamroh.sp(c).getBoolean("ovozim", false)).put("qattiq", Hamroh.sp(c).getInt("ovozimQat", 1))
                    .put("yozyapti", yozyapti).put("foiz", foiz).put("xato", xato).put("sinov", sinovNatija).toString();
        } catch (Exception e) { return "{}"; }
    }

    static void ochir(Context c) {
        toxta = true;
        fayl(c).delete();
        synchronized (Ovozim.class) { iz = null; }
        sinovNatija = ""; xato = "";
        Hamroh.sp(c).edit().putBoolean("ovozim", false).apply();
    }

    // ---------- model ----------
    static synchronized float[] belgi(Context c, float[] x, int n) throws Exception {
        if (ses == null) {
            try (InputStream in = c.getAssets().open("ovozim.onnx"); OrtSession.SessionOptions o = new OrtSession.SessionOptions()) {
                ByteArrayOutputStream b = new ByteArrayOutputStream();
                byte[] t = new byte[65536];
                for (int k; (k = in.read(t)) > 0; ) b.write(t, 0, k);
                o.setIntraOpNumThreads(2);
                o.addConfigEntry("session.intra_op.allow_spinning", "0");
                ses = OrtEnvironment.getEnvironment().createSession(b.toByteArray(), o);
            }
        }
        double q = 0;
        for (int i = 0; i < n; i++) q += (double) x[i] * x[i];
        float k = (float) (0.0316 / (Math.sqrt(q / Math.max(1, n)) + 1e-9));       // balandligi bir xil bo'lsin
        float[] y = new float[n];
        for (int i = 0; i < n; i++) y[i] = Math.max(-1, Math.min(1, x[i] * k));
        try (OnnxTensor t = OnnxTensor.createTensor(OrtEnvironment.getEnvironment(), FloatBuffer.wrap(y), new long[]{1, n});
             OrtSession.Result r = ses.run(Collections.singletonMap("x", t))) {
            FloatBuffer f = ((OnnxTensor) r.get(0)).getFloatBuffer();
            float[] e = new float[f.remaining()];
            f.get(e);
            return birlik(e);
        }
    }

    static float[] birlik(float[] e) {
        double s = 0;
        for (float v : e) s += (double) v * v;
        float k = (float) (1 / (Math.sqrt(s) + 1e-9));
        for (int i = 0; i < e.length; i++) e[i] *= k;
        return e;
    }

    static float kopaytma(float[] a, float[] b) { float s = 0; for (int i = 0; i < Math.min(a.length, b.length); i++) s += a[i] * b[i]; return s; }

    private static synchronized float[][] izOl(Context c) {
        if (iz != null) return iz;
        try (DataInputStream d = new DataInputStream(new FileInputStream(fayl(c)))) {
            int m = d.readInt(), n = d.readInt();
            if (m < 1 || m > 8 || n < 16 || n > 4096) return null;
            float[][] z = new float[m][n];
            for (float[] a : z) for (int i = 0; i < n; i++) a[i] = d.readFloat();
            return iz = z;
        } catch (Exception e) { return null; }
    }

    // -1..1: qanchalik Gojo'ga o'xshaydi
    static float ball(Context c, float[] x, int n) throws Exception {
        float[][] z = izOl(c);
        if (z == null) return 1;
        float[] e = belgi(c, x, n);
        float b = -1;
        for (float[] a : z) b = Math.max(b, kopaytma(a, e));
        return b;
    }

    // yozib olingan gap (16 kHz, 16 bit) Gojo'nikimi; o'chiq yoki xato bo'lsa ha
    static boolean mos(Context c, byte[] pcm) {
        if (!yoniq(c)) return true;
        try {
            int m = pcm.length / 2 / BOLAK, n = 0;
            double[] r = new double[m];
            double eng = 0;
            for (int k = 0; k < m; k++) {
                double q = 0;
                for (int i = 0; i < BOLAK; i++) { int v = (short) ((pcm[2 * (k * BOLAK + i)] & 0xFF) | (pcm[2 * (k * BOLAK + i) + 1] << 8)); q += (double) v * v; }
                eng = Math.max(eng, r[k] = Math.sqrt(q / BOLAK));
            }
            float[] x = new float[Math.min(m, 75) * BOLAK];
            for (int k = 0; k < m && n < x.length; k++) if (r[k] > Math.max(eng * 0.12, 200))
                for (int i = 0; i < BOLAK; i++) x[n++] = (short) ((pcm[2 * (k * BOLAK + i)] & 0xFF) | (pcm[2 * (k * BOLAK + i) + 1] << 8)) / 32768f;
            return n < BOLAK * 4 || ball(c, x, n) >= chegara(c, n / BOLAK);
        } catch (Throwable e) { xato = String.valueOf(e.getMessage()); return true; }
    }

    static void isit(Context c) {
        if (!yoniq(c)) return;
        new Thread(() -> { try { ball(c, new float[16000], 16000); } catch (Throwable e) { xato = String.valueOf(e.getMessage()); } }, "ovozim-isit").start();
    }

    // qisqa gapda ishonch kam bo'ladi: chegara yumshaydi
    static float chegara(Context c, int bolak) {
        int q = Hamroh.sp(c).getInt("ovozimQat", 1);
        float t = q <= 0 ? PAST : q == 1 ? ORTA : BALAND;
        return bolak >= 38 ? t : bolak >= 24 ? t - 0.06f : t - 0.13f;
    }
    static final float PAST = 0.28f, ORTA = 0.36f, BALAND = 0.46f;      // sun'iy ovozlarda o'lchangan (ovoz-sinov/kim)

    // ---------- o'rganish va sinash ----------
    interface Yakun { void tugadi(); }

    static void yoz(final Context c0, final boolean sinov, final Yakun y) {
        final Context c = c0.getApplicationContext();
        if (Hamroh.band()) { xato = "Avval Kei bilan suhbatni tugat"; return; }
        synchronized (Ovozim.class) { if (yozyapti) return; yozyapti = true; }
        foiz = 0; xato = ""; toxta = false; sinovNatija = "";
        new Thread(() -> {
            AudioRecord ar = null;
            try {
                Thread.sleep(700);              // "Hey Kei" mikrofonni bo'shatib ulgursin
                int min = AudioRecord.getMinBufferSize(16000, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
                ar = new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, 16000, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, Math.max(min, 16000));
                if (ar.getState() != AudioRecord.STATE_INITIALIZED) throw new Exception("Mikrofon ochilmadi");
                ar.startRecording();
                int kerak = sinov ? 16000 * 5 / 2 : KERAK, bor = 0, ketma = 0;
                float[] x = new float[kerak + BOLAK];
                short[] s = new short[BOLAK];
                double fon = 200;
                long t0 = System.currentTimeMillis(), chek = sinov ? 12000 : 75000;
                while (!toxta && bor < kerak && System.currentTimeMillis() - t0 < chek) {
                    int n = 0;
                    while (n < BOLAK) { int r = ar.read(s, n, BOLAK - n); if (r <= 0) throw new Exception("Mikrofon uzildi"); n += r; }
                    double q = 0;
                    for (short v : s) q += (double) v * v;
                    double rms = Math.sqrt(q / BOLAK);
                    boolean ovoz = rms > Math.max(fon * 2, 260);
                    fon = rms < fon ? fon * 0.8 + rms * 0.2 : Math.min(rms, fon * 1.005);
                    ketma = ovoz ? ketma + 1 : 0;
                    if (ketma >= 2) { for (int i = 0; i < BOLAK; i++) x[bor + i] = s[i] / 32768f; bor += BOLAK; }
                    foiz = Math.min(99, bor * 100 / kerak);
                }
                ar.stop(); ar.release(); ar = null;
                if (toxta) return;
                if (sinov) {
                    if (bor < 16000) throw new Exception("Ovozing eshitilmadi");
                    float b = ball(c, x, bor), ch = chegara(c, bor / BOLAK);
                    sinovNatija = (b >= ch ? "ha " : "yoq ") + Math.round(b * 100) + " " + Math.round(ch * 100);
                } else {
                    if (bor < KERAK) throw new Exception("Gap yetmadi, balandroq o'qib qayta urin");
                    float[][] z = organ(c, x, bor);
                    try (DataOutputStream d = new DataOutputStream(new FileOutputStream(fayl(c)))) {
                        d.writeInt(z.length); d.writeInt(z[0].length);
                        for (float[] a : z) for (float v : a) d.writeFloat(v);
                    }
                    synchronized (Ovozim.class) { iz = z; }
                    Hamroh.sp(c).edit().putBoolean("ovozim", true).apply();
                }
                foiz = 100;
            } catch (Throwable e) { xato = String.valueOf(e.getMessage()); }
            finally {
                if (ar != null) try { ar.stop(); ar.release(); } catch (Exception e) { }
                yozyapti = false;
                if (y != null) y.tugadi();
            }
        }, "ovozim-yoz").start();
    }

    static void bekor() { toxta = true; }

    // 3 soniyalik bo'laklarning o'rtachasi: biri toza, biri sun'iy shovqin bilan (ko'chada ham tanisin)
    static float[][] organ(Context c, float[] x, int n) throws Exception {
        int L = 48000, Q = 24000;
        List<float[]> t = new ArrayList<>(), sh = new ArrayList<>();
        for (int i = 0; i + L <= n; i += Q) {
            float[] a = java.util.Arrays.copyOfRange(x, i, i + L);
            t.add(belgi(c, a, L));
            sh.add(belgi(c, shovqin(a, i), L));
        }
        float[] o = orta(t);
        float eng = 1;
        for (float[] e : t) eng = Math.min(eng, kopaytma(o, e));
        if (eng < 0.5f) throw new Exception("Atrofda boshqa ovoz bor ekan, jimroq joyda qayta o'qi");
        return new float[][]{o, orta(sh)};
    }

    private static float[] orta(List<float[]> l) {
        float[] o = new float[l.get(0).length];
        for (float[] e : l) for (int i = 0; i < o.length; i++) o[i] += e[i];
        return birlik(o);
    }

    private static float[] shovqin(float[] a, long urug) {
        Random r = new Random(urug + 7);
        int n = a.length;
        float[] y = a.clone();
        for (int k = 0; k < 40; k++) {              // xona aks-sadosi
            int d = 80 + r.nextInt(3000);
            float g = (float) (r.nextGaussian() * 0.25 * Math.exp(-d / 900.0));
            for (int i = d; i < n; i++) y[i] += g * a[i - d];
        }
        double qy = 0, qs = 0;
        float[] s = new float[n];
        float past = 0;
        for (int i = 0; i < n; i++) { past = past * 0.8f + (float) r.nextGaussian() * 0.2f; s[i] = past; qs += past * past; qy += y[i] * y[i]; }
        float k = (float) (Math.sqrt(qy / (qs + 1e-9)) / Math.pow(10, 8 / 20.0));
        for (int i = 0; i < n; i++) y[i] += s[i] * k;
        return y;
    }

    // ---------- darvoza: suhbat paytida mikrofon oldida turadi ----------
    static final int KUT = 0, TEKSHIR = 1, OCHIQ = 2, YOPIQ = 3;

    static class Darvoza {
        int holat = KUT;
        long otdi = 0;                                       // oxirgi marta Gojo deb topilgan vaqt
        float oxirgi = 0;
        private final Context c;
        private final ArrayDeque<byte[]> kutgan = new ArrayDeque<>();     // hali yuborilmagan tovush
        private final ArrayDeque<byte[]> gap = new ArrayDeque<>();        // faqat ovozli bo'laklar (ko'pi 2,5 s)
        private int ovozli = 0, sukut = 0, keyingi = 0, yomon = 0, ketma = 0;

        Darvoza(Context c) { this.c = c; }

        void tozala() { holat = KUT; kutgan.clear(); gap.clear(); ovozli = sukut = keyingi = yomon = ketma = 0; }

        private void gapga(byte[] b) { gap.addLast(b); if (gap.size() > 63) gap.pollFirst(); }

        float ball(int nechta) throws Exception {
            int bosh = Math.max(0, gap.size() - nechta), k = 0, n = 0;
            float[] x = new float[(gap.size() - bosh) * BOLAK];
            for (byte[] b : gap) if (k++ >= bosh) for (int i = 0; i + 1 < b.length && n < x.length; i += 2) x[n++] = (short) ((b[i] & 0xFF) | (b[i + 1] << 8)) / 32768f;
            return oxirgi = Ovozim.ball(c, x, n);
        }

        float ch(int bolak) { return chegara(c, bolak); }

        private float yengillik() { return System.currentTimeMillis() - otdi < 15000 ? 0.04f : 0; }

        private List<byte[]> och() {
            holat = OCHIQ; otdi = System.currentTimeMillis(); yomon = 0; keyingi = ovozli + 40;
            List<byte[]> l = new ArrayList<>(kutgan);
            kutgan.clear();
            return l;
        }

        // null = serverga jimlik ketsin; aks holda shu bo'laklar ketadi (ochiq paytda bittasi: hozirgisi)
        List<byte[]> qadam(byte[] b, boolean ovoz) {
            try {
                ketma = ovoz ? ketma + 1 : 0;
                if (ovoz) { ovozli++; sukut = 0; gapga(b); } else sukut++;
                switch (holat) {
                    case KUT:
                        kutgan.addLast(b);
                        if (kutgan.size() > 25) kutgan.pollFirst();
                        if (ketma >= 2) { holat = TEKSHIR; while (gap.size() > 2) gap.pollFirst(); ovozli = 2; keyingi = 25; }
                        return null;
                    case TEKSHIR:
                        kutgan.addLast(b);
                        if (kutgan.size() > 110) kutgan.pollFirst();
                        if (ovozli >= keyingi && ovoz) {
                            if (ball(63) >= ch(Math.min(63, ovozli)) - yengillik()) return och();
                            keyingi = ovozli + 13;
                            if (ovozli >= 60) { yop(); return null; }
                        } else if (sukut >= 7) {
                            if (ovozli < 4) { holat = KUT; return null; }              // taqillash yoki uzuq so'z: hukm chiqarmaydi, lekin unutmaydi ham
                            if (ball(63) >= ch(Math.min(63, ovozli)) - yengillik()) return och();
                            yop();
                        }
                        return null;
                    case OCHIQ:
                        if (sukut > 45) { tozala(); return Collections.singletonList(b); }
                        if (ovoz && ovozli >= keyingi) {
                            keyingi = ovozli + 25;
                            // gap o'rtasida boshqa odam yoki televizor davom ettirsa, yopiladi (ikki marta tekshirib)
                            if (ball(40) < ch(40) - 0.1f) { if (++yomon >= 2) { yop(); return null; } }
                            else { yomon = 0; otdi = System.currentTimeMillis(); }
                        }
                        return Collections.singletonList(b);
                    default:                                                             // YOPIQ
                        kutgan.addLast(b);
                        while (kutgan.size() > 32) kutgan.pollFirst();
                        if (sukut > 15) { tozala(); return null; }
                        if (ovoz && ovozli >= keyingi) {
                            keyingi = ovozli + 25;
                            if (ball(38) >= ch(38)) return och();                // Gojo gapga qo'shildi
                        }
                        return null;
                }
            } catch (Throwable e) {
                // model ishlamasa Kei kar bo'lib qolmasin
                xato = String.valueOf(e.getMessage());
                holat = OCHIQ; keyingi = Integer.MAX_VALUE;
                List<byte[]> l = new ArrayList<>(kutgan); kutgan.clear();
                if (l.isEmpty() || l.get(l.size() - 1) != b) l.add(b);
                return l;
            }
        }

        private void yop() { holat = YOPIQ; keyingi = ovozli + 25; yomon = 0; }
    }
}
