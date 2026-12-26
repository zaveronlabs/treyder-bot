package uz.zaveron.kei;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

// Telefonda ishlaydigan o'zbekcha ovoz: fayllarini bir marta yuklab oladi, keyin internetsiz va limitsiz o'qiydi (UzMiya).
final class UzOvoz {
    private static final String BAZA = "https://huggingface.co/islomov/gapi-uz-gapiring-v2/resolve/6d66dbee4024c3a04b0ef7c74f035ff06251d758/edge/";
    // nomi, hajmi, sha-256: boshqa fayl kelib qolsa qabul qilinmaydi
    private static final String[][] FAYL = {
            {"bundle.json", "10703", "f11272898d253ddb89bb89504c4a6460e2671ee0cd3b9ef5645fe2c455f2464f"},
            {"tokenizer.json", "130097", "7f210615ab309434b398f8b0323d68215b244ecca692a81652ea0c67cd1c2b44"},
            {"voices/f1.bin", "266240", "194afc40c3242ba672fde4913fef68379db53ef2ad7a7ec6321f4cac93fc7668"},
            {"text_conditioner_int8.onnx", "8274203", "0e2b36275200e0ec547dd45638b08b01faad01aa8f2d0ec52214f51a76d0eda1"},
            {"flow_lm_flow_int8.onnx", "10048804", "7baffd61cf0e6e75995756526749e09c1a751aa6b254ca031c5c677408cc4703"},
            {"mimi_decoder_int8.onnx", "22599552", "7008df92f364372980819258bae820427ffb7ec6cf8c5b5f61e7be69e76a2af6"},
            {"flow_lm_main_int8.onnx", "76290641", "a5af4e0e4a4126b449179737209a38140ce2fb15d2810d98f90162c439dc0d75"}};
    // "Zulmat" rejimidagi erkak ovozi: kichkina fayl, kerak bo'lganda o'zi yuklanadi
    private static final String[] ERKAK = {"voices/m1.bin", "266240", "d0414c245e37d8a03d8a4a797485aad28a7b02cb88b915cdbaf42be923f7b759"};
    static volatile String oxirgiXato = "";
    private static volatile boolean yuklanyapti = false;
    private static UzMiya miya;
    private static final Handler H = new Handler(Looper.getMainLooper());
    private static final Runnable BOSHAT = () -> new Thread(UzOvoz::boshat).start();

    private static File papka(Context c) { return new File(c.getFilesDir(), "uzovoz"); }
    static File fayl(Context c, String nom) { return new File(papka(c), nom.substring(nom.lastIndexOf('/') + 1)); }

    static boolean tayyor(Context c) {
        for (String[] f : FAYL) if (fayl(c, f[0]).length() != Long.parseLong(f[1])) return false;
        return true;
    }

    static boolean yoniq(Context c) { return "uz".equals(Hamroh.sp(c).getString("uzXizmat", "")) && tayyor(c); }

    static String holat(Context c) {
        try {
            long jami = 0, bor = 0;
            for (String[] f : FAYL) { long n = Long.parseLong(f[1]); jami += n; if (fayl(c, f[0]).length() == n) bor += n; else bor += new File(fayl(c, f[0]).getPath() + ".part").length(); }
            return new JSONObject().put("tayyor", tayyor(c)).put("yuklanyapti", yuklanyapti).put("foiz", (int) (Math.min(bor, jami) * 100 / jami)).put("mb", (int) (jami / 1000000)).put("xato", oxirgiXato).toString();
        } catch (Exception e) { return "{}"; }
    }

    static synchronized void yukla(Context ctx) {
        final Context c = ctx.getApplicationContext();
        if (yuklanyapti || tayyor(c)) return;
        yuklanyapti = true;
        oxirgiXato = "";
        new Thread(() -> {
            try {
                papka(c).mkdirs();
                OkHttpClient cl = new OkHttpClient.Builder().connectTimeout(15, TimeUnit.SECONDS).readTimeout(40, TimeUnit.SECONDS).build();
                for (String[] f : FAYL) for (int u = 0; ; u++) {
                    try { bitta(c, cl, f); break; }
                    catch (Exception e) { if (u >= 4) throw e; Thread.sleep(1500L * (u + 1)); }    // uzilsa, kelgan joyidan davom etadi
                }
            } catch (Exception e) { oxirgiXato = "Yuklab bo'lmadi: " + e.getMessage(); }
            finally { yuklanyapti = false; }
        }, "uzovoz-yukla").start();
    }

    static void bitta(Context c, OkHttpClient cl, String[] f) throws Exception {
        papka(c).mkdirs();
        File oxir = fayl(c, f[0]), qism = new File(oxir.getPath() + ".part");
        long hajm = Long.parseLong(f[1]);
        if (oxir.length() == hajm) return;
        if (qism.length() > hajm) qism.delete();
        long bor = qism.length();
        if (bor < hajm) {
            Request.Builder rb = new Request.Builder().url(f[0].startsWith("https:") ? f[0] : BAZA + f[0]).header("Accept-Encoding", "identity");
            if (bor > 0) rb.header("Range", "bytes=" + bor + "-");
            try (Response r = cl.newCall(rb.build()).execute()) {
                if (!r.isSuccessful()) throw new java.io.IOException("server " + r.code());
                try (InputStream in = r.body().byteStream(); FileOutputStream o = new FileOutputStream(qism, bor > 0 && r.code() == 206)) {
                    byte[] b = new byte[65536]; int n;
                    while ((n = in.read(b)) > 0) o.write(b, 0, n);
                }
            }
        }
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        try (InputStream in = new FileInputStream(qism)) { byte[] b = new byte[65536]; int n; while ((n = in.read(b)) > 0) md.update(b, 0, n); }
        StringBuilder s = new StringBuilder();
        for (byte x : md.digest()) s.append(String.format(Locale.ROOT, "%02x", x & 0xFF));
        if (!s.toString().equals(f[2])) { if (qism.length() >= hajm) qism.delete(); throw new java.io.IOException("fayl to'liq kelmadi"); }
        if (!qism.renameTo(oxir)) throw new java.io.IOException("saqlab bo'lmadi");
    }

    // ---------- o'qish ----------
    private static synchronized UzMiya ol(Context c) throws Exception {
        H.removeCallbacks(BOSHAT);
        String ovoz = "f1";
        if (Hamroh.zulmat(c)) try {
            if (fayl(c, ERKAK[0]).length() != Long.parseLong(ERKAK[1]))
                bitta(c, new OkHttpClient.Builder().connectTimeout(6, TimeUnit.SECONDS).readTimeout(8, TimeUnit.SECONDS).build(), ERKAK);
            ovoz = "m1";
        } catch (Exception e) { oxirgiXato = "Erkak ovozi yuklanmadi: " + e.getMessage(); }       // internet yo'q: hozircha bor ovozda gapiradi
        if (miya == null) {
            try { android.system.Os.setenv("ORT_DISABLE_TELEMETRY", "1", true); } catch (Exception e) { }
            miya = new UzMiya(papka(c), Hamroh.sp(c).getInt("uzOqim", 2), ovoz);
        } else miya.ovozTanla(ovoz);
        return miya;
    }

    private static synchronized void boshat() { UzMiya m = miya; miya = null; if (m != null) m.close(); }

    // suhbat boshlanishida modelni xotiraga oladi (birinchi gap kutib qolmasin)
    static void isit(Context c) {
        if (!yoniq(c)) return;
        new Thread(() -> { try {
            // birinchi hisob doim sekin bo'ladi: uni suhbatdan oldin, ovozsiz qilib qo'yamiz
            boolean yangi = miya == null;
            UzMiya m = ol(c);
            if (yangi) m.ayt("Ha.", UzMiya.ILIQ, 1, a -> false);
        } catch (Throwable e) { oxirgiXato = "Telefon ovozi ochilmadi: " + e.getMessage(); } }, "uzovoz-isit").start();
    }

    // suhbat tugagach bir ozdan keyin xotirani bo'shatadi
    static void keyinBoshat() { H.removeCallbacks(BOSHAT); H.postDelayed(BOSHAT, 3 * 60000L); }

    static String uslub(String t) {
        String m = t.toLowerCase(Locale.ROOT);
        if (m.contains("[laugh]")) return UzMiya.HAZIL;
        if (m.contains("[sigh]") || m.matches("(?s).*(afsus|attang|essiz|charcha|xafa|og'ri|kechir|achin).*")) return UzMiya.HAMDARD;
        if (m.matches("(?s).*(rostdan|nahot|yo'g'e).*\\?.*")) return UzMiya.QIZIQ;
        return m.endsWith("!") ? UzMiya.QUVNOQ : UzMiya.ILIQ;
    }

    static String matn(String m) {
        m = m.replaceAll("[ʻʼ‘’`]", "'").replaceAll("(?i)[<\\[](laugh|laughter|laughing|laughs|giggles?|chuckles?)[>\\]]", " haha ");
        m = Jonli.toza(m);
        m = GeminiOvoz.XORSIN.matcher(GeminiOvoz.KULGI.matcher(m).replaceAll("[laugh]")).replaceAll("[sigh]");
        m = m.replaceAll("(\\[laugh\\][\\s,.!]*){2,}", "[laugh] ");
        return UzMiya.sonlar(m.replaceAll("[*_#~|]", "").replaceAll("[\\p{So}\\p{Cn}\\x{FE0F}\\x{200D}]", "")).trim();
    }

    // model bir gapni yaxshi o'qiydi: uzun matn gaplarga, juda uzun gap esa vergullarga bo'linadi
    static List<String> bol(String t) {
        List<String> o = new ArrayList<>();
        for (String g : t.split("(?<=[.!?…])\\s+")) {
            for (String v : g.length() <= 240 ? new String[]{g} : g.split("(?<=[,;:])\\s+")) {
                int k = o.size() - 1;
                if (k >= 0 && o.get(k).length() + 1 + v.length() <= 150) o.set(k, o.get(k) + " " + v); else o.add(v);
            }
        }
        return o;
    }

    static boolean ayt(Context c, String gap, GeminiOvoz.Oqim oqim) {
        try {
            String t = matn(gap);
            if (t.replaceAll("\\[[a-z]+\\]", "").replaceAll("[^\\p{L}]", "").isEmpty() && !t.contains("[")) return true;
            final SharedPreferences p = Hamroh.sp(c);
            final float tezlik = p.getFloat("uzTez", 0);
            final boolean[] davom = {true};
            UzMiya m = ol(c);
            final boolean tus = Hamroh.zulmat(c) && Tus.tayyor(c) && !Tus.sekin(c);        // zaxirani o'sha yer yig'adi
            final String zul = !Hamroh.zulmat(c) ? null : Fon.tur(c) == 1 ? UzMiya.JIDDIY : UzMiya.ILIQ;
            for (String b : bol(t)) {
                if (!davom[0]) break;
                final ByteArrayOutputStream y = new ByteArrayOutputStream();
                // telefon ulgurmasa, uzilib qolmasligi uchun gapning faqat yetmaydigan qismi oldindan yig'iladi
                final int kerak = !tus && tezlik > 0 && tezlik < 1.15f ? (int) (48000 * (b.length() / 14.0 * (1.15 - tezlik) + 0.1)) : 0;
                final boolean[] boshlandi = {kerak == 0};
                long t0 = System.nanoTime();
                final Jimlik jm = new Jimlik();        // gaplar orasida uzoq to'xtalib qolmasin
                int n = m.ayt(b, zul != null ? zul : uslub(b), t0, a -> {
                    byte[] d = pcm(jm.ber(a));
                    if (d.length == 0) return davom[0];
                    if (!boshlandi[0]) {
                        y.write(d, 0, d.length);
                        if (y.size() < kerak) return true;
                        boshlandi[0] = true;
                        d = y.toByteArray();
                    }
                    return davom[0] = oqim.keldi(d);
                });
                double sek = (System.nanoTime() - t0) / 1e9;
                byte[] dum = pcm(jm.tugat(b));
                if (!boshlandi[0]) { y.write(dum, 0, dum.length); dum = y.toByteArray(); }
                if (davom[0] && dum.length > 0) davom[0] = oqim.keldi(dum);
                if (n > 24000 && davom[0]) {
                    float tz = (float) (n / 24000.0 / sek);
                    SharedPreferences.Editor e = p.edit().putFloat("uzTez", tz);
                    if (tz < 1.5f && p.getInt("uzOqim", 2) == 2) e.putInt("uzOqim", 4);      // keyingi safar ko'proq yadro bilan
                    e.apply();
                }
            }
            return true;
        } catch (Throwable e) { oxirgiXato = "Telefon ovozi: " + e.getMessage(); return false; }
    }

    static byte[] hammasi(Context c, String matn) {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        boolean ok = ayt(c, matn, b -> { o.write(b, 0, b.length); return true; });
        keyinBoshat();
        return ok && o.size() > 0 ? o.toByteArray() : null;
    }

    private static byte[] pcm(float[] a) {
        byte[] b = new byte[a.length * 2];
        for (int i = 0; i < a.length; i++) { int v = Math.max(-32768, Math.min(32767, Math.round(a[i] * 32767f))); b[2 * i] = (byte) v; b[2 * i + 1] = (byte) (v >> 8); }
        return b;
    }
}
