package PAKET;
import android.content.*;
import java.io.File;
import org.json.JSONObject;
// FAQAT emulyator sinovi uchun: haqiqiy ilovaga qo'shilmaydi
public class SinovR extends BroadcastReceiver {
    static volatile String kod = "";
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
                else if ("qol".equals(nom)) {
                    // yozma miya: soxta Gemini javoblari bilan haqiqiy ekranda ishlaydi
                    Class<?> H = Class.forName("uz.zaveron.kei.Hamroh"), FK = Class.forName("uz.zaveron.kei.Fikr"), IP = Class.forName("uz.zaveron.kei.Fikr$Post"), BQ = Class.forName("uz.zaveron.kei.Boshqar");
                    p.edit().putString("kalit", "SINOV-soxta-kalit-0123456789").putBoolean("boshqar", true).putString("fikrYol", "gc").putString("xotira", "[]").commit();
                    java.lang.reflect.Field mf = H.getDeclaredField("men"); mf.setAccessible(true); Object men0 = mf.get(null);
                    java.lang.reflect.Method yq = BQ.getDeclaredMethod("yoniq", Context.class); yq.setAccessible(true);
                    final StringBuilder z = new StringBuilder("men " + (men0 != null) + ", boshqarish " + yq.invoke(null, c));
                    final java.util.List<String> url = new java.util.ArrayList<>(), tana = new java.util.ArrayList<>(); final String[][] jav = {null}; final int[] n = {0};
                    Object px = java.lang.reflect.Proxy.newProxyInstance(IP.getClassLoader(), new Class<?>[]{IP}, (o, m, g) -> {
                        if (!"yubor".equals(m.getName())) return null;
                        url.add(String.valueOf(g[0]).replaceAll(".*v1beta/", "")); tana.add((String) g[2]);
                        String x = n[0] < jav[0].length ? jav[0][n[0]++] : "500|{}";
                        if (x.equals("KUT")) throw new java.net.SocketTimeoutException("sinov");
                        ((int[]) g[3])[0] = Integer.parseInt(x.substring(0, 3)); return x.substring(4); });
                    java.lang.reflect.Field pf = FK.getDeclaredField("post"); pf.setAccessible(true); pf.set(null, px);
                    java.lang.reflect.Method jv = FK.getDeclaredMethod("javob", H, String.class, org.json.JSONArray.class), oy = FK.getDeclaredMethod("oyla", Context.class, String.class, boolean.class); jv.setAccessible(true); oy.setAccessible(true);
                    org.json.JSONArray th = new org.json.JSONArray("[{\"r\":\"u\",\"t\":\"Salom\"},{\"r\":\"m\",\"t\":\"Eshitaman.\"}]");
                    String G = "200|{\"candidates\":[{\"content\":{\"role\":\"model\",\"parts\":[%s]}}]}";
                    jav[0] = new String[]{String.format(G, "{\"functionCall\":{\"id\":\"a1\",\"name\":\"ilova_och\",\"args\":{\"nom\":\"Settings\"}},\"thoughtSignature\":\"IMZO1\"}"),
                        String.format(G, "{\"functionCall\":{\"name\":\"ekran_bos\",\"args\":{\"matn\":\"Display\"}},\"thoughtSignature\":\"IMZO2\"}"),
                        String.format(G, "{\"functionCall\":{\"name\":\"ekran_sur\",\"args\":{\"yon\":\"past\"}},\"thoughtSignature\":\"IMZO3\"}"),
                        String.format(G, "{\"text\":\"**Tayyor.** Sozlamalar ochildi.\"}")};
                    z.append("\n1 GC: ").append(jv.invoke(null, men0, "sozlamalarni ochib ekran bo'limiga kir", th));
                    for (int k = 0; k < tana.size(); k++) { org.json.JSONArray ct = new org.json.JSONObject(tana.get(k)).getJSONArray("contents"); z.append("\n  ").append(url.get(k)).append(" gaplar ").append(ct.length()).append(" imzo ").append(tana.get(k).split("IMZO", -1).length - 1).append(" oxirgisi ").append(ct.getJSONObject(ct.length() - 1).toString().replace("\\n", " / ")); if (z.length() > 9000) break; }
                    z.append("\n  amallar: "); org.json.JSONArray fd = new org.json.JSONObject(tana.get(0)).getJSONArray("tools").getJSONObject(0).getJSONArray("functionDeclarations"); for (int k = 0; k < fd.length(); k++) z.append(fd.getJSONObject(k).getString("name")).append(' ');
                    z.append("\n  daraja ").append(new org.json.JSONObject(tana.get(0)).getJSONObject("generationConfig"));
                    String tz = new org.json.JSONObject(tana.get(0)).getJSONObject("systemInstruction").getJSONArray("parts").getJSONObject(0).getString("text");
                    url.clear(); tana.clear(); n[0] = 0;
                    jav[0] = new String[]{"KUT", "404|{\"error\":{\"message\":\"not found\"}}", "200|{\"id\":\"int1\",\"steps\":[{\"type\":\"thought\",\"signature\":\"s\"},{\"type\":\"function_call\",\"id\":\"f1\",\"name\":\"eslab_qol\",\"arguments\":{\"fakt\":\"Choyni shakarsiz ichadi\"}}]}",
                        "200|{\"id\":\"int2\",\"steps\":[{\"type\":\"thought\",\"signature\":\"s\"},{\"type\":\"model_output\",\"content\":[{\"type\":\"text\",\"text\":\"Yaxshi, bilib oldim.\"}]}]}"};
                    z.append("\n2 IA: ").append(jv.invoke(null, men0, "choyni shakarsiz ichaman", th)).append(" xotira ").append(p.getString("xotira", "")).append(" yo'l ").append(p.getString("fikrYol", ""));
                    for (int k = 0; k < tana.size(); k++) { org.json.JSONObject b = new org.json.JSONObject(tana.get(k)); z.append("\n  ").append(url.get(k)); if (b.has("input")) z.append(" ").append(b.opt("previous_interaction_id")).append(" ").append(b.opt("input")).append(" ").append(b.opt("generation_config")).append(" katta harf ").append(tana.get(k).contains("\"OBJECT\"")); }
                    url.clear(); tana.clear(); n[0] = 0;
                    jav[0] = new String[]{"429|{\"error\":{\"message\":\"quota search\"}}", "200|{\"id\":\"i\",\"steps\":[{\"type\":\"model_output\",\"content\":[{\"type\":\"text\",\"text\":\"Javob: 42.\"}]}]}"};
                    z.append("\n3 OYLA: ").append(oy.invoke(null, c, "6 karra 7 nechta", true)); for (int k = 0; k < tana.size(); k++) z.append("\n  ").append(url.get(k)).append(" qidiruv ").append(tana.get(k).contains("google_search")).append(" high ").append(tana.get(k).contains("\"high\""));
                    url.clear(); tana.clear(); n[0] = 0; p.edit().putString("fikrYol", "gc").commit(); java.lang.reflect.Field yf = FK.getDeclaredField("yopiq"); yf.setAccessible(true); ((java.util.Map<?, ?>) yf.get(null)).clear();
                    jav[0] = new String[]{String.format(G, "{\"text\":\"Shaxsiy chatlarga kirish xavfsizlik qoidalariga ko'ra yopiq.\"}"), String.format(G, "{\"functionCall\":{\"name\":\"ilova_och\",\"args\":{\"nom\":\"Contacts\"}},\"thoughtSignature\":\"IMZO1\"}"), String.format(G, "{\"text\":\"Ochdim, ro'yxat bo'sh.\"}")};
                    z.append("\n3b RAD: ").append(jv.invoke(null, men0, "kontaktlarga kir", th)).append(" murojaat ").append(tana.size()).append(" turtki ").append(tana.size() > 1 && tana.get(1).contains("RUXSAT BOR"));
                    n[0] = 0; tana.clear(); jav[0] = new String[]{String.format(G, "{\"text\":\"Bu qo'limdan kelmaydi.\"}"), String.format(G, "{\"text\":\"Bu qo'limdan kelmaydi, chunki pitsa pishirolmayman.\"}")};
                    z.append("\n3c RAD2: ").append(jv.invoke(null, men0, "pitsa pishir", th)).append(" murojaat ").append(tana.size());
                    java.lang.reflect.Field nf = BQ.getDeclaredField("NARX"); nf.setAccessible(true); java.util.regex.Pattern np = (java.util.regex.Pattern) nf.get(null); for (String q : new String[]{"29 000 UZS", "$2.99", "12 500 so'm", "15:42", "Rahim, 3 ta xabar"}) z.append(" ").append(q).append("=").append(np.matcher(q).find());
                    // tasdiq: ekranda so'raladi, yozilgan "ha" bilan davom etadi
                    final java.lang.reflect.Method td = BQ.getDeclaredMethod("tasdiq", String.class, String.class), es = BQ.getDeclaredMethod("eshitdim", String.class), kt = BQ.getDeclaredMethod("kut", long.class), bk = BQ.getDeclaredMethod("bekor");
                    td.setAccessible(true); es.setAccessible(true); kt.setAccessible(true); bk.setAccessible(true); bk.invoke(null);
                    for (String gap : new String[]{"ha", "yo'q"}) {
                        String b1 = String.valueOf(td.invoke(null, "k1", "\"Send\" tugmasi")).substring(0, 12);
                        new Thread(() -> { try { Thread.sleep(2500); es.invoke(null, gap); } catch (Exception e) { } }).start();
                        z.append("\n4 TASDIQ ").append(gap).append(": ").append(b1).append(" -> ").append(kt.invoke(null, 8000L)).append(" -> ").append(td.invoke(null, "k1", "\"Send\" tugmasi")); bk.invoke(null); }
                    z.append("\n4 TASDIQ jim: ").append(String.valueOf(td.invoke(null, "k2", "x")).length() > 5).append(" -> ").append(kt.invoke(null, 1500L)); bk.invoke(null);
                    // SMS, parda va ruxsat oynalari: "erkin" o'chiq va yoqiq holda; pul ilovalari doim yopiq
                    java.lang.reflect.Method bj = BQ.getDeclaredMethod("bajar", Context.class, String.class, org.json.JSONObject.class), yz = null; bj.setAccessible(true);
                    for (java.lang.reflect.Method q : BQ.getDeclaredMethods()) if (q.getName().equals("yozildi")) { yz = q; yz.setAccessible(true); }
                    for (boolean erk : new boolean[]{false, true}) {
                        p.edit().putBoolean("erkin", erk).commit();
                        for (String oy1 : new String[]{"parda", "sms", "ruxsat"}) {
                            if (yz != null) yz.invoke(null, yz.getParameterTypes().length == 0 ? new Object[0] : yz.getParameterTypes()[0] == String.class ? new Object[]{"och"} : new Object[]{c});
                            String o1 = "";
                            if (oy1.equals("parda")) o1 = String.valueOf(bj.invoke(null, c, "telefon_tugma", new org.json.JSONObject().put("tugma", "bildirishnomalar")));
                            else { Intent it = oy1.equals("sms") ? c.getPackageManager().getLaunchIntentForPackage(String.valueOf(android.provider.Telephony.Sms.getDefaultSmsPackage(c))) : new Intent("android.settings.MANAGE_DEFAULT_APPS_SETTINGS"); if (it == null) { z.append("\n6 ").append(oy1).append(" ilova yo'q"); continue; } men0.getClass().getMethod("startActivity", Intent.class).invoke(men0, it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }
                            Thread.sleep(3500);
                            String o3 = String.valueOf(bj.invoke(null, c, "ekran_oqi", new org.json.JSONObject())), o4 = oy1.equals("ruxsat") && erk ? String.valueOf(bj.invoke(null, c, "ekran_bos", new org.json.JSONObject().put("raqam", 2))) : "";
                            z.append("\n6 erkin=").append(erk).append(" ").append(oy1).append(": ").append(o1.length() > 80 ? o1.substring(0, 80) : o1).append(" | ").append((o3.length() > 260 ? o3.substring(0, 260) : o3).replace("\n", " / ")).append(" | ").append(o4.length() > 160 ? o4.substring(0, 160) : o4);
                            bk.invoke(null); bj.invoke(null, c, "telefon_tugma", new org.json.JSONObject().put("tugma", "bosh_ekran")); Thread.sleep(1500);
                        }
                    }
                    p.edit().remove("erkin").commit();
                    Class<?> EK = Class.forName("uz.zaveron.kei.Ekran"), XZ = Class.forName("uz.zaveron.kei.Xizmat"); java.lang.reflect.Field xm = XZ.getDeclaredField("men"); xm.setAccessible(true); java.lang.reflect.Method yp = EK.getDeclaredMethod("yopiq", XZ, String.class, boolean.class); yp.setAccessible(true);
                    z.append("\n7 YOPIQ erkinda:"); for (String q : new String[]{"uz.kapitalbank.app", "uz.dida.payme", "air.com.ssdsoftwaresolutions.clickuz", "com.binance.dev", "uz.uzum.app", "org.telegram.messenger", "com.android.vending", "uz.mygov.app", "com.google.android.apps.messaging"}) z.append(" ").append(q).append("=").append(yp.invoke(null, xm.get(null), q, true));
                    p.edit().remove("boshqar").commit();
                    org.json.JSONArray t0 = new org.json.JSONArray(); java.lang.reflect.Method tzz = FK.getDeclaredMethod("tizim", H, boolean.class); tzz.setAccessible(true); String o2 = (String) tzz.invoke(null, men0, false);
                    z.append("\n5 O'CHIQ PAYTDA: ").append(o2.contains("TELEFONNI BOSHQARISH")).append(" yoqiqda: ").append(tz.contains("EKRANNI BOSHQARISH yoqilgan")).append(" jonli gap qolmagan: ").append(!tz.contains("JONLI SUHBAT:") && !tz.contains("JAVOB SHAKLI") && !tz.contains("googleSearch"));
                    r = z.toString(); }
                else if ("kod".equals(nom)) { kod = a; r = "kod keldi"; }
                else if ("saq".equals(nom)) {
                    // video ustida: havolani saqlash, bot ulash (soxta tarmoq), bildirishnomadan javob, ustini to'smaslik
                    Class<?> BQ = Class.forName("uz.zaveron.kei.Boshqar"), AS = Class.forName("uz.zaveron.kei.Asbob"), TG = Class.forName("uz.zaveron.kei.Telegram"), TT = Class.forName("uz.zaveron.kei.Telegram$Tarmoq");
                    StringBuilder z = new StringBuilder();
                    java.lang.reflect.Method ab = AS.getDeclaredMethod("bajar", Context.class, String.class, org.json.JSONObject.class), yz = BQ.getDeclaredMethod("yozildi", String.class), od = BQ.getDeclaredMethod("oldinda"), es = BQ.getDeclaredMethod("eshitdim", String.class), ul = TG.getDeclaredMethod("ulash", Context.class, String.class), un = TG.getDeclaredMethod("ulangan", Context.class);
                    for (java.lang.reflect.Method q : new java.lang.reflect.Method[]{ab, yz, od, es, ul, un}) q.setAccessible(true);
                    p.edit().putBoolean("boshqar", true).commit(); yz.invoke(null, "saqla");
                    final StringBuffer ket = new StringBuffer();
                    java.lang.reflect.Field tf = TG.getDeclaredField("tarmoq"), hf = TG.getDeclaredField("holat"); tf.setAccessible(true); hf.setAccessible(true);
                    tf.set(null, java.lang.reflect.Proxy.newProxyInstance(TG.getClassLoader(), new Class[]{TT}, (o, m, g) -> { ket.append("\n   -> ").append(g[1]).append(" ").append(g[2]);
                        if ("getMe".equals(g[1])) return "{\"ok\":true,\"result\":{\"username\":\"sinov_bot\"}}";
                        if ("getUpdates".equals(g[1])) { Thread.sleep(400); return "{\"ok\":true,\"result\":[{\"update_id\":5,\"message\":{\"text\":\"/start begona\",\"chat\":{\"id\":666,\"type\":\"private\"}}}" + (kod.isEmpty() ? "" : ",{\"update_id\":6,\"message\":{\"text\":\"/start " + kod + "\",\"chat\":{\"id\":777,\"type\":\"private\"}}}") + "]}"; }
                        return "{\"ok\":true}"; }));
                    long t0 = System.currentTimeMillis();
                    if (a.equals("1")) {
                        z.append("\noldinda ").append(od.invoke(null)).append("\nSAQLA ").append(ab.invoke(null, c, "saqla", new org.json.JSONObject().put("nima", "ekran"))).append(" ").append(System.currentTimeMillis() - t0).append(" ms, oldinda ").append(od.invoke(null));
                        ul.invoke(null, c, "123456789:AAbbCCddEEffGGhhIIjjKKllMMnnOOppQQ"); for (int k = 0; k < 40 && !(Boolean) un.invoke(null, c); k++) Thread.sleep(300); Thread.sleep(1500);
                        z.append("\nULANDI ").append(un.invoke(null, c)).append(" chat ").append(p.getLong("tgChat", 0)).append(" holat '").append(hf.get(null)).append("'").append(ket);
                    } else {
                        z.append("\noldinda ").append(od.invoke(null)).append("\nSAQLA ").append(ab.invoke(null, c, "saqla", new org.json.JSONObject().put("nima", "ekran").put("matn", "mushuk"))).append(" ").append(System.currentTimeMillis() - t0).append(" ms, oldinda ").append(od.invoke(null)).append(ket);
                        z.append("\nOCH ").append(ab.invoke(null, c, "ilova_och", new org.json.JSONObject().put("nom", "Settings").put("korsat", false)));
                        org.json.JSONObject jj = new org.json.JSONObject().put("kim", "Ali").put("matn", "Ha, soat yettida boraman");
                        z.append("\nXABARLAR ").append(ab.invoke(null, c, "xabarlar", null)).append("\nJAVOB ").append(ab.invoke(null, c, "xabar_javob", jj)); Thread.sleep(2500);
                        es.invoke(null, "ha"); z.append(" -> ").append(ab.invoke(null, c, "xabar_javob", jj)).append("\noldinda ").append(od.invoke(null)).append("\nRO'YXAT ").append(p.getString("saqlangan", ""));
                    }
                    r = z.toString(); }
                else if ("tez".equals(nom)) {
                    // tez yo'l: qolip tushunishi, haqiqiy vaqtlar, bir_yola
                    Class<?> H = Class.forName("uz.zaveron.kei.Hamroh"), BQ = Class.forName("uz.zaveron.kei.Boshqar"), AS = Class.forName("uz.zaveron.kei.Asbob"), FK = Class.forName("uz.zaveron.kei.Fikr"), IP = Class.forName("uz.zaveron.kei.Fikr$Post"), TZ = Class.forName("uz.zaveron.kei.Tez"), TI = Class.forName("uz.zaveron.kei.Tez$Ish");
                    StringBuilder z = new StringBuilder(); java.lang.reflect.Field mf = H.getDeclaredField("men"), inm = TI.getDeclaredField("nom"), ia = TI.getDeclaredField("a"); for (java.lang.reflect.Field q : new java.lang.reflect.Field[]{mf, inm, ia}) q.setAccessible(true); Object hm = mf.get(null);
                    java.lang.reflect.Method bj = BQ.getDeclaredMethod("bajar", Context.class, String.class, org.json.JSONObject.class), yz = BQ.getDeclaredMethod("yozildi", String.class), od = BQ.getDeclaredMethod("oldinda"), es = BQ.getDeclaredMethod("eshitdim", String.class), jv = FK.getDeclaredMethod("javob", H, String.class, org.json.JSONArray.class), tp = TZ.getDeclaredMethod("top", Context.class, String.class);
                    for (java.lang.reflect.Method q : new java.lang.reflect.Method[]{bj, yz, od, es, jv, tp}) q.setAccessible(true);
                    p.edit().putString("kalit", "SINOV-soxta-kalit-0123456789").putBoolean("boshqar", true).putString("fikrYol", "gc").remove("tgKalit").remove("tgChat").commit();
                    if (a.equals("1")) {
                        for (String g : new String[]{"Telegramni och", "Jarvis, telegramni ochib ber", "sozlamalarni och", "Settingsga kir", "Telegramda Alining chatini och", "Alining chatini och", "shu videoni telegramga saqla", "Shuni telegramda saqla.", "shuni saqla", "saqla", "Instagramdagi videoni Telegramga saqla", "instagramdan shu reelsni saqla", "ovozni 40 foiz qil", "ovozni pasaytir", "fonarni yoq", "keyingi video", "pastga", "orqaga qayt", "musiqani to'xtat", "BTS Dynamite qo'shig'ini qo'y", "youtubeda lofi hip hop qo'y",
                                "yaxshi musiqa qo'y", "Aliga salom deb yoz", "telegramni ochib Aliga salom yoz", "eshikni och", "telegramni ochma", "telegramni ochaymi?", "shuni tashla", "salom", "Ali nima yozibdi", "bu so'zni saqla", "o'zingni och", "ovozni 400 foiz qil", "Alini tashla"}) {
                            long t0 = System.nanoTime(); Object o = tp.invoke(null, c, g); z.append("\n").append(g).append(" => ").append(o == null ? "MODEL" : inm.get(o) + " " + ia.get(o)).append(" ").append((System.nanoTime() - t0) / 1000000).append("ms"); }
                        yz.invoke(null, "x"); long t0 = System.currentTimeMillis(); Object j = jv.invoke(null, hm, "shu videoni telegramga saqla", new org.json.JSONArray());
                        z.append("\nSAQLA ").append(j).append(" ").append(System.currentTimeMillis() - t0).append(" ms oldinda ").append(od.invoke(null)).append(" ").append(p.getString("amalLog", ""));
                    } else {
                        final int[] n = {0}; final String[] jav = {""}; final StringBuilder kor = new StringBuilder();
                        Object px = java.lang.reflect.Proxy.newProxyInstance(FK.getClassLoader(), new Class[]{IP}, (o, m, g) -> { n[0]++; ((int[]) g[3])[0] = 200; String tn = String.valueOf(g[2]); int ix = tn.lastIndexOf("functionResponse"); if (ix > 0) kor.append(" natija ").append(tn.substring(ix, Math.min(tn.length(), ix + 500))); return n[0] == 1 ? jav[0] : "{\"candidates\":[{\"content\":{\"role\":\"model\",\"parts\":[{\"text\":\"Tugadi.\"}]}}]}"; });
                        java.lang.reflect.Field pf = FK.getDeclaredField("post"); pf.setAccessible(true); pf.set(null, px);
                        String Q = "{\"candidates\":[{\"content\":{\"role\":\"model\",\"parts\":[{\"functionCall\":{\"name\":\"bir_yola\",\"args\":{\"qadamlar\":[%s],\"korsat\":%s,\"javob\":\"%s\"}}}]}}]}";
                        String[][] ish = {{"telegramni och", ""}, {"Alining chatini och", ""}, {"Alida nima yangilik", String.format(Q, "\"och: Telegram\",\"chat: Ali\"", "false", "")}, {"Valiga salom deb yoz", String.format(Q, "\"och: Telegram\",\"chat: Vali\",\"yoz: Salom\",\"yubor\"", "false", "Yubordim.")}, {"displeyni och", String.format(Q, "\"och: Settings\",\"bos: Display\"", "true", "Ochildi.")}, {"yo'q narsani bos", String.format(Q, "\"och: Settings\",\"bos: Qwertyuiop\"", "false", "Bo'ldi.")}};
                        for (String[] x : ish) {
                            c.startActivity(new Intent(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); Thread.sleep(2500);
                            n[0] = 0; jav[0] = x[1]; kor.setLength(0); final boolean[] t = {false};
                            new Thread(() -> { try { for (int k = 0; k < 200 && !t[0]; k++) { Thread.sleep(100); java.lang.reflect.Method ky = BQ.getDeclaredMethod("kutyapti"); ky.setAccessible(true); if ((Boolean) ky.invoke(null)) { kor.append(" [HA so'raldi]"); Thread.sleep(1600); es.invoke(null, "ha"); return; } } } catch (Exception e) { } }).start();
                            long t0 = System.currentTimeMillis(); Object j = jv.invoke(null, hm, x[0], new org.json.JSONArray()); t[0] = true;
                            z.append("\n# ").append(x[0]).append(" => ").append(j).append(" | ").append(System.currentTimeMillis() - t0).append(" ms, modelga ").append(n[0]).append(" marta, oldinda ").append(od.invoke(null)).append(kor);
                        }
                    }
                    r = z.toString(); }
                else if ("zax".equals(nom)) {
                    // zaxira yo'l: ovoz -> matn -> amal; limit eslab qolinishi
                    Class<?> H = Class.forName("uz.zaveron.kei.Hamroh"), FK = Class.forName("uz.zaveron.kei.Fikr"), IP = Class.forName("uz.zaveron.kei.Fikr$Post"), JL = Class.forName("uz.zaveron.kei.Jonli"), BQ = Class.forName("uz.zaveron.kei.Boshqar"), XZ = Class.forName("uz.zaveron.kei.Xizmat");
                    StringBuilder z = new StringBuilder(); java.lang.reflect.Field mf = H.getDeclaredField("men"), pf = FK.getDeclaredField("post"), of = XZ.getDeclaredField("oldingi"), yf = FK.getDeclaredField("yopiq"); for (java.lang.reflect.Field q : new java.lang.reflect.Field[]{mf, pf, of, yf}) q.setAccessible(true); Object hm = mf.get(null);
                    java.lang.reflect.Method es = FK.getDeclaredMethod("eshit", Context.class, byte[].class), yz = H.getDeclaredMethod("yozma", String.class, boolean.class, long.class), lm = JL.getDeclaredMethod("limit", String.class), od = BQ.getDeclaredMethod("oldinda"), us = H.getDeclaredMethod("ustida", Context.class);
                    for (java.lang.reflect.Method q : new java.lang.reflect.Method[]{es, yz, lm, od, us}) q.setAccessible(true);
                    p.edit().putString("kalit", "SINOV-soxta-kalit-0123456789").putBoolean("boshqar", true).putString("fikrYol", "gc").remove("eshitYol").remove("tgKalit").remove("tgChat").commit(); ((java.util.Map<?, ?>) yf.get(null)).clear();
                    final String G = "{\"candidates\":[{\"content\":{\"role\":\"model\",\"parts\":[{\"text\":\"%s\"}]}}]}"; final int[] n = {0}; final String[][] jav = {null}; final StringBuilder kor = new StringBuilder();
                    pf.set(null, java.lang.reflect.Proxy.newProxyInstance(FK.getClassLoader(), new Class[]{IP}, (o, m, g) -> { String x = jav[0][Math.min(n[0]++, jav[0].length - 1)]; ((int[]) g[3])[0] = Integer.parseInt(x.substring(0, 3)); String t = String.valueOf(g[2]);
                        kor.append("\n   ").append(String.valueOf(g[0]).replaceAll(".*v1beta/", "")).append(" ovoz=").append(t.contains("audio/wav")).append(" zaxiraqoida=").append(t.contains("HOZIR OVOZLI SUHBAT")).append(" hajm=").append(t.length()); return x.substring(4); }));
                    byte[] w = new byte[64000];
                    jav[0] = new String[]{"429|{\"error\":{\"message\":\"quota\"}}", "200|" + String.format(G, "Instagramdagi videoni Telegramga saqla.")}; z.append("ESHIT ").append(es.invoke(null, c, w)).append(" yo'l ").append(p.getString("eshitYol", "")).append(kor); kor.setLength(0);
                    n[0] = 0; jav[0] = new String[]{"200|" + String.format(G, "[YOQ]")}; z.append("\nJIM [").append(es.invoke(null, c, w)).append("]");
                    n[0] = 0; ((java.util.Map<?, ?>) yf.get(null)).clear(); jav[0] = new String[]{"429|{}"}; z.append("\nHAMMASI YOPIQ ").append(es.invoke(null, c, w)).append(" ").append(n[0]).append(" marta"); ((java.util.Map<?, ?>) yf.get(null)).clear();
                    z.append("\nLIMIT ").append(lm.invoke(null, "1011 You exceeded your current quota")).append(" ").append(lm.invoke(null, "Internet uzildi")).append(" ustida ").append(us.invoke(null, c));
                    kor.setLength(0); n[0] = 0; jav[0] = new String[]{"200|" + String.format(G, "Ikki karra ikki to'rt.")};
                    for (String g : new String[]{"Ey Kei", "ikki karra ikki nechchi", "shu videoni telegramga saqla"}) {
                        String o0 = String.valueOf(od.invoke(null)), oo = String.valueOf(of.get(null)); long t0 = System.currentTimeMillis(); yz.invoke(hm, g, true, t0); org.json.JSONArray th = new org.json.JSONArray(p.getString("tarix", "[]"));
                        z.append("\n# ").append(g).append(" [").append(o0).append(", oldingi ").append(oo).append("] => ").append(th.length() == 0 ? "" : th.getJSONObject(th.length() - 1).optString("t")).append(" | ").append(p.getString("vaqt", "")).append(" | ").append(System.currentTimeMillis() - t0).append(" ms, model ").append(n[0]).append(", oldinda ").append(od.invoke(null)).append(kor); kor.setLength(0); }
                    z.append("\n").append(p.getString("amalLog", "")).append("\npufakXato ").append(p.getString("pufakXato", ""));
                    r = z.toString(); }
                else if ("yod".equals(nom)) {
                    // yodlash, yengil model poygasi, mikrofondan amalgacha bo'lgan butun yo'l
                    Class<?> H = Class.forName("uz.zaveron.kei.Hamroh"), FK = Class.forName("uz.zaveron.kei.Fikr"), IP = Class.forName("uz.zaveron.kei.Fikr$Post"), BQ = Class.forName("uz.zaveron.kei.Boshqar"), MB = Class.forName("uz.zaveron.kei.Hamroh$Manba"), YD = Class.forName("uz.zaveron.kei.Yod");
                    StringBuilder z = new StringBuilder(); java.lang.reflect.Field mf = H.getDeclaredField("men"), pf = FK.getDeclaredField("post"), yf = FK.getDeclaredField("yopiq"), mbf = H.getDeclaredField("manba"), oa = YD.getDeclaredField("oxirgiAt"); for (java.lang.reflect.Field q : new java.lang.reflect.Field[]{mf, pf, yf, mbf, oa}) q.setAccessible(true); final Object hm = mf.get(null);
                    final java.lang.reflect.Method jv = FK.getDeclaredMethod("javob", H, String.class, org.json.JSONArray.class), od = BQ.getDeclaredMethod("oldinda"), tj = H.getDeclaredMethod("tinglaVaJavob"), ky = BQ.getDeclaredMethod("kutyapti"), es = BQ.getDeclaredMethod("eshitdim", String.class), ut = H.getDeclaredMethod("uzTayyor", String.class);
                    for (java.lang.reflect.Method q : new java.lang.reflect.Method[]{jv, od, tj, ky, es, ut}) q.setAccessible(true);
                    p.edit().putString("kalit", "SINOV-soxta-kalit-0123456789").putBoolean("boshqar", true).putString("fikrYol", "gc").remove("eshitYol").remove("yod").commit(); ((java.util.Map<?, ?>) yf.get(null)).clear();
                    final String M = "{\"candidates\":[{\"content\":{\"role\":\"model\",\"parts\":[{\"text\":\"%s\"}]}}]}", F1 = "{\"candidates\":[{\"content\":{\"role\":\"model\",\"parts\":[{\"functionCall\":{\"name\":\"%s\",\"args\":%s}}]}}]}";
                    final int[] n = {0}; final String[] eshitgan = {""}, brain = {""}; final long[] sekin = {0}; final StringBuilder kor = new StringBuilder();
                    pf.set(null, java.lang.reflect.Proxy.newProxyInstance(FK.getClassLoader(), new Class[]{IP}, (o, m, g) -> { n[0]++; String u = String.valueOf(g[0]), t = String.valueOf(g[2]); ((int[]) g[3])[0] = 200; boolean ov = t.contains("ovoz yozuvini matnga"), lite = u.contains("lite");
                        synchronized (kor) { kor.append(" ").append(u.replaceAll(".*models/|:gen.*", "")).append(ov ? "(eshitish)" : ""); }
                        if (ov) { Thread.sleep(500); return String.format(M, eshitgan[0]); }
                        if (sekin[0] < 0 && u.contains("hydrogen")) { ((int[]) g[3])[0] = 429; return "{\"error\":{\"code\":429,\"message\":\"You exceeded your current quota\",\"details\":[{\"violations\":[{\"quotaId\":\"GenerateRequestsPerDayPerProjectPerModel-FreeTier\"}]}]}}"; }
                        if (sekin[0] > 0 && !lite) Thread.sleep(sekin[0]); else Thread.sleep(300);
                        return t.contains("functionResponse") ? String.format(M, "Bajardim.") : brain[0]; }));
                    String BY = String.format(F1, "bir_yola", "{\"qadamlar\":[\"och: Telegram\",\"chat: Vali\",\"yoz: Salom\",\"yubor\"],\"korsat\":false,\"javob\":\"Yubordim.\"}"), IO = String.format(F1, "ilova_och", "{\"nom\":\"Settings\",\"korsat\":true}"), OQ = String.format(F1, "ilova_och", "{\"nom\":\"Settings\",\"korsat\":false}");
                    String[][] ish = {{"Valiga salom deb yozib yubor", BY, "0"}, {"Valiga salom deb yozib yubor", BY, "0"}, {"displey sozlamasini och", IO, "0"}, {"displey sozlamasini och", IO, "0"}, {"yo'q", String.format(M, "Tushundim."), "0"}, {"displey sozlamasini och", IO, "0"}, {"sozlamalarni ochib o'qib ber", OQ, "0"}, {"sozlamalarni ochib o'qib ber", OQ, "0"}, {"hozir havo qanday", String.format(M, "Ochiq."), "9000"}, {"nega osmon ko'k", String.format(M, "Nur sochiladi."), "0"}, {"nega dengiz sho'r", String.format(M, "Tuz yig'iladi."), "11000"}, {"nega qor oq", String.format(M, "Nur qaytadi."), "-1"}, {"nega muz suzadi", String.format(M, "Yengilroq."), "-1"}};
                    for (String[] x : ish) {
                        c.startActivity(new Intent(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); Thread.sleep(1500);
                        n[0] = 0; brain[0] = x[1]; sekin[0] = Long.parseLong(x[2]); kor.setLength(0); final boolean[] t = {false};
                        if (!x[0].equals("yo'q") && !p.getString("yod", "").contains("displey") || x[0].startsWith("Vali")) oa.set(null, 0L);
                        new Thread(() -> { try { for (int k = 0; k < 200 && !t[0]; k++) { Thread.sleep(50); if ((Boolean) ky.invoke(null)) { kor.append(" [HA so'raldi]"); Thread.sleep(1600); es.invoke(null, "ha"); return; } } } catch (Exception e) { } }).start();
                        long t0 = System.currentTimeMillis(); Object j = jv.invoke(null, hm, x[0], new org.json.JSONArray()); t[0] = true;
                        z.append("\n# ").append(x[0]).append(" => ").append(j).append(" | ").append(System.currentTimeMillis() - t0).append(" ms, model ").append(n[0]).append(kor).append(", oldinda ").append(od.invoke(null)); }
                    z.append("\nYODDA ").append(p.getString("yod", ""));
                    // mikrofon o'rniga: 0.4 s jim, 1.3 s gap, keyin jimlik (haqiqiy vaqtda)
                    for (String g : new String[]{"Telegramni och.", "Bugun kayfiyatim zo'r"}) {
                        c.startActivity(new Intent(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); Thread.sleep(2500);
                        eshitgan[0] = g; brain[0] = String.format(M, "Juda yaxshi. Davom eting."); sekin[0] = 0; n[0] = 0; kor.setLength(0); final int[] k = {0}; final long[] tug = {0, 0, 0}; final java.util.Random rn = new java.util.Random(1);
                        mbf.set(null, java.lang.reflect.Proxy.newProxyInstance(H.getClassLoader(), new Class[]{MB}, (o, m, q) -> { short[] b = (short[]) q[0]; Thread.sleep(30); int kk = k[0]++; boolean gp = kk >= 13 && kk < 56; if (kk == 56) tug[0] = System.currentTimeMillis(); for (int ii = 0; ii < b.length; ii++) b[ii] = (short) (rn.nextGaussian() * (gp ? 3000 : 20)); return b.length; }));
                        Thread th = new Thread(() -> { try { tj.invoke(hm); } catch (Exception e) { kor.append(" XATO ").append(e.getCause()); } tug[2] = System.currentTimeMillis(); }); th.start();
                        for (int w = 0; w < 400 && tug[2] == 0; w++) { Thread.sleep(50); if (tug[1] == 0 && tug[0] > 0 && "org.telegram.messenger".equals(od.invoke(null))) tug[1] = System.currentTimeMillis(); }
                        z.append("\nMIK ").append(g).append(": gap tugashidan Telegramgacha ").append(tug[1] == 0 ? -1 : tug[1] - tug[0]).append(" ms, suhbat yopildi ").append(tug[2] - tug[0]).append(" ms, vaqt [").append(p.getString("vaqt", "")).append("]").append(kor); }
                    mbf.set(null, null);
                    r = z.toString(); }
                else if ("pard".equals(nom)) {
                    // parda ostida ishlash: tez ochish, qaytish, bildirishnomalar, o'zi yopilishi
                    Class<?> H = Class.forName("uz.zaveron.kei.Hamroh"), BQ = Class.forName("uz.zaveron.kei.Boshqar"), AS = Class.forName("uz.zaveron.kei.Asbob"), PR = Class.forName("uz.zaveron.kei.Parda"), QL = Class.forName("uz.zaveron.kei.Quloq"), FK = Class.forName("uz.zaveron.kei.Fikr"), IP = Class.forName("uz.zaveron.kei.Fikr$Post");
                    StringBuilder z = new StringBuilder(); java.lang.reflect.Field mf = H.getDeclaredField("men"); mf.setAccessible(true); Object hm = mf.get(null);
                    java.lang.reflect.Method ab = AS.getDeclaredMethod("bajar", Context.class, String.class, org.json.JSONObject.class), bj = BQ.getDeclaredMethod("bajar", Context.class, String.class, org.json.JSONObject.class), yz = BQ.getDeclaredMethod("yozildi", String.class), od = BQ.getDeclaredMethod("oldinda"), bm = PR.getDeclaredMethod("bormi"), yp = PR.getDeclaredMethod("yop", Context.class, boolean.class), xb = QL.getDeclaredMethod("xabarlar", Context.class), jv = FK.getDeclaredMethod("javob", H, String.class, org.json.JSONArray.class);
                    for (java.lang.reflect.Method q : new java.lang.reflect.Method[]{ab, bj, yz, od, bm, yp, xb, jv}) q.setAccessible(true);
                    p.edit().putString("kalit", "SINOV-soxta-kalit-0123456789").putBoolean("boshqar", true).putString("fikrYol", "gc").commit(); yz.invoke(null, "och");
                    if (a.startsWith("1")) {
                        z.append("\nXABARLAR ").append(xb.invoke(null, c));
                        final String G = "200|{\"candidates\":[{\"content\":{\"role\":\"model\",\"parts\":[%s]}}]}"; final int[] n = {0}; final StringBuilder kor = new StringBuilder();
                        final String[] jav = {String.format(G, "{\"functionCall\":{\"name\":\"ilova_och\",\"args\":{\"nom\":\"Settings\",\"korsat\":false,\"chat\":\"Display\"}},\"thoughtSignature\":\"I1\"}"), String.format(G, "{\"functionCall\":{\"name\":\"ekran_sur\",\"args\":{\"yon\":\"past\"}},\"thoughtSignature\":\"I2\"}"), String.format(G, "{\"text\":\"Tayyor.\"}")};
                        Object px = java.lang.reflect.Proxy.newProxyInstance(FK.getClassLoader(), new Class[]{IP}, (o, m, g) -> { String v = jav[Math.min(n[0]++, 2)]; ((int[]) g[3])[0] = 200; kor.append(" parda=").append(bm.invoke(null)).append(" oldinda=").append(od.invoke(null)); String tn = String.valueOf(g[2]); int ix = tn.lastIndexOf("functionResponse"); if (ix > 0) kor.append(" natija ").append(tn.substring(ix, Math.min(tn.length(), ix + 420))); return v.substring(4); });
                        java.lang.reflect.Field pf = FK.getDeclaredField("post"); pf.setAccessible(true); pf.set(null, px);
                        long t0 = System.currentTimeMillis(); Object j = jv.invoke(null, hm, "displey sozlamasida nima borligini aytib ber", new org.json.JSONArray());
                        z.append("\nJAVOB ").append(j).append(" ").append(System.currentTimeMillis() - t0).append(" ms").append(kor).append("\n oxirida parda=").append(bm.invoke(null)).append(" oldinda=").append(od.invoke(null)).append(" log ").append(p.getString("amalLog", ""));
                    } else {
                        long t0 = System.currentTimeMillis(); String o1 = String.valueOf(ab.invoke(null, c, "ilova_och", new org.json.JSONObject().put("nom", "Settings").put("korsat", false)));
                        z.append("\nochildi ").append(System.currentTimeMillis() - t0).append(" ms parda=").append(bm.invoke(null)).append(" oldinda=").append(od.invoke(null)).append(" ").append(o1.length() > 200 ? o1.substring(0, 200) : o1);
                        if (!a.startsWith("3")) { t0 = System.currentTimeMillis(); String o2 = String.valueOf(bj.invoke(null, c, "ekran_bos", new org.json.JSONObject().put("x", 400).put("y", 500)));
                        z.append("\njoydan ").append(System.currentTimeMillis() - t0).append(" ms ").append(o2.length() > 200 ? o2.substring(0, 200) : o2); }
                    }
                    r = z.toString(); }
                else if ("rux".equals(nom)) {
                    // ruxsat sahifasi ochiq turganda: o'qiydi, lekin "ha"siz bosmaydi
                    Class<?> BQ = Class.forName("uz.zaveron.kei.Boshqar"); StringBuilder z = new StringBuilder();
                    java.lang.reflect.Method bj = BQ.getDeclaredMethod("bajar", Context.class, String.class, org.json.JSONObject.class), yz = BQ.getDeclaredMethod("yozildi", String.class), od = BQ.getDeclaredMethod("oldinda"), bk = BQ.getDeclaredMethod("bekor"); bj.setAccessible(true); yz.setAccessible(true); od.setAccessible(true); bk.setAccessible(true);
                    p.edit().putBoolean("boshqar", true).commit();
                    for (boolean erk : new boolean[]{false, true}) {
                        p.edit().putBoolean("erkin", erk).commit(); yz.invoke(null, "och");
                        String o3 = String.valueOf(bj.invoke(null, c, "ekran_oqi", new org.json.JSONObject()));
                        z.append("\nerkin=").append(erk).append(" ").append(od.invoke(null)).append(" ").append(o3.length() > 700 ? o3.substring(0, 700) : o3);
                        java.util.regex.Matcher mm = java.util.regex.Pattern.compile("(?m)^(\\d+)\\. (?!\\(matn\\))").matcher(o3); int nn = 0; while (mm.find() && nn < 3) { nn++; z.append("\n  bos ").append(mm.group(1)).append(" -> ").append(bj.invoke(null, c, "ekran_bos", new org.json.JSONObject().put("raqam", Integer.parseInt(mm.group(1))))); bk.invoke(null); }
                        z.append("\n  joydan -> ").append(bj.invoke(null, c, "ekran_bos", new org.json.JSONObject().put("x", 300).put("y", 518))); bk.invoke(null);
                    }
                    p.edit().remove("erkin").remove("boshqar").commit(); r = z.toString(); }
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
                    p.edit().putInt("zulTur", 0).putBoolean("zulmat", true).putFloat("tusTez", 9f).commit();
                    { java.lang.reflect.Field mm = H.getDeclaredField("men"); mm.setAccessible(true); Object hq = mm.get(null); java.lang.reflect.Method ut = H.getDeclaredMethod("uzTayyor", String.class); ut.setAccessible(true);
                      for (String q : new String[]{"Ochildi.", "Ochildi.", "Juda yaxshi, davom eting."}) { long t = System.currentTimeMillis(); byte[] o = hq == null ? null : (byte[]) ut.invoke(hq, q); r += "\nTAYYOR " + q + " " + (o == null ? "YO'Q" : o.length / 48 + " ms ovoz") + ", " + (System.currentTimeMillis() - t) + " ms ish"; } }
                    try { java.lang.reflect.Field mm = H.getDeclaredField("men"), ok = H.getDeclaredField("ovozKut"), vo = H.getDeclaredField("vaqtOvoz"), uq = H.getDeclaredField("uzilish"), tx = H.getDeclaredField("toxta"), at = H.getDeclaredField("at"); for (java.lang.reflect.Field q : new java.lang.reflect.Field[]{mm, ok, vo, uq, tx, at}) q.setAccessible(true); final Object hq = mm.get(null); final java.lang.reflect.Method gp = H.getDeclaredMethod("gapir", java.util.List.class), ot = H.getDeclaredMethod("ovozniToxtat"); gp.setAccessible(true); ot.setAccessible(true);
                      java.lang.reflect.Field tn = Class.forName("uz.zaveron.kei.UzMiya").getDeclaredField("TINCH"); tn.setAccessible(true); java.lang.reflect.Method b1 = TU.getDeclaredMethod("boshat"), b2 = U.getDeclaredMethod("boshat"); b1.setAccessible(true); b2.setAccessible(true); p.edit().putString("uzXizmat", "uz").commit();
                      p.edit().remove("xato").commit(); for (int k = -1; k < 4 && hq != null; k++) { try (java.io.FileOutputStream o9 = new java.io.FileOutputStream(new File(c.getExternalFilesDir(null), "zulyol.txt"))) { o9.write((r + "\n" + k + " boshlandi").getBytes()); } if (k <= 0) { tn.set(null, k != -1); b1.invoke(null); b2.invoke(null); tol.invoke(null, c); ha.invoke(null, c, "Salom."); Object y = toc.invoke(null, c, tol.invoke(null, c), "m1"); java.lang.reflect.Method yi = y.getClass().getDeclaredMethod("ishla", byte[].class); yi.setAccessible(true); byte[] o = (byte[]) ha.invoke(null, c, "Bugun havo ochiq, lekin sovuq bo'ladi."); long t1 = System.currentTimeMillis(); yi.invoke(y, (Object) o); r += "\nTUS YOLG'IZ tinch=" + tn.get(null) + " " + o.length / 48 + " ms ovoz, " + (System.currentTimeMillis() - t1) + " ms ish"; } java.util.List<String[]> l = new java.util.ArrayList<>(); l.add(new String[]{"uz", "Yaxshi savol. Osmon ko'k ko'rinadi, chunki havo quyosh nurini sochib yuboradi. Ko'k nur ko'proq sochiladi."}); if (k == 1) { l.add(new String[]{"en", "The sky is blue."}); l.add(new String[]{"uz", "Mana shunaqa."}); } if (k == 3) p.edit().putBoolean("zulmat", false).commit();
                        tx.set(hq, false); long t = System.currentTimeMillis(); ok.set(hq, t); if (k == 2) new Thread(() -> { try { for (int w = 0; w < 600 && ((Long) ok.get(hq)) > 0; w++) Thread.sleep(50); Thread.sleep(300); ot.invoke(hq); } catch (Exception e) { } }).start();
                        gp.invoke(hq, l); r += "\nOQIM " + k + (k < 0 ? " tinch=" + tn.get(null) : k == 1 ? " inglizcha bilan" : k == 2 ? " to'xtatildi" : k == 3 ? " oddiy Kei" : "") + ": birinchi tovush " + vo.get(hq) + " ms, jami " + (System.currentTimeMillis() - t) + " ms, uzilish " + uq.get(hq) + ", at " + at.get(hq) + ", xato " + p.getString("xato", ""); }
                      p.edit().putBoolean("zulmat", true).remove("uzXizmat").commit(); } catch (Exception e) { r += "\nOQIM XATO " + e + " " + e.getCause(); }
                    try (java.io.FileOutputStream o9 = new java.io.FileOutputStream(new File(c.getExternalFilesDir(null), "zulyol.txt"))) { o9.write(r.getBytes()); } r += "\nTUS keyin " + tho.invoke(null, c);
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
