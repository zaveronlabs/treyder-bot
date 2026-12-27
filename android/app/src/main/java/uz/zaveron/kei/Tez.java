package uz.zaveron.kei;

import android.content.Context;

import org.json.JSONObject;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// Tez yo'l: aniq va oddiy buyruqlar modelga bormasdan, telefonning o'zida shu zahoti bajariladi.
// Butun gap qolipga to'liq tushsagina ishlaydi, zarracha shubha bo'lsa null qaytadi va model o'ylaydi.
final class Tez {
    static final class Ish { final String nom, gap; final JSONObject a; Ish(String nom, String gap, JSONObject a) { this.nom = nom; this.gap = gap; this.a = a; } }

    private static final Pattern BOSH = Pattern.compile("^(jarvis|jarvi[sz]|ultron|kei|key|hey|ey|xo'sh|ho'sh|iltimos|qani|endi|menga|tezda|tez|darrov|hozir|bir) ");
    private static final Pattern OXIR = Pattern.compile(" (iltimos|jarvis|ultron|kei|chi|tezroq|tez|darrov|hozir|endi|boss)$");
    private static final String OCH = "(?:och|ochgin|ochvor|ochaver|ochib ber|ochib yubor|ochib qo'y|kir|kirgin|kirib ber)";
    private static final String QOY = "(?:qo'y|qo'ygin|qo'yvor|qo'yib ber|qo'yib yubor)";
    private static final Pattern CHAT1 = Pattern.compile("^(\\S+?)(?:da|dan|dagi|ni|ga)? (.{2,40}?)(?:ning|ni)? (?:chatini|chatiga|chatni|yozishmasini) " + OCH + "$");
    private static final Pattern CHAT2 = Pattern.compile("^(.{2,40}?)(?:ning|ni)? (?:chatini|chatiga|yozishmasini) " + OCH + "$");
    private static final Pattern ILOVA = Pattern.compile("^(.{2,30}?)(?: ilovasi)?(?:ni|ga|ni ham)? " + OCH + "$");
    private static final Pattern SAQLA = Pattern.compile("^(?:(?:mana )?(shu|bu|shuni|buni|shunisini)\\s*)?((?:video|videoni|post|postni|rolik|rolikni|reels|reelsni|reel|reelni|havolani|linkni)\\s*)?((?:telegram|telegramm|tg)(?:da|ga|imga|imda|mga)?\\s*)?(?:saqla|saqlagin|saqlavor|saqlab qo'y|saqlab qo'ygin|tashla|tashlab qo'y|yuborib qo'y)$");
    private static final Pattern QAYERDAGI = Pattern.compile("^(instagram|instagramm|insta|tiktok|tik tok|youtube|yutub|facebook|pinterest)(?:dagi|dan|da) (.+)$");
    private static final Pattern MUSIQA = Pattern.compile("^(?:(youtube|yutub|yutube|spotify|youtube music)(?:da|dan)? )?(.{2,60}?)(?:ning)? (?:qo'shig'ini|musiqasini|ashulasini|qo'shiqni|klipini) " + QOY + "$");
    private static final Pattern MUSIQA2 = Pattern.compile("^(youtube|yutub|yutube|spotify)(?:da|dan) (.{2,60}?)(?:ni)? " + QOY + "$");
    private static final Pattern NOANIQ = Pattern.compile("(^| )(boshqa|biror|biron|bir|yaxshi|yoqimli|zo'r|shu|bu|o'sha|yana|menga|kayfiyat\\S*|keyingi|oldingi|qandaydir|nimadir|va|keyin|agar|emas)( |$)");

    static String tekis(String s) { return s.toLowerCase(Locale.ROOT).replaceAll("[`ʻ‘’ʼ´]", "'").replaceAll("[^\\p{L}\\p{N}'%+ -]", " ").replaceAll("\\s+", " ").trim(); }
    static String sodda(String s) {
        s = tekis(s);
        for (int i = 0; i < 3; i++) { s = BOSH.matcher(s).replaceFirst(""); s = OXIR.matcher(s).replaceFirst(""); }
        return s.trim();
    }

    private static JSONObject o(Object... k) { JSONObject x = new JSONObject(); try { for (int i = 0; i + 1 < k.length; i += 2) x.put((String) k[i], k[i + 1]); } catch (Exception e) { } return x; }

    // null = bu oddiy buyruq emas. Hech narsa bajarmaydi, faqat tushunadi
    static Ish top(Context c, String gap) {
        if (gap == null || gap.length() > 90 || gap.contains("?")) return null;
        String s = sodda(gap);
        if (s.isEmpty()) return null;
        boolean b = Boshqar.yoniq(c);
        Matcher m;
        if (s.matches("(musiqa|musiqani|qo'shiq|qo'shiqni|ashulani|videoni) (to'xtat|to'xtatib tur|to'xtatgin|pauza qil)")) return new Ish("musiqa_boshqar", "To'xtatdim.", o("amal", "toxtat"));
        if (s.matches("(musiqa|musiqani|qo'shiqni|ashulani|videoni) davom (et|ettir|ettirgin)")) return new Ish("musiqa_boshqar", "Davom etyapti.", o("amal", "davom"));
        if (s.matches("keyingi (qo'shiq|qo'shiqni|musiqa|musiqani)( qo'y|ga o't|siga o't)?|keyingi qo'shiqqa o't")) return new Ish("musiqa_boshqar", "Keyingisi.", o("amal", "keyingi"));
        if (s.matches("oldingi (qo'shiq|qo'shiqni|musiqa|musiqani)( qo'y)?|oldingi qo'shiqqa (o't|qayt)")) return new Ish("musiqa_boshqar", "Oldingisi.", o("amal", "oldingi"));
        if (s.matches("ovoz(ni|ini)? (balandlat|balandroq qil|baland qil|ko'tar|oshir|ko'paytir)")) return new Ish("telefon_sozla", "Balandlatdim.", o("nima", "ovoz", "qiymat", "baland"));
        if (s.matches("ovoz(ni|ini)? (pasaytir|pastroq qil|past qil|tushir|kamaytir)")) return new Ish("telefon_sozla", "Pasaytirdim.", o("nima", "ovoz", "qiymat", "past"));
        if ((m = Pattern.compile("^ovoz(?:ni|ini)? (\\d{1,3}) ?(?:%|foiz|foizga|ga|foiz qilib)? ?(?:qil|qo'y|qilib qo'y|tushir|ko'tar)?$").matcher(s)).find() && Integer.parseInt(m.group(1)) <= 100) return new Ish("telefon_sozla", "Ovoz " + m.group(1) + " foiz.", o("nima", "ovoz", "qiymat", m.group(1)));
        if (s.matches("(fonar|fonarni|fonarik|fonarikni) (yoq|yoqib ber|yoqib qo'y)")) return new Ish("telefon_sozla", "Yondi.", o("nima", "fonar", "qiymat", "yoq"));
        if (s.matches("(fonar|fonarni|fonarik|fonarikni) (o'chir|o'chirib qo'y)")) return new Ish("telefon_sozla", "O'chdi.", o("nima", "fonar", "qiymat", "o'chir"));
        if (b && s.matches("orqaga( qayt| qaytar)?")) return new Ish("telefon_tugma", "Qaytdim.", o("tugma", "orqaga"));
        if (b && s.matches("bosh ekran(ga)?( qayt| chiq| o't)?")) return new Ish("telefon_tugma", "Tayyor.", o("tugma", "bosh_ekran"));
        if (b && s.matches("(skrinshot|skrinshotni|skrin|ekranni rasmga)( ol| qil)")) return new Ish("telefon_tugma", "Oldim.", o("tugma", "skrinshot"));
        if (b && s.matches("(pastga|pastroqqa)( sur| tush| tushir| varaqla)?|keyingi video(ga o't|siga o't)?")) return new Ish("ekran_sur", "Tayyor.", o("yon", "past"));
        if (b && s.matches("(tepaga|yuqoriga)( sur| chiq| ko'tar| varaqla)?|oldingi video(ga o't|ga qayt)?")) return new Ish("ekran_sur", "Tayyor.", o("yon", "tepa"));
        String il = "", sq = s;
        if ((m = QAYERDAGI.matcher(s)).find()) { il = nom(m.group(1)); sq = m.group(2); }
        if (b && (m = SAQLA.matcher(sq)).find() && (m.group(1) != null || m.group(2) != null || m.group(3) != null) && !(s.contains("tashla") && m.group(3) == null) && !(s.contains("yubor") && m.group(3) == null)) return new Ish("saqla", "Saqlandi.", o("nima", "ekran", "matn", "", "ilova", il));
        if (b && (m = CHAT1.matcher(s)).find() && !NOANIQ.matcher(m.group(2)).find()) { String i = Asbob.ilovaNomi(c, nom(m.group(1))); if (i != null) return new Ish("ilova_och", "Ochildi.", o("nom", i, "korsat", true, "chat", m.group(2))); }
        if (b && (m = CHAT2.matcher(s)).find() && !NOANIQ.matcher(m.group(1)).find()) { String i = Asbob.ilovaNomi(c, "telegram"); if (i != null) return new Ish("ilova_och", "Ochildi.", o("nom", i, "korsat", true, "chat", m.group(1))); }
        if ((m = ILOVA.matcher(s)).find()) { String i = Asbob.ilovaNomi(c, nom(m.group(1))); if (i != null) return new Ish("ilova_och", "Ochildi.", o("nom", i, "korsat", true)); }
        if ((m = MUSIQA.matcher(s)).find() && !NOANIQ.matcher(m.group(2)).find()) return new Ish("musiqa_qoy", "Qo'ydim.", o("qidiruv", m.group(2), "ilova", m.group(1) == null ? "" : nom(m.group(1))));
        if ((m = MUSIQA2.matcher(s)).find() && !NOANIQ.matcher(m.group(2)).find()) return new Ish("musiqa_qoy", "Qo'ydim.", o("qidiruv", m.group(2), "ilova", nom(m.group(1))));
        return null;
    }

    private static String nom(String s) {
        switch (s.replace(" ", "")) {
            case "yutub": case "yutube": case "utub": return "youtube";
            case "insta": case "instagramm": return "instagram";
            case "tg": case "telega": case "telegramm": return "telegram";
            case "vatsap": case "vatsapp": case "votsap": return "whatsapp";
            case "tiktok": return "tiktok";
            case "pleymarket": case "playmarket": return "play store";
            default: return s;
        }
    }

    // funksiya natijasi; "xato..." yoki chala bo'lsa, davomini model hal qiladi
    static String bajar(Context c, Ish i) {
        String n = Boshqar.bormi(i.nom) ? Boshqar.bajar(c, i.nom, i.a) : Asbob.bajar(c, i.nom, i.a);
        Asbob.yozib(c, "tez " + i.nom, n);
        return n;
    }

    static boolean bitdi(String n) { return !n.startsWith("xato") && !n.startsWith("TASDIQ") && !n.contains("topilmadi") && !n.startsWith("Telefonda saqlandi"); }
}
