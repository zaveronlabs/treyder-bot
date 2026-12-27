package uz.zaveron.kei;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

// "Telegramga saqlash": Gojo'ning o'z boti orqali havola va yozuvlarni Telegram ochilmasdan yuboradi.
// Bot kaliti faqat shu telefonda turadi, hech qayerga (xato matnlariga ham) yozilmaydi. Bot chatdagi boshqa yozishmalarni ko'rmaydi.
final class Telegram {
    interface Tarmoq { String sora(String kalit, String amal, JSONObject tana, int kutMs) throws Exception; }
    static Tarmoq tarmoq = Telegram::soroq;
    static volatile String holat = "";           // ulash jarayoni: sahifada ko'rinadi
    private static volatile int avlod = 0;
    private static final Object QULF = new Object();

    static boolean ulangan(Context c) { return !Hamroh.sp(c).getString("tgKalit", "").isEmpty() && Hamroh.sp(c).getLong("tgChat", 0) != 0; }

    private static String soroq(String kalit, String amal, JSONObject tana, int kutMs) throws Exception {
        HttpURLConnection u = (HttpURLConnection) new URL("https://api.telegram.org/bot" + kalit + "/" + amal).openConnection();
        try {
            u.setConnectTimeout(6000); u.setReadTimeout(kutMs);
            u.setRequestMethod("POST"); u.setDoOutput(true);
            u.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            u.getOutputStream().write(tana.toString().getBytes(StandardCharsets.UTF_8));
            InputStream in = u.getResponseCode() >= 400 ? u.getErrorStream() : u.getInputStream();
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            byte[] x = new byte[4096];
            for (int n; in != null && (n = in.read(x)) > 0; ) b.write(x, 0, n);
            return b.toString("UTF-8");
        } catch (java.io.IOException e) { throw new java.io.IOException("aloqa yo'q"); }       // asl xabarda kalitli manzil bo'lishi mumkin
    }

    private static JSONObject chaqir(String kalit, String amal, JSONObject tana, int kutMs) throws Exception { return new JSONObject(tarmoq.sora(kalit, amal, tana, kutMs)); }

    // ---------- ulash ----------
    static void ulash(Context c, String k) {
        final String kalit = k == null ? "" : k.trim();
        final int men = ++avlod;
        if (!kalit.matches("\\d{6,}:[A-Za-z0-9_-]{30,}")) { holat = "xato: kalit to'liq emas. BotFather yuborgan uzun qatorni to'liq nusxala"; return; }
        holat = "tekshiryapman";
        new Thread(() -> {
            try {
                JSONObject b = chaqir(kalit, "getMe", new JSONObject(), 10000);
                if (!b.optBoolean("ok")) { holat = "xato: Telegram bu kalitni tanimadi, qaytadan nusxala"; return; }
                String nom = b.getJSONObject("result").getString("username"), kod = Long.toString(new java.security.SecureRandom().nextLong() & Long.MAX_VALUE, 36);
                holat = "kut:" + nom;
                ochTg(c, "resolve?domain=" + nom + "&start=" + kod);
                long keyingi = 0;
                for (long t0 = System.currentTimeMillis(); System.currentTimeMillis() - t0 < 180000 && men == avlod; ) {
                    JSONArray r = chaqir(kalit, "getUpdates", new JSONObject().put("timeout", 8).put("offset", keyingi), 15000).optJSONArray("result");
                    for (int i = 0; r != null && i < r.length(); i++) {
                        JSONObject x = r.getJSONObject(i), m = x.optJSONObject("message");
                        keyingi = x.optLong("update_id") + 1;
                        // faqat shu telefondan ochilgan havoladagi kod bilan kelgan odam ulanadi
                        if (m == null || !("/start " + kod).equals(m.optString("text").trim()) || !"private".equals(m.getJSONObject("chat").optString("type"))) continue;
                        if (men != avlod) return;
                        Hamroh.sp(c).edit().putString("tgKalit", kalit).putString("tgNom", nom).putLong("tgChat", m.getJSONObject("chat").getLong("id")).commit();
                        String xato = yubor(c, "Ulandi. Saqla deganlaring endi shu yerga keladi.");
                        holat = xato.isEmpty() ? "" : "xato: " + xato;
                        qolganlar(c);
                        return;
                    }
                    if (r == null) Thread.sleep(1500);
                }
                if (men == avlod) holat = "xato: botda \"Start\" bosilmadi, qaytadan urinib ko'r";
            } catch (Exception e) { if (men == avlod) holat = "xato: Telegramga ulanib bo'lmadi, internetni tekshir"; }
        }, "kei-tg").start();
    }

    static void uzish(Context c) { avlod++; holat = ""; Hamroh.sp(c).edit().remove("tgKalit").remove("tgChat").remove("tgNom").apply(); }

    static void ochTg(Context c, String y) {
        for (String a : new String[]{"tg://" + y, y.startsWith("resolve?domain=") ? "https://t.me/" + y.substring(15).replaceFirst("&", "?") : null}) {
            if (a != null) try { c.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(a)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); return; } catch (Exception e) { }
        }
    }

    // "" = yetib bordi
    private static String yubor(Context c, String matn) {
        if (!ulangan(c)) return "Telegram ulanmagan";
        try {
            JSONObject r = chaqir(Hamroh.sp(c).getString("tgKalit", ""), "sendMessage", new JSONObject().put("chat_id", Hamroh.sp(c).getLong("tgChat", 0)).put("text", matn), 8000);
            return r.optBoolean("ok") ? "" : "Telegram qabul qilmadi: " + r.optString("description");
        } catch (Exception e) { return "Telegramga ulanib bo'lmadi"; }
    }

    // ---------- saqlash: avval telefonga, keyin Telegramga ----------
    static JSONArray royxat(Context c) { return Asbob.royxat(c, "saqlangan"); }

    static String saqla(Context c, String matn, String izoh) {
        matn = matn.trim(); izoh = izoh.trim();
        String hammasi = izoh.isEmpty() || izoh.equals(matn) ? matn : izoh + "\n" + matn;
        if (hammasi.isEmpty()) return "xato: saqlaydigan narsa yo'q";
        final long at = System.currentTimeMillis();
        try {
            synchronized (QULF) {
                JSONArray a = royxat(c), y = new JSONArray();
                for (int i = Math.max(0, a.length() - 99); i < a.length(); i++) y.put(a.get(i));
                Hamroh.sp(c).edit().putString("saqlangan", y.put(new JSONObject().put("at", at).put("t", hammasi)).toString()).commit();
            }
        } catch (Exception e) { return "xato: saqlanmadi"; }
        if (!ulangan(c)) {
            String x = Boshqar.tgSaqla(c, hammasi);
            if (!x.isEmpty()) return "Telefonda saqlandi, lekin Telegramga ketmadi (" + x.replaceFirst("^xato: ", "") + "). Shuni bir og'iz ayt";
            belgi(c, at);
            return "Telegramga saqlandi. Faqat \"Saqlandi\" de, boshqa gap qo'shma";
        }
        String x = yubor(c, hammasi);
        if (!x.isEmpty()) return "Telefonda saqlandi, lekin Telegramga ketmadi (" + x + "). Keyingi safar o'zi yuboriladi. Shuni bir og'iz ayt";
        belgi(c, at);
        new Thread(() -> qolganlar(c)).start();
        return "Telegramga saqlandi. Faqat \"Saqlandi\" de, boshqa gap qo'shma";
    }

    private static void belgi(Context c, long at) {
        synchronized (QULF) {
            try {
                JSONArray a = royxat(c);
                for (int i = 0; i < a.length(); i++) if (a.getJSONObject(i).optLong("at") == at) a.getJSONObject(i).put("tg", true);
                Hamroh.sp(c).edit().putString("saqlangan", a.toString()).commit();
            } catch (Exception e) { }
        }
    }

    // internet yo'q yoki bot ulanmagan paytda saqlanganlar
    private static final Object NAVBAT = new Object();
    static void qolganlar(Context c) {
        synchronized (NAVBAT) {
            JSONArray a = royxat(c);
            for (int i = 0; i < a.length(); i++) {
                JSONObject x = a.optJSONObject(i);
                if (x == null || x.optBoolean("tg")) continue;
                if (!yubor(c, x.optString("t")).isEmpty()) return;
                belgi(c, x.optLong("at"));
            }
        }
    }
}
