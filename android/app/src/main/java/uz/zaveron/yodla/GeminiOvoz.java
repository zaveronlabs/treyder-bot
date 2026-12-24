package uz.zaveron.yodla;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

import okhttp3.Call;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okio.BufferedSource;

// Matnni o'qiydigan Gemini ovozi (o'zbek tilini rasman biladi). Ovoz bo'lak-bo'lak keladi va darhol eshittiriladi.
// Kalit o'sha Gemini kaliti, faqat telefondagi sozlamada turadi.
final class GeminiOvoz {
    interface Oqim { boolean keldi(byte[] pcm); }   // false = to'xta

    private static final String URL = "https://generativelanguage.googleapis.com/v1beta/interactions";
    private static final String[] MODELLAR = {"gemini-3.8-flash-tts", "gemini-3.8-flash-lite-tts"};
    private static final OkHttpClient CL = new OkHttpClient.Builder().connectTimeout(6, TimeUnit.SECONDS).readTimeout(15, TimeUnit.SECONDS).build();
    private static final Pattern KULGI = Pattern.compile("(?iu)(\\*\\s*(kuladi|kulib|laughs?|laughing|giggles?)\\s*\\*|\\((kuladi|kulib|laughs?|laughing|giggles?)\\)|\\b(ha-?){2,}h?\\b|\\b(hi-?){2,}\\b|\\b(he-?){2,}\\b|\\bxa-?xa(-?xa)*\\b)");
    private static final Pattern XORSIN = Pattern.compile("(?iu)(\\*\\s*(xo'rsinadi|sighs?)\\s*\\*|\\((xo'rsinadi|sighs?)\\))");
    static volatile String oxirgiXato = "";
    private static volatile Call joriy;
    private static volatile int boshModel = 0;       // birinchisining limiti tugasa, ikkinchisidan boshlaymiz
    private static volatile long boshModelAt = 0;

    static boolean yoniq(Context c) {
        SharedPreferences p = Hamroh.sp(c);
        return "gemini".equals(p.getString("uzXizmat", "")) && !p.getString("kalit", "").trim().isEmpty();
    }

    static void toxtat() { Call k = joriy; if (k != null) try { k.cancel(); } catch (Exception e) { } }

    static String teglar(String m) {
        m = Jonli.toza(m);
        m = KULGI.matcher(m).replaceAll("<laugh>");
        m = XORSIN.matcher(m).replaceAll("<sigh>");
        return m.replaceAll("(<laugh>[\\s,.!]*){2,}", "<laugh> ").trim();
    }

    private static String uslub(Context c, String t) {
        String s = Hamroh.qiz(c)
                ? "A lively, warm young woman from Tashkent chatting with her close friend on the phone. "
                : "A friendly, energetic young man from Tashkent chatting with his close friend on the phone. ";
        s += "Native Uzbek speaker with natural Tashkent pronunciation and intonation, relaxed everyday pace, real emotion, never like a newsreader.";
        if (t.contains("<laugh>")) s += " Amused and playful.";
        else if (t.contains("<sigh>")) s += " Soft and caring.";
        else if (t.endsWith("!")) s += " Bright and excited.";
        return s;
    }

    // true = ovoz keldi (hech bo'lmasa bir qismi); false = xato, sababi oxirgiXato'da
    static boolean ayt(Context c, String matn, String ovoz, Oqim oqim) {
        String kalit = Hamroh.sp(c).getString("kalit", "").trim();
        if (kalit.isEmpty() || matn == null) return false;
        String t = teglar(matn);
        if (t.isEmpty()) return true;
        if (ovoz == null || ovoz.isEmpty()) ovoz = Hamroh.jonliOvoz(c);
        if (System.currentTimeMillis() - boshModelAt > 3600000L) boshModel = 0;
        for (int i = boshModel; i < MODELLAR.length; i++) {
            try {
                JSONObject b = new JSONObject().put("model", MODELLAR[i]).put("stream", true)
                        .put("input", new JSONArray().put(new JSONObject().put("type", "user_input").put("content", new JSONArray().put(
                                new JSONObject().put("type", "text").put("text", t).put("annotations", new JSONArray().put(
                                        new JSONObject().put("type", "speech_metadata").put("style", uslub(c, t))))))))
                        .put("response_format", new JSONObject().put("type", "audio"))
                        .put("generation_config", new JSONObject().put("speech_config", new JSONArray().put(new JSONObject().put("voice", ovoz))));
                Request r = new Request.Builder().url(URL).header("x-goog-api-key", kalit)
                        .post(RequestBody.create(b.toString(), MediaType.get("application/json"))).build();
                Call k = CL.newCall(r);
                joriy = k;
                try (Response res = k.execute()) {
                    if (res.isSuccessful()) {
                        int n = oqi(res.body().source(), oqim);
                        if (n != 0) { oxirgiXato = ""; return true; }
                        oxirgiXato = MODELLAR[i] + ": ovoz kelmadi";
                        continue;
                    }
                    String xm = res.body() != null ? res.body().string() : "";
                    try { xm = new JSONObject(xm).getJSONObject("error").optString("message", xm); } catch (Exception e) { }
                    oxirgiXato = MODELLAR[i] + " " + res.code() + ": " + (xm.length() > 160 ? xm.substring(0, 160) : xm);
                    if (res.code() == 429 && i + 1 < MODELLAR.length) { boshModel = i + 1; boshModelAt = System.currentTimeMillis(); }
                } finally { joriy = null; }
            } catch (Exception e) { oxirgiXato = MODELLAR[i] + ": " + e.getMessage(); if (keldiBor) return true; }
        }
        return false;
    }

    private static volatile boolean keldiBor;

    // SSE ("data: {...}") yoki oddiy JSON javobdan ovoz bo'laklarini oladi. Qaytadi: bo'laklar soni (-1 = tinglovchi to'xtatdi)
    private static int oqi(BufferedSource s, Oqim oqim) throws Exception {
        keldiBor = false;
        int n = 0;
        byte[] qoldiq = null;
        StringBuilder oddiy = new StringBuilder();
        String q;
        while ((q = s.readUtf8Line()) != null) {
            if (!q.startsWith("data:")) { if (n == 0 && !q.startsWith("event:") && !q.startsWith("id:") && !q.startsWith(":")) oddiy.append(q); continue; }
            String d = q.substring(5).trim();
            if (d.isEmpty() || "[DONE]".equals(d)) continue;
            JSONObject o;
            try { o = new JSONObject(d); } catch (Exception e) { continue; }
            JSONObject dl = o.optJSONObject("delta");
            if (dl == null || !"audio".equals(dl.optString("type"))) continue;
            byte[] a = Base64.decode(dl.optString("data"), Base64.DEFAULT);
            if (a.length == 0) continue;
            if (n == 0) a = NeuronOvoz.pcm(a);
            // 16 bitli tovush: toq baytli bo'lak keyingisiga ulanadi
            if (qoldiq != null) { byte[] y = new byte[a.length + 1]; y[0] = qoldiq[0]; System.arraycopy(a, 0, y, 1, a.length); a = y; qoldiq = null; }
            if ((a.length & 1) == 1) { qoldiq = new byte[]{a[a.length - 1]}; a = java.util.Arrays.copyOf(a, a.length - 1); }
            if (a.length == 0) continue;
            n++; keldiBor = true;
            if (!oqim.keldi(a)) return -1;
        }
        if (n == 0 && oddiy.length() > 0) {
            JSONArray st = new JSONObject(oddiy.toString()).optJSONArray("steps");
            for (int i = 0; st != null && i < st.length(); i++) {
                JSONArray ct = st.getJSONObject(i).optJSONArray("content");
                for (int j = 0; ct != null && j < ct.length(); j++) {
                    JSONObject x = ct.getJSONObject(j);
                    if (!"audio".equals(x.optString("type"))) continue;
                    byte[] a = NeuronOvoz.pcm(Base64.decode(x.optString("data"), Base64.DEFAULT));
                    if (a.length == 0) continue;
                    n++; keldiBor = true;
                    if (!oqim.keldi(a)) return -1;
                }
            }
        }
        return n;
    }
}
