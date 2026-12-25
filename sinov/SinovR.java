package uz.zaveron.yodla;
import android.content.*;
import org.json.JSONObject;
// FAQAT emulyator sinovi uchun: haqiqiy ilovaga qo'shilmaydi
public class SinovR extends BroadcastReceiver {
    @Override public void onReceive(Context c0, Intent i) {
        final Context c = c0.getApplicationContext();
        final String nom = i.getStringExtra("nom"), a = new String(android.util.Base64.decode(i.getStringExtra("a"), 0)), id = i.getStringExtra("id");
        new Thread(() -> {
            String r;
            try {
                if ("gap".equals(nom)) { Boshqar.eshitdim(a); r = "ok"; }
                else if ("yangi".equals(nom)) { Boshqar.yangiSuhbat(); r = "ok"; }
                else if ("elon".equals(nom)) { org.json.JSONArray x = Asbob.elonlar(c, false); r = x.length() + " ta; bo'sh properties: " + x.toString().contains("\"properties\":{}") + "\n" + x.toString(); }
                else if ("yoq".equals(nom)) { Hamroh.sp(c).edit().putBoolean("boshqar", true).putBoolean("ekran", true).putBoolean("yoniq", true).commit(); Hamroh.boshla(c); r = "imo=" + (Qulf.men != null && Boshqar.imoBor(Qulf.men)); }
                else { long t = System.currentTimeMillis(); r = Boshqar.bormi(nom) ? Boshqar.bajar(c, nom, new JSONObject(a)) : Asbob.bajar(c, nom, new JSONObject(a)); r += "\n[" + (System.currentTimeMillis() - t) + " ms]"; }
            } catch (Throwable e) { r = "ISTISNO " + e; }
            try (java.io.FileOutputStream o = new java.io.FileOutputStream(new java.io.File(c.getExternalFilesDir(null), id + ".txt"))) { o.write((r + "\nTAMOM\n").getBytes()); } catch (Exception e) { }
        }).start();
    }
}
