package uz.zaveron.kei;

import android.content.Context;

import org.json.JSONObject;

import java.util.regex.Pattern;

// Yodlangan ishlar: model bir marta to'g'ri bajargan buyruq keyingi safar o'ylamasdan, darhol qilinadi.
// Faqat butun gap aynan o'sha bo'lsa ishlaydi. Yuborish va o'chirish oldidan "Ha" baribir so'raladi (u Boshqar ichida).
final class Yod {
    private static final int KOP = 150;
    // ma'nosi vaziyatga bog'liq yoki javobi har safar boshqa bo'ladigan gaplar yodlanmaydi
    private static final Pattern VAZIYAT = Pattern.compile("(^| )(bu|buni|bunga|bunda|bundan|shu|shuni|shunga|shunda|shundan|shunaqa|mana\\S*|o'sha\\S*|osha\\S*|u|uni|unga|unda|undan|ular\\S*|yana|oxirgi\\S*|boyagi\\S*|keyingi\\S*|oldingi\\S*|avvalgi\\S*|boshqa\\S*|biror\\S*|biron\\S*|hozirgi\\S*|hozirgina|bugun\\S*|ertaga\\S*|kecha\\S*|indin\\S*|"
            + "nima\\S*|kim|kimga|kimdan|kimning|kimni|qaysi\\S*|qanday\\S*|qanaqa\\S*|nega|qachon|qancha\\S*|necha\\S*|nechta\\S*|qayer\\S*|soat\\S*|daqiqa\\S*|minut\\S*|o'qi\\S*|ayt\\S*|aytib|tekshir\\S*|tushuntir\\S*|tarjima\\S*|yangilik\\S*|birinchi\\S*|ikkinchi\\S*|uchinchi\\S*|ha|yo'q|xo'p)( |$)|(mi|mikan|chi)$");
    private static final Pattern NOTOGRI = Pattern.compile("^(yo'q|yoq|noto'g'ri|unday emas|bunday emas|unaqa emas|bunaqa emas|xato|adashding|men buni aytmadim|boshqasini)( |$)");

    private static volatile String oxirgi = "";       // hozirgina yoddan bajarilgan gap
    private static volatile long oxirgiAt = 0;

    private static String kalit(String gap) {
        if (gap == null || gap.contains("?")) return "";
        String s = Tez.sodda(gap);
        return s.length() < 5 || s.length() > 90 || !s.contains(" ") || VAZIYAT.matcher(s).find() ? "" : s;
    }

    private static JSONObject hammasi(Context c) { try { return new JSONObject(Hamroh.sp(c).getString("yod", "{}")); } catch (Exception e) { return new JSONObject(); } }

    // null = yodda yo'q. Shu gap bir daqiqa ichida qaytarilsa, demak ko'ngildagidek bo'lmagan: model qayta o'ylaydi
    static Tez.Ish top(Context c, String gap) {
        String k = kalit(gap);
        if (k.isEmpty() || k.equals(oxirgi) && System.currentTimeMillis() - oxirgiAt < 60000) return null;
        JSONObject x = hammasi(c).optJSONObject(k), a = x == null ? null : x.optJSONObject("a");
        if (a == null || Boshqar.bormi(x.optString("n")) && !Boshqar.yoniq(c)) return null;
        return new Tez.Ish(x.optString("n"), x.optString("g", "Tayyor."), a);
    }

    static void ishladi(String gap) { oxirgi = kalit(gap); oxirgiAt = System.currentTimeMillis(); }

    static synchronized void yodla(Context c, String gap, String nom, JSONObject a, String javob) {
        String k = kalit(gap);
        if (k.isEmpty() || a == null || !nom.matches("bir_yola|ilova_och|musiqa_boshqar|telefon_sozla|telefon_tugma")) return;
        String g = javob == null ? "" : javob.trim();
        if (g.length() > 80 || g.contains("?") || g.matches("(?s).*\\d.*") || g.isEmpty()) {
            if ("bir_yola".equals(nom)) return;        // javobida o'zgarib turadigan narsa bor
            g = "Tayyor.";
        }
        try {
            JSONObject h = hammasi(c);
            h.put(k, new JSONObject().put("n", nom).put("a", new JSONObject(a.toString())).put("g", g).put("at", System.currentTimeMillis()));
            while (h.length() > KOP) {
                String eski = null; long t = Long.MAX_VALUE;
                for (java.util.Iterator<String> i = h.keys(); i.hasNext(); ) { String q = i.next(); long v = h.getJSONObject(q).optLong("at"); if (v < t) { t = v; eski = q; } }
                h.remove(eski);
            }
            Hamroh.sp(c).edit().putString("yod", h.toString()).apply();
        } catch (Exception e) { }
    }

    static synchronized void unut(Context c, String gap) {
        String k = kalit(gap);
        JSONObject h = hammasi(c);
        if (!k.isEmpty() && h.remove(k) != null) Hamroh.sp(c).edit().putString("yod", h.toString()).apply();
    }

    // "yo'q, unday emas" desa, hozirgina yoddan qilingan ish unutiladi
    static void eshitdim(Context c, String gap) {
        if (!oxirgi.isEmpty() && System.currentTimeMillis() - oxirgiAt < 60000 && NOTOGRI.matcher(Tez.tekis(gap)).find()) unut(c, oxirgi);
    }

    // buyruq bitta oddiy ishmi: bajarilgach yana modeldan so'rash shart emas
    private static final Pattern YANA = Pattern.compile("(^| )(va|keyin|so'ng|hamda)( |$)|(ib|ab) (?!(ber|qo'y|qo'ygin|yubor|tur|qol|ket)( |$))\\S+");
    static String yakun(String gap, String nom, JSONObject a, String n) {
        String s = Tez.sodda(gap);
        if (gap.contains("?") || s.length() > 60 || a == null || !Tez.bitdi(n) || YANA.matcher(s).find() || s.matches(".*(^| )(nima|qanday|qanaqa|qancha|necha|nechta|nechchi|qaysi|nega|o'qi|ayt|aytib|ko'r)( .*|$)")) return "";
        switch (nom) {
            case "ilova_och": return a.optBoolean("korsat", true) && s.matches(".* (och|ochgin|ochvor|ochib ber|ochib qo'y|kir|kirgin|kirib ber)") ? "Ochildi." : "";
            case "musiqa_qoy": return n.startsWith("qo'yildi") ? "Qo'ydim." : "";
            case "saqla": return n.startsWith("Telegramga saqlandi") ? "Saqlandi." : "";
            case "musiqa_boshqar": case "telefon_sozla": return "Tayyor.";
        }
        return "";
    }
}
