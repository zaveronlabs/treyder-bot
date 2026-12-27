package uz.zaveron.kei;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.LongBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import ai.onnxruntime.OnnxJavaType;
import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtSession;

// Telefonning o'zida ishlaydigan o'zbekcha ovoz: matn -> 24 kHz tovush, bo'lak-bo'lak chiqadi.
// Model: Gapiring by Gapi (https://gapi.uz), an adaptation of Kyutai Pocket TTS, CC BY 4.0.
// Hisoblash tartibi Gapi'ning MIT litsenziyali pocket_tts.js / pocket_text.js fayllaridan Java'ga o'girilgan
// (Copyright (c) 2026 Gapi). Bu sinfda Android'ga xos narsa yo'q, shuning uchun serverda ham sinaladi.
final class UzMiya implements AutoCloseable {
    interface Oqim { boolean keldi(float[] tovush); }   // false = to'xta

    private final OrtEnvironment env = OrtEnvironment.getEnvironment();
    private final OrtSession matnS, bosh, oqimS, dekoder;
    private final JSONObject meta;
    private final JSONArray boshHolat, dekHolat;
    private final int ldim, dim;
    private final File papka;
    private String ovozNomi = "";
    private OrtSession.Result ovozHolat;         // ovoz namunasi "eshitilgan" holat: ovoz almashgandagina qayta hisoblanadi
    private final Lugat lugat;

    UzMiya(File papka, int oqimlar, String ovoz) throws Exception {
        this.papka = papka;
        meta = new JSONObject(oqi(new File(papka, "bundle.json")));
        lugat = new Lugat(new JSONObject(oqi(new File(papka, "tokenizer.json"))));
        OrtSession.SessionOptions o = new OrtSession.SessionOptions();
        o.setIntraOpNumThreads(oqimlar);
        o.setInterOpNumThreads(1);
        o.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT);
        tinch(o);
        matnS = env.createSession(new File(papka, "text_conditioner_int8.onnx").getPath(), o);
        bosh = env.createSession(new File(papka, "flow_lm_main_int8.onnx").getPath(), o);
        oqimS = env.createSession(new File(papka, "flow_lm_flow_int8.onnx").getPath(), o);
        dekoder = env.createSession(new File(papka, "mimi_decoder_int8.onnx").getPath(), o);
        boshHolat = meta.getJSONArray("flow_lm_state_manifest");
        dekHolat = meta.getJSONArray("mimi_state_manifest");
        ldim = meta.getInt("latent_dim");
        dim = meta.getInt("conditioning_dim");
        ovozTanla(ovoz);
    }

    // ishi yo'q yadrolar bo'sh aylanib turmaydi: ovoz va tus birga hisoblanganda bir-biriga xalaqit bermaydi
    static boolean TINCH = true;
    static void tinch(OrtSession.SessionOptions o) { if (TINCH) try { o.addConfigEntry("session.intra_op.allow_spinning", "0"); } catch (Exception e) { } }

    // f1 = ayol, m1 = erkak ovozi
    synchronized void ovozTanla(String nom) throws Exception {
        if (nom.equals(ovozNomi)) return;
        byte[] b = Files.readAllBytes(new File(papka, nom + ".bin").toPath());
        float[] o = new float[b.length / 4];
        ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer().get(o);
        OrtSession.Result y;
        try (OnnxTensor bosh0 = bosh0(ldim); OnnxTensor v = f(o, shakl(meta.getJSONObject("voice_shapes").getJSONArray(nom)))) { y = yur(bosh0, v, null); }
        if (ovozHolat != null) ovozHolat.close();
        ovozHolat = y; ovozNomi = nom;
    }

    private static String oqi(File f) throws Exception { return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8); }
    private static long[] shakl(JSONArray a) throws Exception { long[] s = new long[a.length()]; for (int i = 0; i < s.length; i++) s[i] = a.getLong(i); return s; }
    private OnnxTensor f(float[] d, long... s) throws Exception { return OnnxTensor.createTensor(env, FloatBuffer.wrap(d), s); }
    private OnnxTensor bosh0(int oxirgi) throws Exception { return f(new float[0], 1, 0, oxirgi); }

    private OnnxTensor bosh(JSONObject m) throws Exception {
        long[] s = shakl(m.getJSONArray("shape"));
        int n = 1; for (long x : s) n *= (int) x;
        switch (m.getString("dtype")) {
            case "int64": return OnnxTensor.createTensor(env, LongBuffer.wrap(new long[n]), s);
            case "bool": {
                ByteBuffer b = ByteBuffer.allocateDirect(n);
                for (int i = 0; i < n; i++) b.put(i, (byte) ("ones".equals(m.optString("fill")) ? 1 : 0));
                return OnnxTensor.createTensor(env, b, s, OnnxJavaType.BOOL);
            }
            default: return f(new float[n], s);
        }
    }

    // modelni bir qadam yurgizadi; oldingi holat o'tgan natijadan olinadi (null = toza holat)
    private OrtSession.Result qadam(OrtSession s, Map<String, OnnxTensor> kirish, JSONArray holat, OrtSession.Result old) throws Exception {
        List<OnnxTensor> yop = new ArrayList<>();
        try {
            for (int i = 0; i < holat.length(); i++) {
                JSONObject m = holat.getJSONObject(i);
                OnnxTensor t;
                if (old == null) { t = bosh(m); yop.add(t); } else t = (OnnxTensor) old.get(m.getString("output_name")).get();
                kirish.put(m.getString("input_name"), t);
            }
            return s.run(kirish);
        } finally { for (OnnxTensor t : yop) t.close(); }
    }

    private OrtSession.Result yur(OnnxTensor ketma, OnnxTensor matn, OrtSession.Result old) throws Exception {
        Map<String, OnnxTensor> k = new HashMap<>();
        k.put("sequence", ketma); k.put("text_embeddings", matn);
        return qadam(bosh, k, boshHolat, old);
    }

    private static float[] son(OrtSession.Result r, String nom) throws Exception {
        FloatBuffer b = ((OnnxTensor) r.get(nom).get()).getFloatBuffer();
        float[] o = new float[b.remaining()]; b.get(o); return o;
    }

    long[] belgilar(String matn, String uslub) {
        String t = tayyorla(matn, uslub);
        if (".!?…".indexOf(t.charAt(t.length() - 1)) < 0) t += ".";
        return lugat.kodla(t);
    }

    // bitta gapni o'qiydi. Qaytadi: chiqarilgan tovush namunalari soni
    synchronized int ayt(String matn, String uslub, long urug, Oqim chiq) throws Exception {
        long[] ids = belgilar(matn, uslub);
        double std = Math.sqrt(meta.getDouble("temperature"));
        int maks = (int) Math.floor((ids.length / meta.getDouble("tokens_per_second_estimate") + meta.getDouble("gen_seconds_padding")) * meta.getDouble("frame_rate"));
        int keyin = (matn.trim().split("\\s+").length <= 4 ? 3 : 1) + 2;
        double chegara = meta.getDouble("eos_threshold");
        int kam = meta.getInt("min_frames_before_eos"), fade = meta.getInt("fade_in_samples");
        Random rnd = new Random(urug);
        OrtSession.Result h = null, dek = null;
        int jami = 0, tugash = -1;
        boolean birinchi = true;
        List<float[]> kut = new ArrayList<>();
        OnnxTensor bosh0 = bosh0(ldim), matn0 = bosh0(dim), s0 = f(new float[]{0}, 1, 1), s1 = f(new float[]{1}, 1, 1);
        try {
            try (OnnxTensor idT = OnnxTensor.createTensor(env, LongBuffer.wrap(ids), new long[]{1, ids.length});
                 OrtSession.Result e = matnS.run(java.util.Collections.singletonMap("token_ids", idT))) {
                h = yur(bosh0, (OnnxTensor) e.get("text_embeddings").get(), ovozHolat);
            }
            float[] latent = new float[ldim];
            Arrays.fill(latent, Float.NaN);
            for (int q = 0; q < maks; q++) {
                OrtSession.Result y;
                try (OnnxTensor kt = f(latent, 1, 1, ldim)) { y = yur(kt, matn0, h); }
                h.close(); h = y;
                if (tugash < 0 && q >= kam && son(h, "eos_logit")[0] > chegara) tugash = q;
                if (tugash >= 0 && q >= tugash + keyin) break;
                float[] sh = new float[ldim];
                for (int i = 0; i < ldim; i++) sh[i] = (float) (rnd.nextGaussian() * std);
                Map<String, OnnxTensor> k = new HashMap<>();
                try (OnnxTensor x = f(sh, 1, ldim)) {
                    k.put("c", (OnnxTensor) h.get("conditioning").get()); k.put("s", s0); k.put("t", s1); k.put("x", x);
                    try (OrtSession.Result r = oqimS.run(k)) {
                        float[] d = son(r, "flow_dir");
                        latent = new float[ldim];
                        for (int i = 0; i < ldim; i++) latent[i] = sh[i] + d[i];
                    }
                }
                kut.add(latent);
                if (birinchi || kut.size() >= 3 || tugash >= 0) {
                    OrtSession.Result yd = dekod(kut, dek);
                    if (dek != null) dek.close();
                    dek = yd; kut.clear();
                    float[] a = son(dek, "audio");
                    if (birinchi) { for (int i = 0; i < Math.min(fade, a.length); i++) a[i] *= i / (float) fade; birinchi = false; }
                    jami += a.length;
                    if (!chiq.keldi(a)) return jami;
                    if (tugash >= 0 && jimmi(a)) break;          // gap tugadi, qolgani faqat jimlik: uni hisoblab o'tirmaymiz
                }
            }
            if (!kut.isEmpty()) {
                OrtSession.Result yd = dekod(kut, dek);
                if (dek != null) dek.close();
                dek = yd;
                float[] a = son(dek, "audio");
                jami += a.length;
                chiq.keldi(a);
            }
            return jami;
        } finally {
            if (h != null) h.close();
            if (dek != null) dek.close();
            bosh0.close(); matn0.close(); s0.close(); s1.close();
        }
    }

    // oxirgi kadri (80 ms) butunlay jimmi
    private static boolean jimmi(float[] a) {
        int n = Math.min(1920, a.length); double q = 0;
        for (int i = a.length - n; i < a.length; i++) q += a[i] * a[i];
        return Math.sqrt(q / Math.max(1, n)) < 0.004;
    }

    private OrtSession.Result dekod(List<float[]> l, OrtSession.Result old) throws Exception {
        float[] d = new float[l.size() * ldim];
        for (int i = 0; i < l.size(); i++) System.arraycopy(l.get(i), 0, d, i * ldim, ldim);
        try (OnnxTensor t = f(d, 1, l.size(), ldim)) {
            Map<String, OnnxTensor> k = new HashMap<>();
            k.put("latent", t);
            return qadam(dekoder, k, dekHolat, old);
        }
    }

    @Override public synchronized void close() {
        try { if (ovozHolat != null) ovozHolat.close(); ovozHolat = null; matnS.close(); bosh.close(); oqimS.close(); dekoder.close(); } catch (Exception e) { }
    }

    // ---------- matn ----------
    // uslublar: rol + ohang belgisi
    static final String ILIQ = "\u2462\u2473", QUVNOQ = "\u2462\u2474", HAMDARD = "\u2462\u2475", ODDIY = "\u2462\u2472",
            HAZIL = "\u2461\u2466", DOST = "\u2461\u2465", QIZIQ = "\u2461\u2468", SOKIN = "\u2463\u2464", JIDDIY = "\u2463\u247B";

    static String tayyorla(String m, String uslub) {
        String t = m.replaceAll("[\u02bb\u02bc\u2018\u2019\u2032\u02b9`]", "'")
                .replace("…", "...").replaceAll("[«»\"“”„()]", "").replaceAll("[:;]", ",");
        t = t.replaceAll("\\s+[—–-]\\s+|[—–]", ", ").replaceAll(",(\\s*,)+", ",").replaceAll("\\s+([,.!?])", "$1").trim().replaceAll("\\s+", " ");
        t = t.replaceAll("\\s*\\[laugh\\]\\s*", "§").replaceAll("\\s*\\[pause\\]\\s*", "¦").replaceAll("\\s*\\[breath\\]\\s*", "¶").replaceAll("\\s*\\[sigh\\]\\s*", "¤");
        return uslub + t;
    }

    // so'z bo'laklari lug'ati (Unigram, Viterbi)
    static final class Lugat {
        private final Map<String, Integer> id = new HashMap<>();
        private final float[] ball;
        private final Map<String, Integer> maxsus = new HashMap<>();
        private int uzun = 1;
        private double noma;

        Lugat(JSONObject j) throws Exception {
            JSONArray v = j.getJSONObject("model").getJSONArray("vocab");
            ball = new float[v.length()];
            double min = 0;
            for (int i = 0; i < v.length(); i++) {
                JSONArray x = v.getJSONArray(i);
                id.put(x.getString(0), i);
                ball[i] = (float) x.getDouble(1);
                min = Math.min(min, ball[i]);
                uzun = Math.max(uzun, x.getString(0).length());
            }
            noma = min - 10;
            JSONArray a = j.getJSONArray("added_tokens");
            for (int i = 0; i < a.length(); i++) maxsus.put(a.getJSONObject(i).getString("content"), a.getJSONObject(i).getInt("id"));
        }

        long[] kodla(String t) {
            List<Integer> o = new ArrayList<>();
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < t.length(); i++) {
                Integer m = maxsus.get(String.valueOf(t.charAt(i)));
                if (m == null) { b.append(t.charAt(i)); continue; }
                bolak(b, o); o.add(m);
            }
            bolak(b, o);
            long[] r = new long[o.size()];
            for (int i = 0; i < r.length; i++) r[i] = o.get(i);
            return r;
        }

        private void bolak(StringBuilder b, List<Integer> o) {
            if (b.length() == 0) return;
            String s = "▁" + b.toString().replace(' ', '▁');
            b.setLength(0);
            int dan = 0;
            for (int i = 1; i <= s.length(); i++) if (i == s.length() || s.charAt(i) == '▁') { soz(s.substring(dan, i), o); dan = i; }
        }

        private void soz(String w, List<Integer> o) {
            int n = w.length();
            double[] b = new double[n + 1]; int[] qay = new int[n + 1], kim = new int[n + 1];
            Arrays.fill(b, Double.NEGATIVE_INFINITY); b[0] = 0;
            for (int i = 0; i < n; ) {
                int bir = Character.charCount(w.codePointAt(i));
                if (b[i] > Double.NEGATIVE_INFINITY) {
                    boolean bor = false;
                    for (int j = i + 1; j <= Math.min(n, i + uzun); j++) {
                        Integer k = id.get(w.substring(i, j));
                        if (k == null) continue;
                        if (j == i + bir) bor = true;
                        if (b[i] + ball[k] > b[j]) { b[j] = b[i] + ball[k]; qay[j] = i; kim[j] = k; }
                    }
                    if (!bor && b[i] + noma > b[i + bir]) { b[i + bir] = b[i] + noma; qay[i + bir] = i; kim[i + bir] = -1; }
                }
                i += bir;
            }
            List<Integer> t = new ArrayList<>();
            for (int k = n; k > 0; k = qay[k]) {
                if (kim[k] >= 0) { t.add(0, kim[k]); continue; }
                byte[] x = w.substring(qay[k], k).getBytes(StandardCharsets.UTF_8);
                for (int i = x.length - 1; i >= 0; i--) { Integer g = id.get(String.format("<0x%02X>", x[i] & 0xFF)); t.add(0, g == null ? 0 : g); }
            }
            o.addAll(t);
        }
    }

    // ---------- sonlar so'z bilan ----------
    private static final String[] BIR = {"", "bir", "ikki", "uch", "to'rt", "besh", "olti", "yetti", "sakkiz", "to'qqiz"};
    private static final String[] ON = {"", "o'n", "yigirma", "o'ttiz", "qirq", "ellik", "oltmish", "yetmish", "sakson", "to'qson"};

    static String son(long n) {
        if (n == 0) return "nol";
        StringBuilder s = new StringBuilder();
        long[] b = {1000000000000L, 1000000000L, 1000000L, 1000L};
        String[] nom = {"trillion", "milliard", "million", "ming"};
        for (int i = 0; i < b.length; i++) if (n >= b[i]) { if (!(i == 3 && n / b[i] == 1)) s.append(son(n / b[i])).append(' '); s.append(nom[i]).append(' '); n %= b[i]; }
        if (n >= 100) { if (n / 100 > 1) s.append(BIR[(int) (n / 100)]).append(' '); s.append("yuz "); n %= 100; }
        if (n >= 10) { s.append(ON[(int) (n / 10)]).append(' '); n %= 10; }
        if (n > 0) s.append(BIR[(int) n]);
        return s.toString().trim();
    }

    private static String tartib(long n) { String s = son(n); return s + ("aeiou'".indexOf(s.charAt(s.length() - 1)) >= 0 ? "nchi" : "inchi"); }

    static String sonlar(String t) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(?<![\\p{L}\\d])(\\d{1,2}):(\\d{2})(?!\\d)|(\\d{1,3}(?:[ \u00a0]\\d{3})+|\\d{1,15})(?:[.,](\\d{1,3}))?(?!\\d)(\\s*%|-(?=\\s?\\p{L})(?!(?:da|ga|dan|ni|chi)\\b))?").matcher(t);
        StringBuffer o = new StringBuffer();
        while (m.find()) {
            String y;
            if (m.group(1) != null) y = son(Long.parseLong(m.group(1))) + ("00".equals(m.group(2)) ? "" : " " + son(Long.parseLong(m.group(2))));
            else {
                long a = Long.parseLong(m.group(3).replaceAll("\\D", ""));
                String k = m.group(4), q = m.group(5);
                if (k != null) y = "5".equals(k) ? son(a) + " yarim" : son(a) + " butun " + son(Long.parseLong(k));
                else if (q != null && q.startsWith("-")) y = tartib(a) + " ";
                else y = son(a);
                if (q != null && q.trim().equals("%")) y += " foiz";
            }
            m.appendReplacement(o, java.util.regex.Matcher.quoteReplacement(y));
        }
        m.appendTail(o);
        return o.toString().replaceAll("(\\p{L})(\\d)", "$1 $2").replaceAll("  +", " ");
    }
}
