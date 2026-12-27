package uz.zaveron.kei;

import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtSession;
import android.content.Context;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.os.Handler;
import android.os.Looper;
import java.io.File;
import java.io.InputStream;
import java.nio.FloatBuffer;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.TimeUnit;
import okhttp3.OkHttpClient;
import org.json.JSONArray;
import org.json.JSONObject;

// Zulmat ovozlari: gapni kim aytgan bo'lsa ham (telefon ovozi yoki jonli ovoz), uning tusini Gojo tanlagan ovozga almashtiradi.
// Aytilish o'zgarmaydi, faqat odam almashadi. Hammasi telefonda hisoblanadi. Model: OpenVoice V2 (MyShell, MIT).
// Jarvis va Ultron ovozlari haqiqiy odamniki emas: kompyuterda yasalgan (app/kei/tus.json: har biri 256 son).
final class Tus {
    private static final String BAZA = "https://github.com/zaveronlabs/treyder-bot/releases/download/kei-ovoz/";
    private static final String[][] FAYL = {
            {BAZA + "tus_c_16.onnx", "3738290", "ddb773d9fc82a56635796d2508a89a4db43c3b5adbdeec0c9a3b1af9915013b5"},
            {BAZA + "tus_b_16.onnx", "28989581", "d191199f2c3d4ed7e020664bb50043e23eeddbc4cbca6c496ef56aeec0cdae9d"},
            {BAZA + "tus_a_16.onnx", "37343281", "7dbe656251582fb123c360f8f688e5ae5c722fd65ab226ae6ff4b2b1cca9ef2d"}};
    static final float KERAK_TEZ = 0.7f;            // ovozdan shuncha marta tez ulgurmasa, eski ovoz qoladi
    static volatile String oxirgiXato = "";
    private static volatile boolean yuklanyapti = false;
    private static long oxUrinish = 0;
    private static Model model;
    private static JSONObject belgilar;
    private static Handler h;
    private static final Runnable BOSHAT = () -> new Thread(Tus::boshat).start();

    // ---------- fayllar ----------
    static boolean tayyor(Context c) {
        for (String[] f : FAYL) if (UzOvoz.fayl(c, f[0]).length() != Long.parseLong(f[1])) return false;
        return true;
    }

    // telefon ovozi ham shu yadrolarda hisoblanadi: ikkalasi birga ovozdan necha marta tez
    static float tezlik(Context c, boolean telefonOvozi) {
        float t = Hamroh.sp(c).getFloat("tusTez", 0), u = telefonOvozi ? Hamroh.sp(c).getFloat("uzTez", 0) : 0;
        return t <= 0 ? 0 : u <= 0 ? t : 1 / (1 / t + 1 / u);
    }

    static boolean sekin(Context c) { float t = Hamroh.sp(c).getFloat("tusTez", 0); return t > 0 && t < KERAK_TEZ && !eskirgan(c); }
    // telefon band paytda o'lchangan bo'lishi mumkin: sekin chiqqan natija bir soatdan keyin qayta o'lchanadi
    private static boolean eskirgan(Context c) { return Math.abs(System.currentTimeMillis() - Hamroh.sp(c).getLong("tusVaqt", 0)) > 3600000L; }

    static String holat(Context c) {
        try {
            long jami = 0, bor = 0;
            for (String[] f : FAYL) { long n = Long.parseLong(f[1]); File x = UzOvoz.fayl(c, f[0]); jami += n; bor += x.length() == n ? n : new File(x.getPath() + ".part").length(); }
            return new JSONObject().put("tayyor", tayyor(c)).put("yuklanyapti", yuklanyapti).put("foiz", (int) (Math.min(bor, jami) * 100 / jami)).put("mb", (int) (jami / 1000000))
                    .put("sekin", sekin(c)).put("tez", Hamroh.sp(c).getFloat("tusTez", 0)).put("birga", tezlik(c, UzOvoz.yoniq(c))).put("xato", oxirgiXato).toString();
        } catch (Exception e) { return "{}"; }
    }

    // o'zi faqat Wi-Fi'da yuklaydi; tugma bosilsa, istalgan internetda
    static synchronized void yukla(Context ctx, boolean majbur) {
        final Context c = ctx.getApplicationContext();
        if (yuklanyapti || tayyor(c)) return;
        if (!majbur) {
            if (!Hamroh.zulmat(c) || System.currentTimeMillis() - oxUrinish < 10 * 60000L) return;
            try { ConnectivityManager m = (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE); if (m.getActiveNetwork() == null || m.isActiveNetworkMetered()) return; } catch (Exception e) { return; }
        }
        oxUrinish = System.currentTimeMillis();
        yuklanyapti = true;
        oxirgiXato = "";
        new Thread(() -> {
            try {
                OkHttpClient cl = new OkHttpClient.Builder().connectTimeout(15, TimeUnit.SECONDS).readTimeout(40, TimeUnit.SECONDS).build();
                for (String[] f : FAYL) for (int u = 0; ; u++) {
                    try { UzOvoz.bitta(c, cl, f); break; }
                    catch (Exception e) { if (u >= 4) throw e; Thread.sleep(1500L * (u + 1)); }
                }
            } catch (Exception e) { oxirgiXato = "Yuklab bo'lmadi: " + e.getMessage(); }
            finally { yuklanyapti = false; }
        }, "tus-yukla").start();
    }

    // ---------- model ----------
    static final class Model {
        final OrtEnvironment env = OrtEnvironment.getEnvironment();
        final OrtSession a, b, c;
        Model(File pa, File pb, File pc, int oqim) throws Exception {
            try (OrtSession.SessionOptions o = new OrtSession.SessionOptions()) {
                o.setIntraOpNumThreads(oqim); o.setInterOpNumThreads(1); o.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT); UzMiya.tinch(o);
                a = env.createSession(pa.getPath(), o); b = env.createSession(pb.getPath(), o); c = env.createSession(pc.getPath(), o);
            }
        }
        private OnnxTensor t(float[] d, long... s) throws Exception { return OnnxTensor.createTensor(env, FloatBuffer.wrap(d), s); }
        private static float[] ol(OrtSession.Result r) throws Exception { FloatBuffer f = ((OnnxTensor) r.get(0)).getFloatBuffer(); float[] o = new float[f.remaining()]; f.get(o); return o; }

        // kimning ovozi ekanini bildiradigan 256 son (x: 22050 Hz)
        synchronized float[] belgi(float[] x, int n) throws Exception {
            float[] y = new float[n / 256 * 256 + 768];
            System.arraycopy(x, 0, y, 384, n / 256 * 256);
            try (OnnxTensor k = t(y, 1, y.length); OrtSession.Result r = c.run(java.util.Collections.singletonMap("x", k))) { return ol(r); }
        }
        // x: (T*256 + 768) namuna; faqat [bosh, bosh+n) kadrlarning tovushi qaytadi
        synchronized float[] yur(float[] x, float[] eps, int T, float[] src, float[] tgt, int bosh, int n) throws Exception {
            float[] z;
            Map<String, OnnxTensor> k = new HashMap<>();
            try {
                k.put("x", t(x, 1, x.length)); k.put("eps", t(eps, 1, 192, T)); k.put("src", t(src, 1, 256, 1)); k.put("tgt", t(tgt, 1, 256, 1));
                try (OrtSession.Result r = a.run(k)) { z = ol(r); }
            } finally { for (OnnxTensor v : k.values()) v.close(); }
            int m = n + 2 * CHET;
            float[] q = new float[192 * m];
            for (int i = 0; i < 192; i++) System.arraycopy(z, i * T + bosh - CHET, q, i * m, m);
            try (OnnxTensor v = t(q, 1, 192, m); OrtSession.Result r = b.run(java.util.Collections.singletonMap("z", v))) {
                return Arrays.copyOfRange(ol(r), CHET * 256, (CHET + n) * 256);
            }
        }
        void close() { try { a.close(); b.close(); c.close(); } catch (Exception e) { } }
    }

    private static synchronized Model ol(Context c) throws Exception {
        if (h == null) h = new Handler(Looper.getMainLooper());
        h.removeCallbacks(BOSHAT);
        if (model != null) return model;
        try { android.system.Os.setenv("ORT_DISABLE_TELEMETRY", "1", true); } catch (Exception e) { }
        SharedPreferences p = Hamroh.sp(c);
        int oq = p.getInt("tusOqim", 4);
        model = new Model(UzOvoz.fayl(c, FAYL[2][0]), UzOvoz.fayl(c, FAYL[1][0]), UzOvoz.fayl(c, FAYL[0][0]), oq);
        float tz = p.getFloat("tusTez", 0);
        if (tz >= 1.3f || tz > 0 && !eskirgan(c)) { ulch(model, 12, 1); return model; }       // tezligi ma'lum: faqat qizdirib qo'yamiz, suhbat kutib qolmaydi
        tz = ulch(model, 96, 3);
        if (tz < 2.5 && !p.contains("tusOqim")) {                     // ba'zi telefonlarda ikki kuchli yadro to'rttadan tezroq: bir marta solishtiriladi
            Model m2 = new Model(UzOvoz.fayl(c, FAYL[2][0]), UzOvoz.fayl(c, FAYL[1][0]), UzOvoz.fayl(c, FAYL[0][0]), 2);
            float t2 = ulch(m2, 96, 3);
            if (t2 > tz) { model.close(); model = m2; tz = t2; oq = 2; } else m2.close();
        }
        p.edit().putFloat("tusTez", tz).putLong("tusVaqt", System.currentTimeMillis()).putInt("tusOqim", oq).apply();
        return model;
    }

    // ovozdan necha marta tez (birinchi hisob doim sekin, u o'lchanmaydi)
    private static float ulch(Model m, int n, int marta) throws Exception {
        int T = CHAP + n + CHET + ONG;
        float[] x = new float[T * 256 + 768], e = new float[192 * T], g = new float[256];
        double eng = 1e9;
        for (int i = 0; i < marta; i++) { long t = System.nanoTime(); m.yur(x, e, T, g, g, CHAP, n); if (i > 0) eng = Math.min(eng, (System.nanoTime() - t) / 1e9); }
        return (float) (n * 256 / 22050.0 / eng);
    }

    private static synchronized void boshat() { Model m = model; model = null; if (m != null) synchronized (m) { m.close(); } }
    static void keyinBoshat() { if (h != null) { h.removeCallbacks(BOSHAT); h.postDelayed(BOSHAT, 8 * 60000L); } }

    // suhbat boshlanishida xotiraga oladi, birinchi gap kutib qolmasin
    static void isit(Context c) {
        if (!Hamroh.zulmat(c) || !tayyor(c) || sekin(c)) { yukla(c, false); return; }
        new Thread(() -> { try { ol(c); } catch (Throwable e) { oxirgiXato = "Ochilmadi: " + e.getMessage(); } }, "tus-isit").start();
    }

    private static float[] son(JSONArray a) throws Exception { float[] f = new float[256]; for (int i = 0; i < 256; i++) f[i] = (float) a.getDouble(i); return f; }

    // manba: gapni aslida kim aytadi ("m1" telefonning erkak ovozi; "mp3" noma'lum). null bo'lsa, eski usul (Fon) ishlaydi
    static Yur och(Context c, String manba) {
        if (!tayyor(c) || sekin(c)) return null;
        try {
            Model m = ol(c);
            if (sekin(c)) { boshat(); return null; }
            return yasa(c, m, manba);
        } catch (Throwable e) { oxirgiXato = "Ishlamadi: " + e.getMessage(); return null; }
    }

    private static Yur yasa(Context c, Model m, String manba) throws Exception {
            synchronized (Tus.class) {
                if (belgilar == null) try (InputStream in = c.getAssets().open("kei/tus.json")) {
                    java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream(); byte[] b = new byte[8192]; int n;
                    while ((n = in.read(b)) > 0) o.write(b, 0, n);
                    belgilar = new JSONObject(o.toString("UTF-8"));
                }
            }
            float[] src = null;
            String saq = Hamroh.sp(c).getString("tusM_" + manba, "");
            if (belgilar.has(manba)) src = son(belgilar.getJSONArray(manba)); else if (!saq.isEmpty()) src = son(new JSONArray(saq));
            Yur y = new Yur(m, src, son(belgilar.getJSONArray(Fon.tur(c) == 1 ? "ultron" : "jarvis")));
            if (src == null && !"mp3".equals(manba)) y.saqla = g -> { JSONArray a = new JSONArray(); try { for (float v : g) a.put(Math.round(v * 1e6) / 1e6); } catch (Exception e) { return; } Hamroh.sp(c).edit().putString("tusM_" + manba, a.toString()).apply(); };
            // telefon zo'rg'a ulgursa, gap o'rtasida uzilmasligi uchun boshida bir oz yig'ib olinadi
            float tz = tezlik(c, "m1".equals(manba));
            y.zaxira = (int) (48000 * (tz >= 1.3f ? 0 : tz >= 1 ? 0.3 : tz >= 0.8f ? 0.8 : 1.6));
            return y;
    }

    // ---------- oqim: 24 kHz kiradi, 24 kHz chiqadi ----------
    static final int CHAP = 64, ONG = 12, CHET = 8;        // har bo'lak atrofidan shuncha kadr ko'rib hisoblanadi (choki bilinmaydi)

    interface Saqla { void ber(float[] g); }

    static final class Yur {
        private final Model m;
        private final float[] tgt;
        private float[] src;
        Saqla saqla;
        private final Qayta kir = new Qayta(147, 160), chiq = new Qayta(160, 147);
        private float[] x = new float[22050 * 4];           // x[0] = (hozirgi kadr - CHAP) * 256 - 384 namuna
        private int xn = CHAP * 256 + 384;
        private float[] eps = new float[192 * 512];         // kadrma-kadr shovqin: qo'shni bo'laklarda bir xil bo'lishi kerak
        private final Random r = new Random(7);
        private int en = 0;
        private int nechanchi = 0;
        boolean shosh = false;
        int zaxira = 0;                                     // tovush chiqa boshlashidan oldin yig'iladigan bayt
        private java.io.ByteArrayOutputStream yig = new java.io.ByteArrayOutputStream();
        private float[] tanish = new float[0];              // manba noma'lum bo'lsa, uning boshidagi gaplari
        private float baland = 0.1f;

        Yur(Model m, float[] src, float[] tgt) { this.m = m; this.src = src; this.tgt = tgt; }

        byte[] ishla(byte[] b) throws Exception {
            float[] f = new float[b.length / 2];
            for (int i = 0; i < f.length; i++) f[i] = (short) ((b[2 * i] & 0xFF) | (b[2 * i + 1] << 8)) / 32768f;
            qosh(kir.ber(f));
            if (src == null) { if (tanish.length < 22050 * 2) return new byte[0]; src = m.belgi(tanish, tanish.length); }
            java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream();
            while (true) {
                int ong = nechanchi == 0 ? 4 : ONG, bor = (xn - 768) / 256 - CHAP - CHET - ong, eng = nechanchi == 0 ? 12 : nechanchi == 1 || shosh ? 24 : nechanchi == 2 ? 48 : 96;      // birinchi tovush tez chiqsin, keyin katta bo'lak tejamli
                if (bor < eng) break;
                qadam(Math.min(bor, 96), ong, o);
            }
            if (yig == null) return o.toByteArray();
            yig.write(o.toByteArray());
            if (yig.size() == 0 || yig.size() < zaxira) return new byte[0];
            byte[] y = yig.toByteArray(); yig = null;
            if (zaxira <= 48000 * 0.4) zaxira = 0; else zaxira /= 2;          // zaxira javob boshida kerak: keyingi gaplarda u nuqtadan keyingi to'xtashga aylanardi
            return y;
        }

        // gap tugadi: qolgani chiqadi, keyingi gap toza boshlanadi
        byte[] tugat() throws Exception {
            java.io.ByteArrayOutputStream o = yig != null ? yig : new java.io.ByteArrayOutputStream();
            yig = new java.io.ByteArrayOutputStream();
            qosh(kir.ber(new float[40]));
            int qoldi = (xn - 384 - CHAP * 256 + 255) / 256;
            if (saqla != null && tanish.length > 22050 * 3) { src = m.belgi(tanish, tanish.length); saqla.ber(src); saqla = null; }
            if (src == null && qoldi > 20) src = m.belgi(tanish, tanish.length);
            if (src != null && qoldi > 0) {
                float[] nol = new float[(CHET + ONG + 2) * 256 + 768];
                float[] y = tanish; Saqla s = saqla; saqla = null; qosh(nol); saqla = s; tanish = y;
                while (qoldi > 0) { int n = Math.min(qoldi, 96); qadam(n, ONG, o); qoldi -= n; }
                pcm(chiq.ber(new float[40]), o);
            }
            Arrays.fill(x, 0, Math.min(x.length, CHAP * 256 + 384), 0); xn = CHAP * 256 + 384; en = 0; nechanchi = 0; kir.tozala(); chiq.tozala();
            return o.toByteArray();
        }

        private void qosh(float[] f) {
            if (x.length < xn + f.length) x = Arrays.copyOf(x, Math.max(xn + f.length, x.length * 2));
            System.arraycopy(f, 0, x, xn, f.length); xn += f.length;
            if ((src == null || saqla != null) && tanish.length < 22050 * 8) { int k = tanish.length; tanish = Arrays.copyOf(tanish, k + f.length); System.arraycopy(f, 0, tanish, k, f.length); }
        }

        private void qadam(int n, int ong, java.io.ByteArrayOutputStream o) throws Exception {
            int T = CHAP + n + CHET + ong;
            if (eps.length < 192 * T) eps = Arrays.copyOf(eps, 192 * T);
            for (; en < T; en++) for (int i = 0; i < 192; i++) eps[en * 192 + i] = (float) r.nextGaussian() * 0.3f;
            float[] e = new float[192 * T];
            for (int t = 0; t < T; t++) for (int i = 0; i < 192; i++) e[i * T + t] = eps[t * 192 + i];
            pcm(chiq.ber(m.yur(Arrays.copyOf(x, T * 256 + 768), e, T, src, tgt, CHAP, n)), o);
            System.arraycopy(x, n * 256, x, 0, xn - n * 256); xn -= n * 256;
            System.arraycopy(eps, n * 192, eps, 0, (T - n) * 192); en = T - n;
            nechanchi++;
        }

        // balandligi bir tekis bo'ladi va qarsillamaydi
        private void pcm(float[] f, java.io.ByteArrayOutputStream o) {
            byte[] b = new byte[f.length * 2];
            for (int i = 0; i < f.length; i++) {
                float a = Math.abs(f[i]);
                baland += (Math.max(0.05f, a) - baland) * (a > baland ? 0.01f : 0.00005f);
                float v = f[i] * (float) Math.min(2.6, 0.62 / (baland + 0.12)), m = Math.abs(v);
                if (m > 0.7f) v = Math.signum(v) * (0.7f + 0.28f * (float) Math.tanh((m - 0.7f) / 0.28f));
                int k = Math.round(v * 32767); b[2 * i] = (byte) k; b[2 * i + 1] = (byte) (k >> 8);
            }
            o.write(b, 0, b.length);
        }
    }

    // chastotani L/M marta o'zgartiradi, bo'laklar orasida uzilmaydi
    static final class Qayta {
        private static final int YON = 16;
        private final int L, M;
        private final float[][] k;
        private float[] q = new float[2 * YON];
        private long i;             // keyingi chiqish namunasining joyi, 1/L birlikda (q[YON-1] dan)
        Qayta(int L, int M) {
            this.L = L; this.M = M; k = new float[L][2 * YON];
            double kes = Math.min(1.0, (double) L / M) * 0.96;
            for (int p = 0; p < L; p++) {
                double s = 0;
                for (int j = 0; j < 2 * YON; j++) {
                    double d = j - (YON - 1) - (double) p / L, a = Math.PI * d * kes, w = 0.5 + 0.5 * Math.cos(Math.PI * d / YON);
                    double v = (Math.abs(a) < 1e-9 ? 1 : Math.sin(a) / a) * (Math.abs(d) >= YON ? 0 : w); k[p][j] = (float) v; s += v;
                }
                for (int j = 0; j < 2 * YON; j++) k[p][j] /= s;
            }
        }
        void tozala() { q = new float[2 * YON]; i = 0; }
        float[] ber(float[] f) {
            float[] y = Arrays.copyOf(q, q.length + f.length); System.arraycopy(f, 0, y, q.length, f.length);
            int n = 0; float[] o = new float[(int) ((long) y.length * L / M) + 2];
            while (i / L + 2 * YON <= y.length) {
                int s = (int) (i / L); float[] w = k[(int) (i % L)]; float v = 0;
                for (int j = 0; j < 2 * YON; j++) v += y[s + j] * w[j];
                o[n++] = v; i += M;
            }
            int t = (int) Math.min(i / L, y.length); q = Arrays.copyOfRange(y, t, y.length); i -= (long) t * L;
            return Arrays.copyOf(o, n);
        }
    }
}
