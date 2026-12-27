package uz.zaveron.kei;

import android.Manifest;
import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.webkit.JavascriptInterface;
import android.webkit.JsResult;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.webkit.WebViewAssetLoader;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.util.Locale;

// Kei'ning uyi: butun ekranda o'zi turadi. Sahifa assets ichida (index.html), gaplashish va qolgan hammasi Hamroh xizmatida.
public class MainActivity extends Activity {
    private static final String HOST = "appassets.androidplatform.net";
    private static final int RUX = 32, QAHRAMON = 33;
    static volatile MainActivity faol;
    private WebView web;

    // xizmatdan sahifaga: holat va yangi gaplar
    static void hamrohHodisa(String json) { yubor("window.hodisa&&hodisa(" + json + ")"); }
    // xizmatdan katta Kei'ga: og'iz, holat, kayfiyat
    static void keiJs(String kod) { yubor("window.keiga&&keiga(" + JSONObject.quote(kod) + ")"); }

    // ko'rinish ovozda almashtirilganda sahifa ham almashadi
    static void rejimYangi() { yubor("window.rejim&&rejim()"); }

    private static void yubor(String kod) {
        MainActivity a = faol;
        if (a != null) a.runOnUiThread(() -> a.js(kod));
    }

    private void js(String kod) { if (web != null) web.evaluateJavascript(kod, null); }

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        setVolumeControlStream(AudioManager.STREAM_MUSIC);
        web = new WebView(this);
        SharedPreferences p = getPreferences(MODE_PRIVATE);
        rang(p.getInt("rangT", 0xFFF3E9F7), p.getInt("rangP", 0xFFFDF6F2), p.getBoolean("tun", false));
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);
        s.setTextZoom(100);
        web.addJavascriptInterface(new Kopik(), "Kei");
        web.setWebChromeClient(new WebChromeClient() {         // busiz confirm() oynasi chiqmaydi va "o'chirish" tugmalari ishlamaydi
            private boolean oyna(String m, JsResult r, boolean savol) {
                if (isFinishing()) { r.cancel(); return true; }
                android.app.AlertDialog.Builder b = new android.app.AlertDialog.Builder(MainActivity.this).setMessage(m)
                        .setPositiveButton(savol ? "Ha" : "Yaxshi", (d, w) -> r.confirm()).setOnCancelListener(d -> r.cancel());
                if (savol) b.setNegativeButton("Yo'q", (d, w) -> r.cancel());
                b.show();
                return true;
            }
            @Override public boolean onJsConfirm(WebView v, String u, String m, JsResult r) { return oyna(m, r, true); }
            @Override public boolean onJsAlert(WebView v, String u, String m, JsResult r) { return oyna(m, r, false); }
        });
        final WebViewAssetLoader.AssetsPathHandler as = new WebViewAssetLoader.AssetsPathHandler(this);
        final WebViewAssetLoader ld = new WebViewAssetLoader.Builder().addPathHandler("/assets/", as)
                .addPathHandler("/qahramon/", y -> new WebViewAssetLoader.InternalStoragePathHandler(this, new File(getFilesDir(), "qahramon")).handle(y)).build();
        web.setWebViewClient(new WebViewClient() {
            // xotira yetmay sahifa chizuvchisi o'chirilsa, butun ilova yopilib ketmasin
            @Override public boolean onRenderProcessGone(WebView v, android.webkit.RenderProcessGoneDetail d) { if (!isFinishing() && !isDestroyed()) recreate(); return true; }
            @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) { return ld.shouldInterceptRequest(r.getUrl()); }
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                if (HOST.equals(r.getUrl().getHost())) return false;
                och(r.getUrl());
                return true;
            }
        });
        setContentView(web);
        web.loadUrl("https://" + HOST + "/assets/index.html");
    }

    private void och(Uri u) { try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (Exception e) { } }

    private void rang(int yuqori, int past, boolean tun) {
        android.view.Window w = getWindow();
        w.setStatusBarColor(yuqori);
        w.setNavigationBarColor(past);
        w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(past));
        web.setBackgroundColor(past);
        android.view.View d = w.getDecorView();
        int f = d.getSystemUiVisibility(), och = android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | (Build.VERSION.SDK_INT >= 27 ? android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR : 0);
        d.setSystemUiVisibility(tun ? f & ~och : f | och);
    }

    @Override
    protected void onResume() {
        super.onResume();
        Tus.yukla(this, false);
        faol = this;
        if (Hamroh.sp(this).getBoolean("yoniq", false)) Hamroh.boshla(this);     // oldinda turganda mikrofon huquqi bilan qayta ulanadi
        Hamroh.sahifa(true);
        web.onResume();
        js("window.qaytdi&&qaytdi()");
    }

    @Override
    protected void onPause() {
        super.onPause();
        Hamroh.sahifa(false);
        web.onPause();
    }

    @Override
    protected void onDestroy() {
        if (faol == this) faol = null;
        web.destroy();
        super.onDestroy();
    }

    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); setIntent(i); }

    @Override public void onBackPressed() { web.evaluateJavascript("window.orqaga?orqaga():0", v -> { if (!"1".equals(v)) moveTaskToBack(true); }); }

    @Override
    public void onRequestPermissionsResult(int kod, String[] p, int[] n) {
        if (Hamroh.sp(this).getBoolean("yoniq", false)) Hamroh.boshla(this);
        js("window.qaytdi&&qaytdi()");
    }

    @Override
    protected void onActivityResult(int kod, int natija, Intent d) {
        super.onActivityResult(kod, natija, d);
        if (kod != QAHRAMON || natija != RESULT_OK || d == null || d.getData() == null) return;
        final Uri u = d.getData();
        js("ayt('Qahramon ochilyapti...')");
        new Thread(() -> {
            String x = Qahramon.ornat(this, u);
            runOnUiThread(() -> js("window.qahramonKeldi&&qahramonKeldi(" + JSONObject.quote(x) + ")"));
        }).start();
    }

    private static boolean xiaomi() { return Build.MANUFACTURER.toLowerCase(Locale.ROOT).matches("xiaomi|redmi|poco"); }
    private boolean bor(String ruxsat) { return checkSelfPermission(ruxsat) == PackageManager.PERMISSION_GRANTED; }

    // telefon sozlamalarining kerakli oynasini ochadi
    private void ruxsatOch(String k) {
        String pkg = getPackageName();
        Uri meni = Uri.parse("package:" + pkg);
        try {
            switch (k) {
                case "mik": case "bildirish": {
                    String r = "mik".equals(k) ? Manifest.permission.RECORD_AUDIO : Manifest.permission.POST_NOTIFICATIONS;
                    SharedPreferences p = getPreferences(MODE_PRIVATE);
                    // ikki marta rad etilgan bo'lsa, Android boshqa so'ramaydi: ilova sahifasi ochiladi
                    if (p.getInt("s_" + k, 0) >= 2 && !shouldShowRequestPermissionRationale(r)) break;
                    p.edit().putInt("s_" + k, p.getInt("s_" + k, 0) + 1).apply();
                    requestPermissions(new String[]{r}, RUX);
                    return;
                }
                case "ustga": startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, meni)); return;
                case "xizmat": case "qayta": startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)); return;
                case "quloq":
                    try {
                        if (Build.VERSION.SDK_INT < 30) throw new Exception();
                        startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS).putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, new ComponentName(this, Quloq.class).flattenToString()));
                    } catch (Exception e) { startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)); }
                    return;
                case "batareya":
                    try { startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, meni)); }
                    catch (Exception e) { startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)); }
                    return;
                case "avto": startActivity(new Intent().setComponent(new ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"))); return;
                case "fonda": startActivity(new Intent("miui.intent.action.APP_PERM_EDITOR").setClassName("com.miui.securitycenter", "com.miui.permcenter.permissions.PermissionsEditorActivity").putExtra("extra_pkgname", pkg)); return;
                case "fayl":
                    if (Build.VERSION.SDK_INT >= 30) { startActivity(new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, meni)); return; }
            }
        } catch (Exception e) { }
        try { startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, meni)); } catch (Exception e) { }
    }

    // sahifadan chaqiriladi: Kei.holat(), Kei.gapir() ...
    private class Kopik {
        private final Context c = MainActivity.this;
        private SharedPreferences p() { return Hamroh.sp(c); }

        @JavascriptInterface
        public String holat() {
            try {
                SharedPreferences p = p();
                Hamroh h = Hamroh.men;
                Boolean fonda = Asbob.fondaOchish(c);
                JSONObject r = new JSONObject()        // telefon ruxsatlari
                        .put("mik", bor(Manifest.permission.RECORD_AUDIO))
                        .put("bildirish", Build.VERSION.SDK_INT < 33 || bor(Manifest.permission.POST_NOTIFICATIONS))
                        .put("ustga", Hamroh.ustida(c)).put("xizmat", Xizmat.men != null || Xizmat.yoqilgan(c)).put("quloq", Quloq.ruxsatBor(c))
                        .put("batareya", ((android.os.PowerManager) getSystemService(POWER_SERVICE)).isIgnoringBatteryOptimizations(getPackageName()))
                        .put("fonda", fonda == null || fonda);
                return new JSONObject().put("yoniq", p.getBoolean("yoniq", false)).put("holat", h == null ? 0 : h.holat).put("kalit", !p.getString("kalit", "").isEmpty())
                        .put("ism", Hamroh.ism(c)).put("rux", r).put("xiaomi", xiaomi()).put("sdk", Build.VERSION.SDK_INT)
                        .put("imkon", Imkon.royxat(c)).put("xarakter", p.getString("xarakter", "shox")).put("ozTez", p.getInt("ozTez", 25))
                        .put("heySez", p.getInt("heySez", 1)).put("heyDoim", p.getBoolean("heyDoim", false)).put("heyXato", p.getString("heyXato", ""))
                        .put("uzXizmat", p.getString("uzXizmat", "")).put("uzTez", p.getFloat("uzTez", 0)).put("jonliOvoz", Hamroh.jonliOvoz(c)).put("vaqt", p.getString("vaqt", ""))
                        .put("modelYol", p.getString("modelYol", "")).put("poz", p.getString("poz", "")).put("uyPoz", p.getString("uyPoz", "")).put("qahramonXato", p.getString("qahramonXato", ""))
                        .put("anime", Anime.yoniq).put("animeDaq", Anime.daqiqa()).put("ekranHolat", Ekran.holat())
                        .put("tarix", Hamroh.Aql.tarix(c)).put("xotira", Hamroh.Aql.xotira(c)).put("kundalik", Hamroh.Aql.kundalik(c))
                        .put("eslatmalar", Asbob.royxat(c, "eslatmalar")).put("sozlar", Asbob.royxat(c, "keiSoz")).put("xatolar", Asbob.royxat(c, "keiXato")).put("amallar", Asbob.royxat(c, "amalLog"))
                        .put("xato", p.getString("xato", "")).put("jonliXato", p.getString("jonliXato", "")).put("asbobXato", p.getString("asbobXato", ""))
                        .put("saqlangan", Telegram.royxat(c)).put("tg", Telegram.ulangan(c)).put("zulmat", Hamroh.zulmat(c)).put("zulTur", p.getInt("zulTur", 0)).put("fikr", p.getInt("fikrJ", 0)).put("fikrBor", p.getString("jonliModelZ", "").isEmpty() || Jonli.FIKR.equals(p.getString("jonliModelZ", ""))).put("kochdi", p.getBoolean("kochdi", false)).put("tanishdi", p.getBoolean("tanishdi", false)).toString();
            } catch (Exception e) { return "{}"; }
        }

        // ---------- birinchi ochilish ----------
        @JavascriptInterface public String kochishHolat() { return Kochish.holat(c); }
        @JavascriptInterface public String kochishFoiz() { return Kochish.jarayon; }
        @JavascriptInterface
        public void kochir() {
            new Thread(() -> {
                String x = Kochish.kochir(c);
                if (x.isEmpty()) runOnUiThread(() -> yoq(true));
                runOnUiThread(() -> js("window.kochdi&&kochdi(" + JSONObject.quote(x) + ")"));
            }).start();
        }
        @JavascriptInterface public void tanishdi() { p().edit().putBoolean("tanishdi", true).apply(); }
        @JavascriptInterface public void kalit(String k) { p().edit().putString("kalit", k == null ? "" : k.trim()).putString("model", "").putInt("jonliShakl", -1).putLong("jonliLimit", 0).putInt("jonliShaklZ", -1).putString("jonliModelZ", "").apply(); }
        // Telegramga saqlash: kalit sahifaga hech qachon qaytarilmaydi
        @JavascriptInterface public void tgUla(String k) { Telegram.ulash(c.getApplicationContext(), k); }
        @JavascriptInterface public void tgUz() { Telegram.uzish(c); }
        @JavascriptInterface public void tgBotFather() { runOnUiThread(() -> Telegram.ochTg(c, "resolve?domain=BotFather")); }
        @JavascriptInterface public void tgOch() { runOnUiThread(() -> Telegram.ochTg(c, "resolve?domain=" + p().getString("tgNom", ""))); }
        @JavascriptInterface public String tgHolat() { return Telegram.holat; }
        @JavascriptInterface
        public void havola(int i) {
            JSONObject x = Telegram.royxat(c).optJSONObject(i);
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("https?://\\S+").matcher(x == null ? "" : x.optString("t"));
            if (m.find()) { final String u = m.group(); runOnUiThread(() -> { try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(u))); } catch (Exception e) { } }); }
        }
        @JavascriptInterface public void ruxsat(String k) { runOnUiThread(() -> ruxsatOch(k)); }
        @JavascriptInterface public void ilovaSahifa() { runOnUiThread(() -> ruxsatOch("")); }
        @JavascriptInterface
        public void yoq(boolean on) {
            p().edit().putBoolean("yoniq", on).commit();
            if (on) runOnUiThread(() -> { Hamroh.boshla(c); Hamroh.sahifa(true); }); else stopService(new Intent(c, Hamroh.class));
        }

        // ---------- suhbat ----------
        @JavascriptInterface public void gapir() { Hamroh.buyruq(c, "gapir", null); }
        @JavascriptInterface public void yoz(String m) { Hamroh.buyruq(c, "yoz", m); }
        @JavascriptInterface public void jim() { Hamroh h = Hamroh.men; if (h != null) h.ovozniToxtat(); }
        @JavascriptInterface public void ingliz() { Hamroh.buyruq(c, "ingliz", null); }
        @JavascriptInterface
        public void anime(String amal) {
            if ("boshla".equals(amal)) Anime.boshla();
            else if ("bekor".equals(amal)) Anime.bekor();
            else if ("tugat".equals(amal)) Hamroh.buyruq(c, "anime", null);
        }

        // ---------- sozlama ----------
        @JavascriptInterface public void imkon(String k, boolean on) { Imkon.qoy(c, k, on); }
        @JavascriptInterface
        public void sozla(String k, String v) {
            SharedPreferences.Editor e = p().edit();
            switch (k) {
                case "ism": case "xarakter": case "uzXizmat": case "jonliOvoz": case "uyPoz": e.putString(k, v); break;
                case "poz": e.putString(k, v).commit(); { Hamroh h = Hamroh.men; if (h != null) h.pozYangila(); } return;
                case "ozTez": case "heySez": case "ovozimQat": case "zulTur": e.putInt(k, Integer.parseInt(v)); break;
                case "fikr": e.putInt("fikrJ", Integer.parseInt(v)); break;
                case "heyDoim": e.putBoolean(k, "1".equals(v)); break;
                case "zulmat": Imkon.zulmatQoy(c, "1".equals(v)); return;
                default: return;
            }
            e.commit();
        }
        @JavascriptInterface public String heyHolat() { return "{\"on\":" + Chaqiruv.eshityapti + ",\"ball\":" + Math.round(Chaqiruv.ballOl() * 100) + "}"; }
        @JavascriptInterface public String iz() { return Iz.royxat(c); }
        @JavascriptInterface public void izTozala() { Iz.tozala(c); }
        // Kei nimani ko'rishini ko'rsatadi: kichik rasm (data URL) yoki "xato: ..."
        @JavascriptInterface
        public String ekranSinov() {
            byte[] b = Ekran.ol(700, 70);
            return b == null ? "xato: " + Ekran.oxirgiXato : "data:image/jpeg;base64," + android.util.Base64.encodeToString(b, android.util.Base64.NO_WRAP);
        }

        // ---------- ovoz ----------
        @JavascriptInterface public String ovozimHolat() { return Ovozim.holat(c); }
        @JavascriptInterface public void ovozimYoz(boolean sinov) { Ovozim.yoz(c, sinov, null); }
        @JavascriptInterface public void ovozimBekor() { Ovozim.bekor(); }
        @JavascriptInterface public void ovozimOchir() { Ovozim.ochir(c); }
        @JavascriptInterface public String uzOvozHolat() { return UzOvoz.holat(c); }
        @JavascriptInterface public String tusHolat() { return Tus.holat(c); }
        @JavascriptInterface public void tusYukla() { Tus.yukla(c, true); }
        @JavascriptInterface public void uzOvozYukla() { UzOvoz.yukla(c); }
        @JavascriptInterface
        public void ovozSinov(String tur, String ovoz) {
            new Thread(() -> {
                AudioTrack t = null;
                try {
                    final AudioTrack a = t = new AudioTrack(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANT).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build(),
                            new AudioFormat.Builder().setSampleRate(24000).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build(),
                            48000, AudioTrack.MODE_STREAM, AudioManager.AUDIO_SESSION_ID_GENERATE);
                    a.play();
                    final long[] jami = {0};
                    final long bosh = System.currentTimeMillis();
                    final boolean zul = Hamroh.zulmat(c);
                    final Fon fon = zul ? Fon.ol(c) : null;
                    final String gap = zul ? "Xayrli kech, boss. Hamma tizim barqaror ishlayapti. Bitta dars qoldi. Hozir ochaymi?" : "Voy, Gojo, keldingmi? Haha, men seni kutib o'tirgandim! Qani, bugun ishda nimalar bo'ldi, gapirib ber.";
                    GeminiOvoz.Oqim o = q -> { byte[] b = fon == null ? q : fon.ishla(q); jami[0] += b.length; a.write(b, 0, b.length); return true; };
                    boolean uz = "uz".equals(tur), ok = uz ? UzOvoz.ayt(c, gap, o) : GeminiOvoz.ayt(c, gap, ovoz, o);
                    if (uz) UzOvoz.keyinBoshat();
                    if (zul) Tus.keyinBoshat();
                    if (!ok) { String x = uz ? UzOvoz.oxirgiXato : GeminiOvoz.oxirgiXato; runOnUiThread(() -> js("ayt(" + JSONObject.quote(x.isEmpty() ? "Ovoz kelmadi" : x) + ")")); return; }
                    if (fon != null) { byte[] b = fon.tugat(); jami[0] += b.length; a.write(b, 0, b.length); }
                    a.stop();     // qolgan ovozni oxirigacha chaladi
                    while (a.getPlaybackHeadPosition() < jami[0] / 2 && System.currentTimeMillis() - bosh < 40000) Thread.sleep(100);
                } catch (Exception e) { }
                finally { if (t != null) try { t.release(); } catch (Exception e) { } }
            }).start();
        }

        // ---------- qahramon ----------
        // "tanla" = telefonning fayl menejeri (Xiaomi'da ruxsat muammosi yo'q), "tanla2" = Android hujjat oynasi, "kei" = asliga qaytish
        @JavascriptInterface
        public void qahramon(String k) {
            runOnUiThread(() -> {
                if ("kei".equals(k)) {
                    p().edit().remove("modelYol").remove("poz").remove("uyPoz").putString("qahramonXato", "").putBoolean("kei", true).commit();
                    Hamroh h = Hamroh.men;
                    if (h != null) h.pufakQayta();
                    js("window.qahramonKeldi&&qahramonKeldi('')");
                    return;
                }
                boolean hujjat = "tanla2".equals(k);
                try {
                    Intent i = new Intent(hujjat ? Intent.ACTION_OPEN_DOCUMENT : Intent.ACTION_GET_CONTENT).addCategory(Intent.CATEGORY_OPENABLE).setType(hujjat ? "*/*" : "application/zip");
                    if (hujjat) i.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"application/zip", "application/x-zip-compressed", "application/octet-stream"});
                    startActivityForResult(hujjat ? i : Intent.createChooser(i, "Zip faylni tanla"), QAHRAMON);
                } catch (Exception e) {
                    try { startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), QAHRAMON); }
                    catch (Exception e2) { js("ayt('Fayl tanlash oynasi ochilmadi')"); }
                }
            });
        }

        // ---------- xotira ----------
        @JavascriptInterface
        public void unut(int i) {
            JSONArray x = Hamroh.Aql.xotira(c), o = new JSONArray();
            for (int k = 0; k < x.length(); k++) if (k != i) o.put(x.optString(k));
            p().edit().putString("xotira", o.toString()).commit();
        }
        @JavascriptInterface public void ochir(String tur, int i) { if ("eslatmalar".equals(tur) || "keiSoz".equals(tur) || "keiXato".equals(tur)) Asbob.ochir(c, tur, i); }
        @JavascriptInterface public void tarixTozala() { p().edit().putString("tarix", "[]").putString("kundalik", "[]").commit(); }

        // ---------- mayda ----------
        @JavascriptInterface public void nusxa(String m) { runOnUiThread(() -> { try { ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Kei", m)); } catch (Exception e) { } }); }
        @JavascriptInterface public void och(String u) { if (u != null && u.startsWith("https://")) runOnUiThread(() -> MainActivity.this.och(Uri.parse(u))); }
        @JavascriptInterface
        public String kirish() {
            Intent i = getIntent();
            String s = i == null ? null : i.getStringExtra("imkon");
            if (s != null) i.removeExtra("imkon");
            return s == null ? "" : s;
        }
        @JavascriptInterface
        public void ranglar(String yuqori, String past, boolean tun) {
            try {
                final int y = android.graphics.Color.parseColor(yuqori), q = android.graphics.Color.parseColor(past);
                getPreferences(MODE_PRIVATE).edit().putInt("rangT", y).putInt("rangP", q).putBoolean("tun", tun).apply();
                runOnUiThread(() -> rang(y, q, tun));
            } catch (Exception e) { }
        }
    }
}
