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
                if ("usul".equals(nom)) {
                    if (a.equals("bosh")) { Oyinchi.sinovPaket = c.getPackageName(); Oyinchi.usulFayl(c).delete(); java.nio.file.Files.write(Oyinchi.fayl(c).toPath(), "eski".getBytes()); c.getSharedPreferences("oyin", 0).edit().clear().commit();
                        SinovOyin.zal = true; SinovOyin.avto = true; r = "usul: " + Oyinchi.boshla(c, Oyinchi.TAQLID); for (int j = 0; j < 80 && Oyinchi.usul(c).isEmpty(); j++) Thread.sleep(250); SinovOyin.avto = false; r += " => " + Oyinchi.usul(c) + " eski fayl bormi: " + Oyinchi.fayl(c).exists(); }
                    else if (a.equals("unut")) { Oyinchi.unut(c); r = "usul=[" + Oyinchi.usul(c) + "] fayllar " + Oyinchi.usulFayl(c).exists() + " " + Oyinchi.fayl(c).exists(); }
                    else { java.lang.reflect.Field fl = Oyinchi.class.getDeclaredField("taqlid"); fl.setAccessible(true); OyinTaqlid q = (OyinTaqlid) fl.get(Oyinchi.men); if (a.equals("kut")) for (int j = 0; j < 90 && q.bosqich != OyinTaqlid.BAHO; j++) Thread.sleep(250); r = "bosqich " + q.bosqich + " " + q.xabar + " | " + q.batafsil() + " | rejim " + Oyinchi.rejim; } }
                else if ("confirm".equals(nom)) {
                    final android.app.Activity[] x = {null}; ((android.app.Application) c).registerActivityLifecycleCallbacks(new android.app.Application.ActivityLifecycleCallbacks() { public void onActivityCreated(android.app.Activity y, android.os.Bundle z) { } public void onActivityStarted(android.app.Activity y) { } public void onActivityResumed(android.app.Activity y) { if (y instanceof MainActivity) x[0] = y; } public void onActivityPaused(android.app.Activity y) { } public void onActivityStopped(android.app.Activity y) { } public void onActivitySaveInstanceState(android.app.Activity y, android.os.Bundle z) { } public void onActivityDestroyed(android.app.Activity y) { } });
                    for (int j = 0; j < 60 && x[0] == null; j++) Thread.sleep(250); Thread.sleep(2500); java.lang.reflect.Field fl = MainActivity.class.getDeclaredField("web"); fl.setAccessible(true); final android.webkit.WebView w = (android.webkit.WebView) fl.get(x[0]); final String[] j1 = {"yo'q"};
                    w.post(() -> w.evaluateJavascript("setTimeout(()=>{window.sinovR=String(confirm('Sinov: o\\'chsinmi?'))},50)", null)); Thread.sleep(9000); w.post(() -> w.evaluateJavascript("window.sinovR", v -> j1[0] = v)); Thread.sleep(1000); r = "confirm natijasi: " + j1[0]; }
                else if ("gap".equals(nom)) { Boshqar.eshitdim(a); r = "ok"; }
                else if ("oyin".equals(nom)) { Oyinchi.sinovPaket = c.getPackageName(); SinovOyin.avto = a.equals("kuzat"); SinovOyin.zal = a.equals("mashq") || SinovOyin.zal; r = a.equals("mashq") ? "mashq: " + Oyinchi.boshla(c, Oyinchi.MASHQ) : a.equals("kuzat") ? "kuzat: " + Oyinchi.boshla(c, Oyinchi.KUZAT) : a.equals("holat") ? "rejim=" + Oyinchi.rejim + " oynayapti=" + Oyinchi.oynayapti + " men=" + (Oyinchi.men != null) + " joriy=" + Qulf.joriyIlova + " bilim=" + Oyinchi.bilim(c).replace('\n', '/') + "\n" + Oyinchi.hisobot : a.equals("toxta") ? "" : "boshla: " + Oyinchi.boshla(c); if (a.equals("toxta")) { Oyinchi.toxta(true); Thread.sleep(1500); r = Oyinchi.hisobot + "\n" + new String(java.nio.file.Files.readAllBytes(new java.io.File(c.getFilesDir(), "oyin.txt").toPath())); } }
                else if ("barmoq".equals(nom)) {
                    StringBuffer sb = new StringBuffer(); Barmoqlar.iz = q -> { sb.append("\n   ").append(q); android.util.Log.i("SINOVOYIN", q); };
                    Barmoqlar b = new Barmoqlar(() -> {}); float m = 1.5f;
                    String[] nomlar = {"joystik 1s", "tugma 1s", "joystik + 3 bosish", "joystik burilish", "tugma ushlab joystik"};
                    for (int j = 0; j < 5; j++) { int b0 = b.bekor, y0 = b.yuborildi; sb.append("\n").append(nomlar[j]);
                        if (j == 0) { b.joystik(true, 212*m, 500*m, 290*m, 505*m); Thread.sleep(1000); b.joystik(false,0,0,0,0); }
                        if (j == 1) { b.bos(1069*m, 498*m, 0); Thread.sleep(1000); b.qoy(); }
                        if (j == 2) { b.joystik(true, 212*m, 500*m, 290*m, 505*m); for (int z = 0; z < 3; z++) { Thread.sleep(400); b.bos(1187*m, 498*m, 100); } Thread.sleep(400); b.joystik(false,0,0,0,0); }
                        if (j == 3) { for (int z = 0; z < 4; z++) { b.joystik(true, 212*m, 500*m, (212 + (z % 2 == 0 ? 78 : -78))*m, 505*m); Thread.sleep(300); } b.joystik(false,0,0,0,0); }
                        if (j == 4) { b.bos(1069*m, 498*m, 0); Thread.sleep(300); b.joystik(true, 212*m, 500*m, 290*m, 505*m); Thread.sleep(300); b.joystik(false,0,0,0,0); Thread.sleep(300); b.qoy(); }
                        Thread.sleep(900); sb.append("  => yuborildi ").append(b.yuborildi - y0).append(", bekor ").append(b.bekor - b0); }
                    b.yop(); r = sb.toString(); }
                else if ("yangi".equals(nom)) { Boshqar.yangiSuhbat(); r = "ok"; }
                else if ("elon".equals(nom)) { org.json.JSONArray x = Asbob.elonlar(c, false); r = x.length() + " ta; bo'sh properties: " + x.toString().contains("\"properties\":{}") + "\n" + x.toString(); }
                else if ("ovozim".equals(nom)) {
                    float[] x = oqi(c, "organ"); long t = System.currentTimeMillis(); float[][] z = Ovozim.organ(c, x, x.length); r = z.length + " iz, " + z[0].length + " son, " + (System.currentTimeMillis() - t) + " ms";
                    for (String q : new String[]{"ozi", "asl", "begona"}) { float[] y = oqi(c, q); int n = Math.min(y.length, 40000); t = System.currentTimeMillis(); float[] e = Ovozim.belgi(c, y, n); r += "\n" + q + " " + Math.max(Ovozim.kopaytma(z[0], e), Ovozim.kopaytma(z[1], e)) + " (" + (System.currentTimeMillis() - t) + " ms)"; }
                }
                else if ("yoq".equals(nom)) { Hamroh.sp(c).edit().putBoolean("boshqar", true).putBoolean("ekran", true).putBoolean("yoniq", true).commit(); Hamroh.boshla(c); r = "imo=" + (Qulf.men != null && Boshqar.imoBor(Qulf.men)); }
                else { long t = System.currentTimeMillis(); r = Boshqar.bormi(nom) ? Boshqar.bajar(c, nom, new JSONObject(a)) : Asbob.bajar(c, nom, new JSONObject(a)); r += "\n[" + (System.currentTimeMillis() - t) + " ms]"; }
            } catch (Throwable e) { r = "ISTISNO " + e; }
            try (java.io.FileOutputStream o = new java.io.FileOutputStream(new java.io.File(c.getExternalFilesDir(null), id + ".txt"))) { o.write((r + "\nTAMOM\n").getBytes()); } catch (Exception e) { }
        }).start();
    }
    static float[] oqi(Context c, String n) throws Exception {
        byte[] b = java.nio.file.Files.readAllBytes(new java.io.File(c.getExternalFilesDir(null), n + ".pcm").toPath());
        float[] x = new float[b.length / 2]; for (int i = 0; i < x.length; i++) x[i] = (short) ((b[2 * i] & 0xFF) | (b[2 * i + 1] << 8)) / 32768f; return x; }
}
