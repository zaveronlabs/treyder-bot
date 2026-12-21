package uz.zaveron.yodla;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

// O'zbekcha tabiiy ovoz: NeuronAI (my.neuronai.uz). Kalit faqat telefondagi sozlamada turadi.
// Javob 24 kHz 16-bit mono WAV, biz undan toza PCM ajratib olamiz.
final class NeuronOvoz {
    static final String BAZA = "https://my.neuronai.uz/api/v1";
    private static final OkHttpClient CL = new OkHttpClient.Builder().connectTimeout(8, TimeUnit.SECONDS).readTimeout(30, TimeUnit.SECONDS).build();
    private static final Pattern KULGI = Pattern.compile("(?iu)(\\*\\s*(kuladi|kulib|laughs?|laughing|giggles?)\\s*\\*|\\((kuladi|kulib|laughs?|laughing|giggles?)\\)|\\b(ha-?){2,}h?\\b|\\b(hi-?){2,}\\b|\\b(he-?){2,}\\b|\\bxa-?xa(-?xa)*\\b)");
    private static final Pattern XORSIN = Pattern.compile("(?iu)(\\*\\s*(xo'rsinadi|sighs?)\\s*\\*|\\((xo'rsinadi|sighs?)\\))");
    static volatile String oxirgiXato = "";

    static boolean yoniq(Context c) {
        SharedPreferences p = Hamroh.sp(c);
        return "neuron".equals(p.getString("uzXizmat", "")) && !p.getString("neuronKalit", "").trim().isEmpty();
    }

    // kulish va xo'rsinishni ovoz teglariga aylantiradi
    static String teglar(String m) {
        m = KULGI.matcher(m).replaceAll("[laughter]");
        m = XORSIN.matcher(m).replaceAll("[sigh]");
        return m.replaceAll("(\\[laughter\\][\\s,.!]*){2,}", "[laughter] ").trim();
    }

    // matn asosan inglizchami yoki o'zbekcha
    static String til(String m) {
        String s = " " + m.toLowerCase(Locale.ROOT).replaceAll("[^a-z' ]", " ") + " ";
        int en = 0, uz = 0;
        for (String w : new String[]{" the ", " you ", " is ", " are ", " i ", " and ", " to ", " it ", " what ", " that ", " this ", " do ", " my ", " your "}) if (s.contains(w)) en++;
        for (String w : new String[]{" men ", " sen ", " bu ", " va ", " nima ", " qanday ", " yaxshi ", " ham ", "o'", "g'", " bilan ", "lar", "ing ", "man ", "san "}) if (s.contains(w)) uz++;
        return en > uz + 1 ? "en" : "uz";
    }

    // null = xato (sababi oxirgiXato'da)
    static byte[] ayt(Context c, String matn) { return ayt(c, matn, null); }

    static byte[] ayt(Context c, String matn, String ovoz) {
        SharedPreferences p = Hamroh.sp(c);
        String kalit = p.getString("neuronKalit", "").trim();
        if (kalit.isEmpty() || matn == null) return null;
        String t = teglar(matn);
        if (t.replaceAll("\\[[a-z-]+\\]", "").trim().isEmpty() && !t.contains("[")) return null;
        if (ovoz == null) ovoz = p.getString("neuronOvoz", "");
        try {
            JSONObject b = new JSONObject().put("text", t).put("language", til(t)).put("quality", "fast").put("format", "wav");
            if (!ovoz.isEmpty()) b.put("voice_id", ovoz);
            Request r = new Request.Builder().url(BAZA + "/tts/synthesize").header("Authorization", "Bearer " + kalit)
                    .post(RequestBody.create(b.toString(), MediaType.get("application/json"))).build();
            for (int urin = 0; urin < 2; urin++) {
                try (Response res = CL.newCall(r).execute()) {
                    byte[] d = res.body() != null ? res.body().bytes() : new byte[0];
                    if (res.isSuccessful()) { oxirgiXato = ""; return pcm(d); }
                    String xm = new String(d, "UTF-8");
                    try { JSONObject e = new JSONObject(xm).getJSONObject("error"); xm = e.optString("code") + ": " + e.optString("message"); } catch (Exception e) { }
                    oxirgiXato = "NeuronAI " + res.code() + " " + (xm.length() > 160 ? xm.substring(0, 160) : xm);
                    if (res.code() < 500 && res.code() != 429) return null;
                }
                Thread.sleep(700);
            }
        } catch (Exception e) { oxirgiXato = "NeuronAI: " + e.getMessage(); }
        return null;
    }

    // WAV ichidan "data" bo'lagini topadi
    static byte[] pcm(byte[] w) {
        if (w.length < 12 || w[0] != 'R' || w[1] != 'I' || w[2] != 'F' || w[3] != 'F') return w;
        int i = 12;
        while (i + 8 <= w.length) {
            int n = (w[i + 4] & 0xFF) | (w[i + 5] & 0xFF) << 8 | (w[i + 6] & 0xFF) << 16 | (w[i + 7] & 0xFF) << 24;
            if (w[i] == 'd' && w[i + 1] == 'a' && w[i + 2] == 't' && w[i + 3] == 'a') {
                int s = i + 8, e = (n <= 0 || s + n > w.length) ? w.length : s + n;
                byte[] o = new byte[(e - s) & ~1];
                System.arraycopy(w, s, o, 0, o.length);
                return o;
            }
            i += 8 + n + (n & 1);
        }
        return new byte[0];
    }

    // tayyor ovozlar ro'yxati: [{id,name,language,tags}]
    static String ovozlar(Context c) {
        try {
            String kalit = Hamroh.sp(c).getString("neuronKalit", "").trim();
            Request.Builder rb = new Request.Builder().url(BAZA + "/tts/voices?limit=100");
            if (!kalit.isEmpty()) rb.header("Authorization", "Bearer " + kalit);
            try (Response res = CL.newCall(rb.build()).execute()) {
                String s = res.body() != null ? res.body().string() : "";
                if (!res.isSuccessful()) return new JSONObject().put("xato", "NeuronAI " + res.code()).toString();
                JSONArray d = new JSONObject(s).optJSONArray("data"), o = new JSONArray();
                if (d != null) for (int i = 0; i < d.length(); i++) {
                    JSONObject v = d.getJSONObject(i);
                    o.put(new JSONObject().put("id", v.optString("id")).put("name", v.optString("name")).put("language", v.optString("language"))
                            .put("tags", String.valueOf(v.opt("tags") == null ? "" : v.opt("tags"))).put("type", v.optString("type")));
                }
                return new JSONObject().put("ovozlar", o).toString();
            }
        } catch (Exception e) {
            try { return new JSONObject().put("xato", String.valueOf(e.getMessage())).toString(); } catch (Exception x) { return "{}"; }
        }
    }
}
