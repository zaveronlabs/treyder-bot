package PAKET;
import android.content.*;
import java.io.File;
import org.json.JSONObject;
// FAQAT emulyator sinovi uchun: haqiqiy ilovaga qo'shilmaydi
public class SinovR extends BroadcastReceiver {
    @Override public void onReceive(Context c0, Intent i) {
        final Context c = c0.getApplicationContext();
        final String nom = i.getStringExtra("nom"), a = new String(android.util.Base64.decode(i.getStringExtra("a"), 0)), id = i.getStringExtra("id");
        new Thread(() -> {
            String r;
            try {
                SharedPreferences p = Hamroh.sp(c);
                if ("ek".equals(nom)) {
                    p.edit().putString("kalit", "SINOV-soxta-kalit-0123456789").putString("xotira", "[\"Choyni yaxshi ko'radi\",\"Koreyaga ketmoqchi\"]").putString("xarakter", "mehribon")
                        .putString("tarix", "[{\"r\":\"u\",\"t\":\"Salom\",\"at\":" + System.currentTimeMillis() + "},{\"r\":\"m\",\"t\":\"Salom Gojo, keldingmi\",\"at\":" + System.currentTimeMillis() + "}]")
                        .putString("eslatmalar", "[{\"at\":" + (System.currentTimeMillis() + 36000000L) + ",\"t\":\"Suv ich\",\"har\":true}]").putBoolean("yoniq", true).putBoolean("jonli", false).putFloat("uzTez", 1.25f).putLong("oziOxirgi", 1234567890123L).putInt("ozTez", 45).commit();
                    fayl(new File(c.getFilesDir(), "uzovoz/sinov.bin"), 3000000); fayl(new File(c.getFilesDir(), "qahramon/a/b.txt"), 10); fayl(new File(c.getNoBackupFilesDir(), "ovozim.bin"), 772);
                    r = "ekildi"; }
                else if ("oqi".equals(nom)) {
                    r = ""; for (String k : new java.util.TreeSet<>(p.getAll().keySet())) { Object v = p.getAll().get(k); String s = "kalit".equals(k) ? "uzunligi " + v.toString().length() : v.toString(); r += k + "=" + (s.length() > 70 ? s.substring(0, 70) + ".." : s) + " (" + v.getClass().getSimpleName() + "); "; }
                    r += "\nuzovoz " + new File(c.getFilesDir(), "uzovoz/sinov.bin").length() + ", qahramon " + new File(c.getFilesDir(), "qahramon/a/b.txt").length() + ", ovozim " + new File(c.getNoBackupFilesDir(), "ovozim.bin").length() + "\nHamroh=" + (Hamroh.men != null); }
                else if ("js".equals(nom)) {
                    java.lang.reflect.Field fa = MainActivity.class.getDeclaredField("faol"), fl = MainActivity.class.getDeclaredField("web"); fa.setAccessible(true); fl.setAccessible(true);
                    final android.webkit.WebView w = (android.webkit.WebView) fl.get(fa.get(null)); final String[] j = {null};
                    w.post(() -> w.evaluateJavascript(a, v -> j[0] = String.valueOf(v))); for (int t = 0; t < 40 && j[0] == null; t++) Thread.sleep(200); r = String.valueOf(j[0]); }
                else if ("zul".equals(nom)) {
                    // mp3 ochilishi, yangi tomoq tezligi va fe'l matni (faqat sinovda)
                    Class<?> H = Class.forName("uz.zaveron.kei.Hamroh");
                    java.lang.reflect.Method m = H.getDeclaredMethod("mp3Och", java.io.File.class); m.setAccessible(true);
                    byte[] b = (byte[]) m.invoke(null, new java.io.File(c.getExternalFilesDir(null), "s.mp3"));
                    r = "mp3 " + (b == null ? "OCHILMADI" : b.length / 48 + " ms");
                    Class<?> F = Class.forName("uz.zaveron.kei.Fon");
                    java.lang.reflect.Method bt = F.getDeclaredMethod("butun", Context.class, byte[].class); bt.setAccessible(true);
                    for (int g = 0; g < 2 && b != null; g++) { p.edit().putInt("zulTur", g).commit(); long t = System.currentTimeMillis(); byte[] o = (byte[]) bt.invoke(null, c, b); r += " | " + g + ": " + o.length / 48 + " ms ovoz, " + (System.currentTimeMillis() - t) + " ms ish"; }
                    p.edit().putInt("zulTur", 0).commit();
                    // yangi ovoz fayllari: avval ularsiz (yuqorida), endi yuklab
                    Class<?> TU = Class.forName("uz.zaveron.kei.Tus");
                    java.lang.reflect.Method tyu = TU.getDeclaredMethod("yukla", Context.class, boolean.class), tta = TU.getDeclaredMethod("tayyor", Context.class), tho = TU.getDeclaredMethod("holat", Context.class), toc = TU.getDeclaredMethod("yasa", Context.class, Class.forName("uz.zaveron.kei.Tus$Model"), String.class), tol = TU.getDeclaredMethod("ol", Context.class);
                    for (java.lang.reflect.Method q : new java.lang.reflect.Method[]{tyu, tta, tho, toc, tol}) q.setAccessible(true);
                    tyu.invoke(null, c, true); for (int t = 0; t < 160 && !(Boolean) tta.invoke(null, c); t++) Thread.sleep(500);
                    r += "\nTUS " + tho.invoke(null, c);
                    // haqiqiy telefon ovozi: model yuklanadi, erkak ovozi bilan gapiradi
                    Class<?> U = Class.forName("uz.zaveron.kei.UzOvoz");
                    java.lang.reflect.Method yu = U.getDeclaredMethod("yukla", Context.class), ta = U.getDeclaredMethod("tayyor", Context.class), ha = U.getDeclaredMethod("hammasi", Context.class, String.class);
                    yu.setAccessible(true); ta.setAccessible(true); ha.setAccessible(true);
                    java.lang.reflect.Field ox = U.getDeclaredField("oxirgiXato"); ox.setAccessible(true);
                    yu.invoke(null, c);
                    for (int t = 0; t < 120 && !(Boolean) ta.invoke(null, c); t++) Thread.sleep(500);
                    for (int g = 0; g < 3; g++) {       // 0 Jarvis, 1 Ultron, 2 oddiy Kei (ayol ovozi buzilmaganmi)
                        p.edit().putInt("zulTur", g % 2).putBoolean("zulmat", g < 2).commit();
                        long t = System.currentTimeMillis(); byte[] o = (byte[]) ha.invoke(null, c, "Xush kelibsan, boss. Soat sakkizda darsing bor. Buyruq ber.");
                        r += " | uz" + g + ": " + (o == null ? "YO'Q " + ox.get(null) : o.length / 48 + " ms ovoz, " + (System.currentTimeMillis() - t) + " ms ish");
                        if (o != null) { if (g < 2) o = (byte[]) bt.invoke(null, c, o); java.nio.file.Files.write(new java.io.File(c.getExternalFilesDir(null), "uz" + g + ".pcm").toPath(), o); }
                    }
                    r += "\nTUS keyin " + tho.invoke(null, c);
                    // sekin deb topilsa ham almashtirishning o'zi ishlashini ko'ramiz
                    for (int g = 0; g < 2; g++) {
                        p.edit().putInt("zulTur", g).putBoolean("zulmat", true).putFloat("tusTez", 9f).commit();
                        byte[] o = (byte[]) ha.invoke(null, c, "Xayrli kech, boss. Bitta dars qoldi. Hozir ochaymi?");
                        long t = System.currentTimeMillis(); Object y = toc.invoke(null, c, tol.invoke(null, c), "m1");
                        if (y == null) { r += " | tus" + g + " YO'Q"; continue; }
                        java.io.ByteArrayOutputStream z = new java.io.ByteArrayOutputStream(); java.lang.reflect.Method yi = y.getClass().getDeclaredMethod("ishla", byte[].class), yt = y.getClass().getDeclaredMethod("tugat"); yi.setAccessible(true); yt.setAccessible(true); z.write((byte[]) yi.invoke(y, (Object) o)); z.write((byte[]) yt.invoke(y));
                        r += " | tus" + g + ": " + o.length / 48 + " -> " + z.size() / 48 + " ms, " + (System.currentTimeMillis() - t) + " ms ish";
                        java.nio.file.Files.write(new java.io.File(c.getExternalFilesDir(null), "uz" + g + ".pcm").toPath(), z.toByteArray());
                    }
                    p.edit().putInt("zulTur", 0).putBoolean("zulmat", true).commit();
                    java.lang.reflect.Method tz = Class.forName("uz.zaveron.kei.Hamroh$Aql").getDeclaredMethod("tizim", H, Context.class, boolean.class); tz.setAccessible(true);
                    r += "\n" + tz.invoke(null, null, c, true);
                    java.lang.reflect.Method cq = Class.forName("uz.zaveron.kei.Hamroh$Aql").getDeclaredMethod("chaqirdi", Context.class); cq.setAccessible(true);
                    // aqlli miya uchun sozlama xabari va o'ylash belgisi
                    try { Class<?> JJ = Class.forName("uz.zaveron.kei.Jonli"); java.lang.reflect.Constructor<?> jk = JJ.getDeclaredConstructor(H, boolean.class); jk.setAccessible(true);
                    java.lang.reflect.Field mf = H.getDeclaredField("men"); mf.setAccessible(true); Object men0 = mf.get(null); for (int t = 0; t < 20 && men0 == null; t++) { if (t == 0) { java.lang.reflect.Method bo = H.getDeclaredMethod("boshla", Context.class); bo.setAccessible(true); bo.invoke(null, c); } Thread.sleep(500); men0 = mf.get(null); }
                    Object jo = jk.newInstance(men0, false);
                    java.lang.reflect.Method js = JJ.getDeclaredMethod("setup", String.class, int.class, String.class, String.class), hb = JJ.getDeclaredMethod("holatBelgi", org.json.JSONObject.class), oy = JJ.getDeclaredMethod("oylayapti");
                    js.setAccessible(true); hb.setAccessible(true); oy.setAccessible(true);
                    org.json.JSONObject se = ((org.json.JSONObject) js.invoke(jo, "gemini-3.8-live-extended-thinking", 4, "Charon", "T")).getJSONObject("setup");
                    int nb = se.toString().split("NON_BLOCKING", -1).length - 1, fn = se.getJSONArray("tools").getJSONObject(1).getJSONArray("functionDeclarations").length();
                    String es = ((org.json.JSONObject) js.invoke(jo, "gemini-3.8-live", 4, "Charon", "T")).toString();
                    hb.invoke(jo, new org.json.JSONObject("{\"serverContent\":{\"turnComplete\":true,\"interactionStatus\":\"IN_PROGRESS\"}}")); Object o1 = oy.invoke(jo);
                    hb.invoke(jo, new org.json.JSONObject("{\"interactionStatus\":\"IDLE\"}")); Object o2 = oy.invoke(jo);
                    r += "\nFIKR amal " + fn + " nonblocking " + nb + " gc " + se.getJSONObject("generationConfig") + " eskida " + (es.contains("NON_BLOCKING") || es.contains("thinkingConfig")) + " holat " + o1 + "/" + o2; } catch (Throwable e) { r += "\nFIKR XATO " + e + " " + e.getCause(); }
                    String jv = (String) tz.invoke(null, null, c, false); r += "\nMATNLI YO'L: " + jv.length() + " harf, amallar " + jv.contains("amallar ro'yxatiga");
                    r += "\nCHAQIRDI1: " + cq.invoke(null, c);
                    String eski = p.getString("tarix", "[]");
                    p.edit().putString("tarix", "[{\"r\":\"m\",\"t\":\"Voy, keldingmi\",\"at\":" + System.currentTimeMillis() + "},{\"r\":\"m\",\"t\":\"Eshitaman, boss.\",\"z\":true,\"at\":" + System.currentTimeMillis() + "}]").commit();
                    String j2 = (String) tz.invoke(null, null, c, true); r += "\nCHAQIRDI2: " + cq.invoke(null, c) + "\nBELGI zul: " + (j2.contains("Kei: Voy") && j2.contains("Sen: Eshitaman"));
                    p.edit().putInt("zulTur", 1).commit(); r += "\nULTRON: " + ((String) tz.invoke(null, null, c, true)).substring(0, 60);
                    p.edit().putInt("zulTur", 0).putBoolean("zulmat", false).commit(); j2 = (String) tz.invoke(null, null, c, true);
                    r += "\nBELGI kei: " + (j2.contains("Sen: Voy") && j2.contains("Zulmat: Eshitaman")) + "\nKEI: " + j2 + "\nKEI CHAQIRDI: " + cq.invoke(null, c);
                    p.edit().putBoolean("zulmat", true).putString("tarix", eski).commit();
                }
                else if ("gap".equals(nom)) { Boshqar.eshitdim(a); r = "ok"; }
                else if ("sp".equals(nom)) { String[] q = a.split("="); p.edit().putBoolean(q[0], "1".equals(q[1])).commit(); r = "ok"; }
                else if ("ekranol".equals(nom)) { byte[] b = Ekran.ol(500, 60); r = b == null ? "xato " + Ekran.oxirgiXato : b.length + " bayt"; }
                else { long t = System.currentTimeMillis(); r = Boshqar.bormi(nom) ? Boshqar.bajar(c, nom, new JSONObject(a)) : Asbob.bajar(c, nom, new JSONObject(a)); r += "\n[" + (System.currentTimeMillis() - t) + " ms]"; }
            } catch (Throwable e) { r = "ISTISNO " + android.util.Log.getStackTraceString(e); }
            try (java.io.FileOutputStream o = new java.io.FileOutputStream(new File(c.getExternalFilesDir(null), id + ".txt"))) { o.write((r + "\nTAMOM\n").getBytes()); } catch (Exception e) { }
        }).start();
    }
    static void fayl(File f, int n) throws Exception { f.getParentFile().mkdirs(); try (java.io.FileOutputStream o = new java.io.FileOutputStream(f)) { o.write(new byte[n]); } }
}
