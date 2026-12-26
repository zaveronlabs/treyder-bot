package uz.zaveron.kei;

import android.content.Context;
import android.net.Uri;
import android.os.Build;

// Live2D qahramon: zip'ni ochish va o'rnatish
final class Qahramon {
    // qahramonni o'rnatadi. "" = tayyor, "RUXSAT" = telefon faylni bermadi, aks holda xato matni (ishchi oqimda)
    static String ornat(Context c, Uri u) {
        String yol = null, xato = null;
        try { yol = qahramonOch(c, u); }
        catch (SecurityException e) { xato = "RUXSAT".equals(e.getMessage()) ? "RUXSAT" : "telefon faylga ruxsat bermadi (" + e.getMessage() + ")"; }
        catch (Throwable e) { xato = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage(); }
        android.content.SharedPreferences.Editor e = Hamroh.sp(c).edit().putString("qahramonXato", yol != null ? "" : xato);
        if (yol != null) e.putString("modelYol", yol).remove("poz").remove("uyPoz").putBoolean("kei", true);
        e.commit();
        Hamroh h = Hamroh.men;
        if (yol != null && h != null) h.pufakQayta();
        return yol != null ? "" : xato;
    }

    // zip'ni ilovaning ichki papkasiga ochadi, .model3.json yo'lini qaytaradi
    static String qahramonOch(android.content.Context c, Uri u) throws Exception {
        java.io.File papka = new java.io.File(c.getFilesDir(), "qahramon_yangi");
        String sabab = null;
        // yapon zip'larida fayl nomlari Shift_JIS bo'ladi: navbat bilan urinib ko'ramiz
        for (String cs : new String[]{"UTF-8", "Shift_JIS", "CP437"}) {
            ochir(papka); papka.mkdirs();
            try (java.io.InputStream in = och(c, u)) {
                zipOch(in, papka, java.nio.charset.Charset.forName(cs), 0, new long[]{0});
                sabab = null;
                break;
            } catch (IllegalArgumentException | java.util.zip.ZipException e) { sabab = e.getMessage(); }
        }
        if (sabab != null) { ochir(papka); throw new Exception("zip o'qilmadi (" + sabab + ")"); }
        java.util.List<String> m3 = new java.util.ArrayList<>(), m2 = new java.util.ArrayList<>();
        izla(papka, "", m3, m2);
        if (m3.isEmpty()) {
            ochir(papka);
            if (!m2.isEmpty()) throw new Exception("bu eski Cubism 2 modeli (.model.json). Hozircha faqat Cubism 3/4 modellari (.model3.json) ishlaydi");
            throw new Exception("zip ichida Live2D modeli (.model3.json) topilmadi");
        }
        String topildi = m3.get(0);
        for (String x : m3) if (x.length() < topildi.length()) topildi = x;
        java.io.File eski = new java.io.File(c.getFilesDir(), "qahramon");
        ochir(eski);
        if (!papka.renameTo(eski)) throw new Exception("saqlab bo'lmadi");
        return topildi;
    }

    // fayl oqimini ochadi. Xiaomi'dagi "Yuklamalar" ruxsat xatosida fayl yo'li orqali o'qiydi (barcha fayllarga ruxsat kerak)
    static java.io.InputStream och(android.content.Context c, Uri u) throws Exception {
        try { return c.getContentResolver().openInputStream(u); }
        catch (SecurityException se) {
            String yol = null;
            try {
                if ("file".equals(u.getScheme())) yol = u.getPath();
                else {
                    String id = null;
                    try { if (android.provider.DocumentsContract.isDocumentUri(c, u)) id = android.provider.DocumentsContract.getDocumentId(u); } catch (Exception e) { }
                    if (id != null && id.startsWith("raw:")) yol = id.substring(4);
                    else {
                        String raqam = null;
                        if (id != null && id.startsWith("msf:")) raqam = id.substring(4);
                        else if (id != null && id.matches("\\d+")) raqam = id;
                        else if ("media".equals(u.getAuthority())) raqam = u.getLastPathSegment();
                        if (raqam != null) {
                            try (android.database.Cursor cr = c.getContentResolver().query(android.provider.MediaStore.Files.getContentUri("external"),
                                    new String[]{"_data"}, "_id=?", new String[]{raqam}, null)) {
                                if (cr != null && cr.moveToFirst()) yol = cr.getString(0);
                            }
                        }
                    }
                }
            } catch (Exception e) { }
            boolean ruxsat = Build.VERSION.SDK_INT < 30 || android.os.Environment.isExternalStorageManager();
            if (yol != null && ruxsat) return new java.io.FileInputStream(yol);
            throw new SecurityException(ruxsat ? "fayl yo'li topilmadi" : "RUXSAT");
        }
    }

    private static void zipOch(java.io.InputStream in, java.io.File papka, java.nio.charset.Charset cs, int chuqur, long[] jami) throws Exception {
        String kanon = papka.getCanonicalPath() + java.io.File.separator;
        java.util.zip.ZipInputStream z = new java.util.zip.ZipInputStream(new java.io.BufferedInputStream(in), cs);
        java.util.zip.ZipEntry e; byte[] b = new byte[65536];
        while ((e = z.getNextEntry()) != null) {
            String nom = e.getName();
            if (nom.contains("__MACOSX")) continue;
            java.io.File f = new java.io.File(papka, nom);
            if (!f.getCanonicalPath().startsWith(kanon)) continue; // xavfli yo'l
            if (e.isDirectory()) { f.mkdirs(); continue; }
            f.getParentFile().mkdirs();
            try (java.io.FileOutputStream o = new java.io.FileOutputStream(f)) {
                int n; while ((n = z.read(b)) > 0) { o.write(b, 0, n); jami[0] += n; if (jami[0] > 400L * 1024 * 1024) throw new Exception("fayl juda katta"); }
            }
            // zip ichidagi zip (booth'da ko'p uchraydi)
            if (chuqur < 2 && nom.toLowerCase(java.util.Locale.ROOT).endsWith(".zip")) {
                java.io.File ich = new java.io.File(f.getParentFile(), f.getName().replaceAll("(?i)\\.zip$", "") + "_zip");
                ich.mkdirs();
                for (String c2 : new String[]{cs.name(), "Shift_JIS", "UTF-8"}) {
                    try (java.io.InputStream i2 = new java.io.FileInputStream(f)) { zipOch(i2, ich, java.nio.charset.Charset.forName(c2), chuqur + 1, jami); break; }
                    catch (IllegalArgumentException | java.util.zip.ZipException x) { ochir(ich); ich.mkdirs(); }
                }
                f.delete();
            }
        }
    }

    private static void izla(java.io.File d, String yol, java.util.List<String> m3, java.util.List<String> m2) {
        java.io.File[] k = d.listFiles();
        if (k == null) return;
        for (java.io.File x : k) {
            String y = yol.isEmpty() ? x.getName() : yol + "/" + x.getName();
            if (x.isDirectory()) izla(x, y, m3, m2);
            else {
                String n = x.getName().toLowerCase(java.util.Locale.ROOT);
                if (n.endsWith(".model3.json")) m3.add(y);
                else if (n.endsWith(".model.json")) m2.add(y);
            }
        }
    }

    private static void ochir(java.io.File f) {
        if (f == null || !f.exists()) return;
        java.io.File[] k = f.listFiles();
        if (k != null) for (java.io.File x : k) ochir(x);
        f.delete();
    }
}
