package uz.zaveron.kei;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.Iterator;

// Yodla bilan aloqa: Kei'ning kaliti, xotirasi, qahramoni va ovozini bir marta ko'chirib oladi, keyin bugungi darslarni so'rab turadi.
// Hammasi telefonning ichida qoladi. Yodla tomonda buni KeiEshik beradi: faqat bir xil kalit bilan imzolangan Kei ilovasiga.
final class Kochish {
    static final String YODLA = "uz.zaveron.yodla";
    private static final Uri U = Uri.parse("content://uz.zaveron.yodla.kei");

    static boolean yodlaBor(Context c) { return c.getPackageManager().getLaunchIntentForPackage(YODLA) != null; }

    private static Bundle ayt(Context c, String amal) {
        try { return c.getContentResolver().call(U, amal, null, null); } catch (Exception e) { return null; }
    }

    // "bor" = ko'chirsa bo'ladi, "eski" = Yodla yangilanmagan, "yoq" = ko'chiradigan narsa yo'q
    static String holat(Context c) {
        if (!yodlaBor(c)) return "yoq";
        Bundle b = ayt(c, "holat");
        return b == null ? "eski" : b.getBoolean("bor") ? "bor" : "yoq";
    }

    static volatile String jarayon = "";

    // "" = ko'chdi, aks holda sababi. Ishchi oqimda chaqiriladi
    static synchronized String kochir(Context c) {
        Bundle b = ayt(c, "ol");
        if (b == null) return "Yodla javob bermadi. Avval Yodla'ni yangilab, bir marta och.";
        try {
            JSONObject p = new JSONObject(b.getString("sozlama", "{}"));
            if (p.length() == 0) return "Yodla'da ko'chiradigan narsa topilmadi.";
            // fayllar avval: yarmida uzilsa, sozlamalar yangi faylsiz qolib ketmasin
            JSONArray f = new JSONArray(b.getString("fayllar", "[]"));
            for (int i = 0; i < f.length(); i++) {
                String y = f.getString(i);
                jarayon = Math.round(i * 100f / f.length()) + "%";
                File joy = y.startsWith("nobackup/") ? new File(c.getNoBackupFilesDir(), y.substring(9)) : new File(c.getFilesDir(), y);
                if (y.contains("..")) continue;
                joy.getParentFile().mkdirs();
                File v = new File(joy.getPath() + ".yangi");
                try (InputStream in = c.getContentResolver().openInputStream(U.buildUpon().appendPath("fayl").appendQueryParameter("y", y).build()); FileOutputStream o = new FileOutputStream(v)) {
                    byte[] t = new byte[65536];
                    for (int n; (n = in.read(t)) > 0; ) o.write(t, 0, n);
                }
                if (joy.exists()) joy.delete();
                if (!v.renameTo(joy)) return "Fayl saqlanmadi: " + joy.getName();
            }
            SharedPreferences.Editor e = Hamroh.sp(c).edit();
            for (Iterator<String> it = p.keys(); it.hasNext(); ) {
                String k = it.next();
                JSONObject x = p.getJSONObject(k);
                switch (x.getString("t")) {
                    case "b": e.putBoolean(k, x.getBoolean("v")); break;
                    case "i": e.putInt(k, x.getInt("v")); break;
                    case "l": e.putLong(k, x.getLong("v")); break;
                    case "f": e.putFloat(k, (float) x.getDouble("v")); break;
                    case "s": e.putString(k, x.getString("v"));
                }
            }
            e.putBoolean("kochdi", true).remove("qahramonXato").remove("xato");
            if (!e.commit()) return "Saqlanmadi, joy yetmayotgan bo'lishi mumkin.";
            ayt(c, "tugadi");       // Yodla o'zidagi Kei'ni to'xtatadi: ikkita Kei bo'lib qolmasin
            Asbob.rejala(c);
            return "";
        } catch (Exception e) { return "Ko'chmadi: " + e.getMessage(); }
        finally { jarayon = ""; }
    }

    // ---------- Yodla'dagi bugungi holat ----------
    private static volatile String rejim = "";

    static void bugun(Context c) {
        try {
            Bundle b = yodlaBor(c) ? ayt(c, "bugun") : null;
            rejim = b == null ? "" : b.getString("rejim", "");
            Hamroh.sp(c).edit().putString("yodla", b == null ? "{}" : b.getString("bugun", "{}")).apply();
        } catch (Exception e) { }
    }

    static String rejim(Context c) { return rejim; }

    // Yodla'ning dars yoki uyqu qulfi hozir ishlayaptimi (amaldan oldin har safar so'raladi)
    static boolean qulfda(Context c) {
        Bundle b = yodlaBor(c) ? ayt(c, "qulf") : null;
        return b != null && b.getBoolean("qulfda");
    }

    static String dars(Context c, String bolim) {
        Intent i = c.getPackageManager().getLaunchIntentForPackage(YODLA);
        if (i == null) return "xato: telefonda Yodla ilovasi yo'q";
        try {
            c.startActivity(i.putExtra("sahifa", "dars:" + (bolim.isEmpty() ? "navbatdagi" : bolim)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP));
            return "Yodla ochilyapti, dars o'sha yerda boshlanadi. Bir og'iz omad tila va jim bo'l.";
        } catch (Exception e) { return "xato: Yodla ochilmadi"; }
    }
}
