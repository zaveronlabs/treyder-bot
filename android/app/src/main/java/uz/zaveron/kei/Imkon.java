package uz.zaveron.kei;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.provider.Settings;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Locale;

// Kei'ning imkoniyatlari bitta ro'yxatda. Ilovadagi tugma ham, "ekranimni ko'r" degan gap ham shu yerdan o'tadi.
// Yangi imkoniyat qo'shish = ROYXAT ga bitta qator va uning ishini yozish.
final class Imkon {
    // kalit, nomi, izohi, model uchun nomi, kerakli ruxsat, so'raladigan savol ("" = so'ramasdan yoqiladi)
    private static final String[][] ROYXAT = {
            {"pufak", "Boshqa ilovalarda ham yonimda tursin", "Kichkina Kei ekran burchagida turadi, bossang gaplashasan.", "kichik_kei", "ustga", ""},
            {"ozi", "O'zi gap boshlasin", "Ertalab salomlashadi, dars vaqtini eslatadi, ba'zan gapga soladi.", "ozi_gap_boshlash", "", ""},
            {"heyKei", "«Hey Kei» desam kelsin", "Telefonga tegmasdan chaqirasan. Ovozing faqat telefonda tekshiriladi.", "hey_kei", "mik", ""},
            {"ovozim", "Faqat mening ovozimni eshitsin", "Boshqalar va televizor gapirsa, e'tibor bermaydi.", "faqat_ovozim", "ovozim", ""},
            {"ekran", "Ekranimni ko'rsin", "Gaplashganda nima ochiq turganini biladi. Rasm javob uchun Google'ga ketadi; bank va pul ilovalari ko'rinmaydi.", "ekran", "xizmat", "Kei suhbat paytida ekraningni ko'rsinmi? Rasmi javob uchun Google'ga yuboriladi."},
            {"ekranXotira", "Ekranda bo'lganini eslab qolsin", "«5 daqiqa oldin nima qildim?» desang, aytadi. Yozuvlar 24 soat telefoningda turadi.", "ekran_xotirasi", "ekran", "Kei ekraningda bo'lgan narsalarni 24 soat eslab yursinmi? Yozuvlar telefoningda turadi."},
            {"boshqar", "Telefonimni boshqarsin", "«Telegramni och», «pastga sur» desang, o'zi qiladi. Yuborish va o'chirishdan oldin so'raydi.", "boshqarish", "xizmat", "Kei sen so'raganingda ekrandagi tugmalarni o'zi bossinmi?"},
            {"erkin", "SMS, parol va ruxsat oynalariga ham kirsin", "Bank va pul ilovalari baribir yopiq. Ko'rgani javob uchun Google'ga ketadi. Ruxsat berish va yuborishdan oldin «Ha» so'raydi.", "maxfiy_oynalar", "xizmat", "SMS, parol va ruxsat oynalari ham ochilsinmi? Ulardagi kodlar javob uchun Google'ga ketishi mumkin."},
            {"parda", "Ishlayotganda ekranni yopib tursin", "Xabarni o'qish kabi ishlarda ilovalar qora parda ostida ochiladi, oxirida qaytadi. Pardani bossang, to'xtaydi.", "yopiq_ishlash", "xizmat", ""},
            {"oyin", "O'yinda sherik bo'lsin", "O'ynayotganingda qarab turadi, ahyonda gap qo'shadi.", "oyin_sherigi", "ekran", "Kei o'yin paytida ekraningga qarab tursinmi? Bir necha daqiqada bitta rasm Google'ga ketadi."},
            {"musiqada", "Musiqa va video paytida ham gapirsin", "O'chiq bo'lsa, xalaqit bermaydi.", "musiqada_gapirish", "", ""},
    };
    static final String NOMLAR = "kichik_kei, ozi_gap_boshlash, hey_kei, faqat_ovozim, ekran, ekran_xotirasi, boshqarish, maxfiy_oynalar, yopiq_ishlash, oyin_sherigi, musiqada_gapirish, fel, gap_tezligi yoki korinish (zulmat yoki kei)";

    // Zulmat: Kei o'rnida qorong'ida bitta dumaloq
    static void zulmatQoy(Context c, boolean on) {
        Hamroh.sp(c).edit().putBoolean("zulmat", on).commit();
        Hamroh h = Hamroh.men;
        if (h != null) h.pufakQayta();
        MainActivity.rejimYangi();
    }

    private static boolean odatda(String k) { return "pufak".equals(k) || "ozi".equals(k) || "erkin".equals(k) || "parda".equals(k); }

    static boolean yoniq(Context c, String k) {
        SharedPreferences p = Hamroh.sp(c);
        return p.getBoolean(k, odatda(k)) && !("pufak".equals(k) && p.getBoolean("yashirin", false));
    }

    // yetishmayotgan ruxsat: "" = hammasi joyida
    static String kerak(Context c, String r) {
        switch (r) {
            case "ustga": return Settings.canDrawOverlays(c) ? "" : "ustga";
            case "mik": return c.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED ? "" : "mik";
            case "xizmat": { String h = Ekran.holat(); return h.isEmpty() ? "" : "eski".equals(h) ? "eski" : "qayta".equals(h) ? "qayta" : "xizmat"; }
            case "ekran": return !Hamroh.sp(c).getBoolean("ekran", false) ? "ekran" : kerak(c, "xizmat");
            case "ovozim": return Ovozim.bor(c) ? "" : "ovozim";
        }
        return "";
    }

    static JSONArray royxat(Context c) throws Exception {
        JSONArray a = new JSONArray();
        for (String[] x : ROYXAT) a.put(new JSONObject().put("k", x[0]).put("nom", x[1]).put("izoh", x[2]).put("on", yoniq(c, x[0])).put("kerak", kerak(c, x[4])));
        return a;
    }

    static String holatMatn(Context c) {
        StringBuilder s = new StringBuilder();
        for (String[] x : ROYXAT) s.append(s.length() > 0 ? ", " : "").append(x[3]).append(yoniq(c, x[0]) && kerak(c, x[4]).isEmpty() ? " (yoqilgan)" : " (o'chiq)");
        return s.toString();
    }

    static void qoy(Context c, String k, boolean on) {
        SharedPreferences.Editor e = Hamroh.sp(c).edit().putBoolean(k, on);
        if ("pufak".equals(k)) e.putBoolean("yashirin", false);
        if ("heyKei".equals(k)) e.putString("heyXato", "");
        if ("ekran".equals(k) && !on) e.putBoolean("ekranXotira", false).putBoolean("oyin", false);
        e.commit();
        if (!on && ("ekranXotira".equals(k) || "ekran".equals(k))) Iz.tozala(c);
        Hamroh h = Hamroh.men;
        if (h == null) return;
        if ("heyKei".equals(k)) Hamroh.buyruq(c, "chaqiruv", null);
        if ("pufak".equals(k)) h.pufakniYangila();
    }

    // Gojo gapirib so'raganda (model chaqiradi)
    static String ovozda(Context c, String nima, String qiymat) {
        String n = nima.trim().toLowerCase(Locale.ROOT), q = qiymat.trim().toLowerCase(Locale.ROOT).replace("ʻ", "'").replace("‘", "'");
        if (n.startsWith("fe")) {
            boolean shox = q.startsWith("sho");
            if (!shox && !q.startsWith("meh")) return "xato: shox yoki mehribon bo'ladi";
            Hamroh.sp(c).edit().putString("xarakter", shox ? "shox" : "mehribon").apply();
            return "bo'ldi, endi " + (shox ? "sho'x va qaysar" : "mehribon va yumshoq") + "san. Shu ohangda bir og'iz ayt";
        }
        if (n.startsWith("kor") || n.startsWith("ko'r")) {
            boolean z = !q.startsWith("kei") && !q.startsWith("yoq") && !q.startsWith("yo'q") && !q.startsWith("o'ch");
            zulmatQoy(c, z);
            return z ? "bo'ldi, zulmat: ekranda faqat dumaloq" : "bo'ldi, yana Kei ko'rinishida";
        }
        if (n.startsWith("gap")) {
            int t = q.startsWith("kam") ? 45 : q.startsWith("ko") ? 12 : 25;
            Hamroh.sp(c).edit().putInt("ozTez", t).apply();
            return "bo'ldi, endi o'zing " + (t == 45 ? "kamroq" : t == 12 ? "ko'proq" : "o'rtacha") + " gap boshlaysan";
        }
        final boolean on = !(q.startsWith("o'ch") || q.startsWith("och") || q.startsWith("yo'q") || q.startsWith("off") || q.startsWith("false"));
        for (final String[] x : ROYXAT) {
            if (!x[3].equals(n) && !x[0].equalsIgnoreCase(n)) continue;
            if (!on) { qoy(c, x[0], false); return "o'chirildi: " + x[1]; }
            String r = kerak(c, x[4]);
            if (r.isEmpty() && yoniq(c, x[0])) return "allaqachon yoqilgan: " + x[1];
            if ("ekran".equals(r)) return "xato: avval ekranni ko'rish (ekran) yoqilishi kerak, Gojo'dan so'ra";
            if ("eski".equals(r)) return "xato: buning uchun Android 11 yoki yangirog'i kerak";
            if (!r.isEmpty()) {
                // ruxsatni faqat Gojo'ning o'zi beradi: kerakli oyna ochiladi, xolos
                try { c.startActivity(new Intent(c, MainActivity.class).putExtra("imkon", x[0]).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP)); } catch (Exception e) { }
                return "hali yoqilmadi: bunga telefon ruxsati kerak. Kei ilovasida ko'rsatma ochildi, Gojo o'zi yoqadi. Shuni bir og'iz ayt";
            }
            if (x[5].isEmpty()) { qoy(c, x[0], true); return "yoqildi: " + x[1]; }
            Hamroh.soraOyna("!" + x[5], ha -> { if (ha) qoy(c, x[0], true); });
            return "ekranda Ha / Yo'q oynasi chiqdi. Gojo \"Ha\"ni bossa yoqiladi, hali yoqilmadi. Shuni bir og'iz ayt";
        }
        return "xato: bunday sozlama yo'q. Bori: " + NOMLAR;
    }
}
