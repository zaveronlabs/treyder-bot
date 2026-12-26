package uz.zaveron.yodla;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileNotFoundException;
import java.util.Map;

// Alohida Kei ilovasi uchun eshik: kaliti, xotirasi, qahramoni va ovozini bir marta beradi, keyin faqat bugungi darslar va qulf holatini aytadi.
// So'ragan ilova uz.zaveron.kei bo'lishi va Yodla bilan bir xil imzolangan bo'lishi shart. Ko'chib bo'lgach shaxsiy narsalar eshigi yopiladi.
public class KeiEshik extends ContentProvider {
    static final String KEI = "uz.zaveron.kei";

    private static long ornatilgan(Context c) {
        try { return c.getPackageManager().getPackageInfo(KEI, 0).firstInstallTime; } catch (Exception e) { return 0; }
    }

    // Kei o'z ilovasiga ko'chib bo'lganmi (ilova o'chirib qayta o'rnatilsa, eshik yana ochiladi)
    static boolean alohida(Context c) {
        long t = ornatilgan(c);
        return t != 0 && t == Hamroh.sp(c).getLong("kochdi", 0);
    }

    // Yodla ochilganda kichik Kei chetga chiqib, mikrofonni bo'shatib tursin
    static void xabar(Context c, boolean oldinda) {
        if (ornatilgan(c) == 0) return;
        try { c.sendBroadcast(new Intent("uz.zaveron.kei.YODLA").setClassName(KEI, KEI + ".Yonish").putExtra("on", oldinda)); } catch (Exception e) { }
    }

    private void tekshir() {
        Context c = getContext();
        if (!KEI.equals(getCallingPackage()) || c.getPackageManager().checkSignatures(KEI, c.getPackageName()) != PackageManager.SIGNATURE_MATCH) throw new SecurityException("Faqat Kei");
    }

    private static void yig(JSONArray a, File f, String nom) {
        if (f.isDirectory()) { File[] l = f.listFiles(); if (l != null) for (File x : l) yig(a, x, nom + "/" + x.getName()); }
        else if (f.isFile()) a.put(nom);
    }

    @Override
    public Bundle call(String amal, String arg, Bundle b) {
        tekshir();
        Context c = getContext();
        SharedPreferences p = Hamroh.sp(c);
        Bundle r = new Bundle();
        try {
            switch (amal) {
                case "holat": r.putBoolean("bor", !alohida(c) && !p.getString("kalit", "").isEmpty()); return r;
                case "ol": {
                    if (alohida(c)) return null;
                    JSONObject o = new JSONObject();
                    for (Map.Entry<String, ?> e : p.getAll().entrySet()) {
                        String k = e.getKey();
                        Object v = e.getValue();
                        // telefon ruxsati bilan bog'liq va eskirgan sozlamalar ko'chmaydi
                        if (v == null || k.equals("yoniq") || k.equals("yodla") || k.equals("kochdi") || k.equals("jonli") || k.equals("kei") || k.equals("yashirin")) continue;
                        String t = v instanceof Boolean ? "b" : v instanceof Integer ? "i" : v instanceof Long ? "l" : v instanceof Float ? "f" : v instanceof String ? "s" : null;
                        if (t != null) o.put(k, new JSONObject().put("t", t).put("v", v instanceof Float ? ((Float) v).doubleValue() : v));
                    }
                    JSONArray f = new JSONArray();
                    yig(f, new File(c.getFilesDir(), "qahramon"), "qahramon");
                    yig(f, new File(c.getFilesDir(), "uzovoz"), "uzovoz");
                    yig(f, new File(c.getNoBackupFilesDir(), "ovozim.bin"), "nobackup/ovozim.bin");
                    r.putString("sozlama", o.toString()); r.putString("fayllar", f.toString());
                    return r;
                }
                case "tugadi":
                    p.edit().putLong("kochdi", ornatilgan(c)).putBoolean("yoniq", false).putBoolean("heyKei", false).putString("eslatmalar", "[]").commit();
                    if (!Hamroh.darsRejim) c.stopService(new Intent(c, Hamroh.class));
                    Asbob.rejala(c);
                    return r;
                case "bugun": r.putString("bugun", p.getString("yodla", "{}")); r.putString("rejim", Qulf.hisobla(c, false).rejim); return r;
                case "qulf": r.putBoolean("qulfda", Qulf.men != null && Qulf.men.qulfda()); return r;
            }
        } catch (Exception e) { return null; }
        return null;
    }

    @Override
    public ParcelFileDescriptor openFile(Uri u, String mode) throws FileNotFoundException {
        tekshir();
        Context c = getContext();
        String y = u.getQueryParameter("y");
        if (alohida(c) || !"r".equals(mode) || y == null || y.contains("..") || !(y.startsWith("qahramon/") || y.startsWith("uzovoz/") || y.equals("nobackup/ovozim.bin"))) throw new FileNotFoundException("yopiq");
        return ParcelFileDescriptor.open(y.startsWith("nobackup/") ? new File(c.getNoBackupFilesDir(), "ovozim.bin") : new File(c.getFilesDir(), y), ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override public boolean onCreate() { return true; }
    @Override public Cursor query(Uri u, String[] a, String s, String[] b, String o) { return null; }
    @Override public String getType(Uri u) { return null; }
    @Override public Uri insert(Uri u, ContentValues v) { return null; }
    @Override public int delete(Uri u, String s, String[] a) { return 0; }
    @Override public int update(Uri u, ContentValues v, String s, String[] a) { return 0; }
}
