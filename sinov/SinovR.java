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
