package uz.zaveron.yodla;

import android.Manifest;
import android.app.Activity;
import android.app.DownloadManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.speech.tts.Voice;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.webkit.WebViewAssetLoader;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Locale;

// Yodla: ilova ichidagi (assets) veb-sahifani internetsiz ochadi; gapirish mashqi uchun telefonning ovoz tanish xizmati
public class MainActivity extends Activity {
    private static final String HOST = "appassets.androidplatform.net";
    private static final int MIK = 7;
    private static final int JOY = 31;
    private static final int REX_MIK = 32;
    private static final int QAHRAMON = 33;
    static volatile MainActivity faol;

    // Rex xizmatidan ilovaga: holat va yangi javoblar (sahifa ochiq bo'lsa yangilanadi)
    static void hamrohHodisa(String json) {
        MainActivity a = faol;
        if (a == null || a.web == null) return;
        a.runOnUiThread(() -> a.js("window.hamrohHodisa&&window.hamrohHodisa(" + json + ")"));
    }
    // orqaga tugmasi: ochiq mashqdan chiqish, boshqa bo'limdan So'zlarga qaytish, keyin ilovadan chiqish
    private static final String ORQAGA = "(function(){var q=document.getElementById('quit');if(q){q.click();return 1}"
            + "var t=document.querySelector('.tab.on'),f=document.querySelector('.tab');if(t&&f&&t!==f){f.click();return 1}return 0})()";
    private WebView web;
    private SpeechRecognizer sr;
    private String kutilganTil = null;
    private boolean eshityapti = false;
    // AI suhbatdosh: model fayli, yuklab olish va telefon ovozi (AI javoblari oldindan yozilmagan)
    // ikki miya: e2b tez va yengil, e4b aqlliroq (kattaroq)
    private static String modelNomi(String k) { return "e4b".equals(k) ? "gemma-4-E4B-it.litertlm" : "gemma-4-E2B-it.litertlm"; }
    private static String modelUrl(String k) {
        String n = "e4b".equals(k) ? "E4B" : "E2B";
        return "https://huggingface.co/litert-community/gemma-4-" + n + "-it-litert-lm/resolve/main/gemma-4-" + n + "-it.litertlm";
    }
    private String tanlanganModel() { return getPreferences(MODE_PRIVATE).getString("model", "e2b"); }
    private Miya miya;
    private TextToSpeech tts;
    private boolean ttsTayyor = false;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        setVolumeControlStream(AudioManager.STREAM_MUSIC);
        final WebViewAssetLoader loader = new WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this))
                .build();
        web = new WebView(this);
        android.content.SharedPreferences mp = getPreferences(MODE_PRIVATE);
        if (mp.contains("rangT")) rangQoy(mp.getInt("rangT", 0), mp.getInt("rangP", 0), mp.getBoolean("tun", false));
        else tungiRang(mp.getBoolean("tun", false));
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setAllowFileAccess(false);
        web.addJavascriptInterface(new Kopik(), "YodlaNative");
        web.setWebChromeClient(new android.webkit.WebChromeClient() {         // busiz confirm() oynasi chiqmaydi va "o'chirish" tugmalari ishlamaydi
            private boolean oyna(String m, android.webkit.JsResult r, boolean savol) {
                if (isFinishing()) { r.cancel(); return true; }
                android.app.AlertDialog.Builder b = new android.app.AlertDialog.Builder(MainActivity.this).setMessage(m)
                        .setPositiveButton(savol ? "Ha" : "Yaxshi", (d, w) -> r.confirm()).setOnCancelListener(d -> r.cancel());
                if (savol) b.setNegativeButton("Yo'q", (d, w) -> r.cancel());
                b.show(); return true;
            }
            @Override public boolean onJsConfirm(WebView v, String u, String m, android.webkit.JsResult r) { return oyna(m, r, true); }
            @Override public boolean onJsAlert(WebView v, String u, String m, android.webkit.JsResult r) { return oyna(m, r, false); }
        });
        web.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                return loader.shouldInterceptRequest(r.getUrl());
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl();
                if (HOST.equals(u.getHost())) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (Exception e) { }
                return true;
            }
        });
        setContentView(web);
        if (saved == null || web.restoreState(saved) == null) web.loadUrl("https://" + HOST + "/assets/index.html");
        if (getIntent() != null && getIntent().getBooleanExtra("qulfSinov", false)) Qulf.sinov(this);
        if (getIntent() != null && getIntent().getBooleanExtra("rexSinov", false)) Hamroh.buyruq(this, "sinov", null);
        Qulf.qaytaYoq(this);
    }

    // qulf paytida Yodla oxirgi ilovalar ro'yxatida ko'rinmaydi: uni u yerdan surib o'chirib, qulfni o'ldirib bo'lmaydi
    private void recentsdanYashir() {
        try {
            boolean b = !Qulf.hisobla(this, false).rejim.isEmpty();
            for (android.app.ActivityManager.AppTask t : ((android.app.ActivityManager) getSystemService(ACTIVITY_SERVICE)).getAppTasks()) t.setExcludeFromRecents(b);
        } catch (Exception e) { }
    }

    // kunduzgi / tungi mavzu: holat va pastki panel ranglari, ikonkalar rangi
    private void tungiRang(boolean tun) {
        rangQoy(tun ? 0xFF053B36 : 0xFFE4F6F3, tun ? 0xFF021614 : 0xFFF8FAFC, tun);
    }

    // dizayn ranglari: yuqori (holat paneli) va past (pastki panel); tun = ikonkalar oq
    private void rangQoy(int yuqori, int past, boolean tun) {
        android.view.Window w = getWindow();
        w.setStatusBarColor(yuqori);
        w.setNavigationBarColor(past);
        w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(past));
        if (web != null) web.setBackgroundColor(past);
        android.view.View d = w.getDecorView();
        int f = d.getSystemUiVisibility();
        int och = android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        d.setSystemUiVisibility(tun ? (f & ~och) : (f | och));
    }

    // JavaScript'dan chaqiriladi: YodlaNative.tingla("en-US"), YodlaNative.toxtat()
    private class Kopik {
        @JavascriptInterface
        public void mavzu(final boolean tun) {
            getPreferences(MODE_PRIVATE).edit().putBoolean("tun", tun).apply();
            runOnUiThread(() -> tungiRang(tun));
        }

        @JavascriptInterface
        public void ranglar(final String yuqori, final String past, final boolean tun) {
            try {
                final int y = android.graphics.Color.parseColor(yuqori), p = android.graphics.Color.parseColor(past);
                getPreferences(MODE_PRIVATE).edit().putInt("rangT", y).putInt("rangP", p).putBoolean("tun", tun).apply();
                runOnUiThread(() -> rangQoy(y, p, tun));
            } catch (Exception e) { }
        }

        @JavascriptInterface
        public void tingla(final String til) { runOnUiThread(() -> { jim = false; eshit(til); }); }
        // ovozli javob rejimi: tinglash boshlanishi va tugashidagi "dit" tovushi eshitilmaydi
        // qo'ng'iroq paytida ekran o'chib qolmasin
        @JavascriptInterface
        public void ekranYoniq(final boolean yoq) { runOnUiThread(() -> { if (yoq) getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); else getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); }); }
        @JavascriptInterface
        public void tinglaJim(final String til) { runOnUiThread(() -> { jim = true; eshit(til); }); }

        @JavascriptInterface
        public void toxtat() { runOnUiThread(() -> { eshityapti = false; Jonli.tanishBand = 0; if (sr != null) sr.cancel(); ovozYop(false); }); }

        // --- AI suhbatdosh ---
        @JavascriptInterface
        public String aiHolat() { return modelHolati(); }

        @JavascriptInterface
        public void aiYukla() { runOnUiThread(() -> modelniYukla()); }

        // miyani almashtirish: keyingi suhbat yangi model bilan ochiladi
        @JavascriptInterface
        public void aiTanla(String k) {
            getPreferences(MODE_PRIVATE).edit().putString("model", "e4b".equals(k) ? "e4b" : "e2b").apply();
            if (miya != null) { miya.yop(); miya = null; }
        }

        @JavascriptInterface
        public void aiBoshla(String tizim) {
            File f = modelFayli();
            if (!f.exists()) { aiXabar("{\"t\":\"xato\",\"s\":\"model yo'q\"}"); return; }
            if (miya == null) miya = new Miya(getCacheDir().getAbsolutePath(), getPreferences(MODE_PRIVATE), j -> aiXabar(j));
            miya.boshla(f.getAbsolutePath(), tizim);
        }

        @JavascriptInterface
        public void aiYoz(String matn) { if (miya != null) miya.yoz(matn); }

        @JavascriptInterface
        public void aiTarjima(String id, String matn) {
            // internet bo'lsa Google Tarjimon (aniqroq), bo'lmasa telefondagi miya
            new Thread(() -> {
                String g = googleTarjima(matn);
                if (g != null && !g.isEmpty()) {
                    try { aiXabar(new JSONObject().put("t", "tarjima").put("id", id).put("s", g).put("manba", "google").toString()); } catch (Exception e) { }
                } else if (miya != null) miya.tarjima(id, matn);
                else aiXabar("{\"t\":\"tarjima\",\"id\":" + JSONObject.quote(id) + ",\"xato\":\"miya yo'q\"}");
            }).start();
        }

        @JavascriptInterface
        public void gapir(String matn, float tezlik) { runOnUiThread(() -> ovozChiqar(matn, tezlik)); }

        // tashqi havola (YouTube va h.k.) telefonning o'z ilovasida ochiladi
        @JavascriptInterface
        public void och(String url) { runOnUiThread(() -> { try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); } catch (Exception e) { } }); }

        // tinglash sanog'i: faqat telefonda ovoz chiqayotgan vaqt (video pauzada bo'lsa sanalmaydi)
        @JavascriptInterface
        public void tinglashBoshla() {
            runOnUiThread(() -> {
                SharedPreferences tp = Tinglov.prefs(MainActivity.this);
                tp.edit().putLong("sek", 0).putLong("q0", tp.getLong("jami", 0)).apply();
                Intent i = new Intent(MainActivity.this, Tinglov.class);
                try { if (Build.VERSION.SDK_INT >= 26) startForegroundService(i); else startService(i); } catch (Exception e) { }
            });
        }

        // bildirishnoma ruxsati (sanoq bildirishnomada ko'rinishi uchun), bir marta so'raladi
        @JavascriptInterface
        public void bildirishRuxsat() {
            runOnUiThread(() -> {
                if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
                    requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 8);
            });
        }

        @JavascriptInterface
        public long tinglashSek() { return Tinglov.prefs(MainActivity.this).getLong("sek", 0); }

        // Quloq: telefonda nima o'ynayotganini bilib, faqat inglizchasini sanaydi
        @JavascriptInterface
        public String quloqHolat() { return Quloq.holat(MainActivity.this); }

        @JavascriptInterface
        public void quloqBelgila(String nom, boolean en) { Quloq.belgila(MainActivity.this, nom, en); }

        @JavascriptInterface
        public void quloqTanish(String royxat) { Tinglov.prefs(MainActivity.this).edit().putString("tanish", royxat.toLowerCase(Locale.ROOT)).apply(); }

        @JavascriptInterface
        public void quloqRuxsat() {
            runOnUiThread(() -> {
                try {
                    Intent i = Build.VERSION.SDK_INT >= 30
                            ? new Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS).putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, new ComponentName(MainActivity.this, Quloq.class).flattenToString())
                            : new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS);
                    startActivity(i);
                } catch (Exception e) {
                    try { startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)); } catch (Exception e2) { }
                }
            });
        }

        // Android 13+: yuklab o'rnatilgan ilovada "cheklangan sozlama"ni ochish uchun ilova sahifasi
        @JavascriptInterface
        public void ilovaSozlama() {
            runOnUiThread(() -> { try { startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))); } catch (Exception e) { } });
        }

        @JavascriptInterface
        public long tinglashTugat() {
            stopService(new Intent(MainActivity.this, Tinglov.class));
            return Tinglov.prefs(MainActivity.this).getLong("sek", 0);
        }

        @JavascriptInterface
        public void gapirToxtat() { runOnUiThread(() -> { if (tts != null) tts.stop(); }); }

        // uzun javob: "Tugatdim" bosilganda telefon shu paytgacha eshitganini qaytaradi
        @JavascriptInterface
        public void yakunla() { runOnUiThread(() -> { if (sr != null && eshityapti) sr.stopListening(); }); }

        @JavascriptInterface
        public void nusxa(String matn) {
            runOnUiThread(() -> {
                try { ((ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Yodla", matn)); } catch (Exception e) { }
            });
        }

        // --- Ustoz: jadval bo'yicha eslatmalar ---
        @JavascriptInterface
        public void ustozJadval(String json) { Ustoz.saqla(MainActivity.this, json); }

        @JavascriptInterface
        public void ustozTugadi(String kalit) { Ustoz.tugadi(MainActivity.this, kalit); }

        @JavascriptInterface
        public String ustozHolat() { return Ustoz.holat(MainActivity.this); }

        @JavascriptInterface
        public void ustozSinov() { Ustoz.sinov(MainActivity.this); }

        @JavascriptInterface
        public void ustozRuxsat(String k) { runOnUiThread(() -> ruxsatOch(k)); }

        // --- Rex (hamroh) ---
        @JavascriptInterface
        public String hamrohHolat() {
            try {
                android.content.SharedPreferences p = Hamroh.sp(MainActivity.this);
                org.json.JSONObject o = new org.json.JSONObject();
                o.put("yoniq", p.getBoolean("yoniq", false)).put("ishlayapti", Hamroh.men != null).put("kalit", !p.getString("kalit", "").isEmpty())
                        .put("ism", Hamroh.ism(MainActivity.this)).put("ovozUz", p.getString("ovozUz", Hamroh.qiz(MainActivity.this) ? "uz-UZ-MadinaNeural" : "uz-UZ-SardorNeural"))
                        .put("jonli", p.getBoolean("jonli", true)).put("jonliOvoz", Hamroh.jonliOvoz(MainActivity.this)).put("jonliModel", p.getString("jonliModel", "")).put("jonliTanlov", p.getString("jonliTanlov", ""))
                        .put("uzXizmat", p.getString("uzXizmat", "")).put("ovozMs", p.getInt("ovozMs", 0)).put("vaqt", p.getString("vaqt", "")).put("ekran", p.getBoolean("ekran", false)).put("ekranXotira", p.getBoolean("ekranXotira", false)).put("oyin", p.getBoolean("oyin", false)).put("xarakter", p.getString("xarakter", "shox")).put("heyKei", p.getBoolean("heyKei", false)).put("heyDoim", p.getBoolean("heyDoim", false)).put("heySez", p.getInt("heySez", 1)).put("heySoni", p.getInt("heySoni", 0)).put("heyXato", p.getString("heyXato", "")).put("sozlar", Asbob.royxat(MainActivity.this, "keiSoz")).put("xatolar", Asbob.royxat(MainActivity.this, "keiXato")).put("eslatmalar", Asbob.royxat(MainActivity.this, "eslatmalar")).put("ekranHolat", Ekran.holat()).put("boshqar", p.getBoolean("boshqar", false)).put("boshqarHolat", Qulf.men == null ? "xizmat" : Boshqar.imoBor(Qulf.men) ? "" : "qayta").put("fonda", !Boolean.FALSE.equals(Asbob.fondaOchish(MainActivity.this))).put("asbobXato", p.getString("asbobXato", "")).put("amallar", Asbob.royxat(MainActivity.this, "amalLog")).put("animeBor", true).put("spike", Oyinchi.oyinPaket(MainActivity.this) != null).put("spikeOn", Oyinchi.men != null).put("spikeRejim", Oyinchi.rejim).put("spikeHisobot", Oyinchi.hisobot).put("anime", Anime.yoniq).put("animeDaq", Anime.daqiqa()).put("jonliXato", p.getString("jonliXato", "")).put("uzTez", (double) p.getFloat("uzTez", 0)).put("neuronKalit", !p.getString("neuronKalit", "").isEmpty()).put("neuronOvoz", p.getString("neuronOvoz", ""))
                        .put("qahramonXato", p.getString("qahramonXato", "")).put("faylRuxsat", Build.VERSION.SDK_INT < 30 || android.os.Environment.isExternalStorageManager()).put("ozTez", p.getInt("ozTez", 25)).put("musiqada", p.getBoolean("musiqada", false))
                        .put("quloq", String.valueOf(android.provider.Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners")).contains(getPackageName() + "/"))
                        .put("batareya", Build.VERSION.SDK_INT < 23 || ((android.os.PowerManager) getSystemService(POWER_SERVICE)).isIgnoringBatteryOptimizations(getPackageName()))
                        .put("pufak", p.getBoolean("pufak", true)).put("yashirin", p.getBoolean("yashirin", false)).put("ozi", p.getBoolean("ozi", true)).put("kei", p.getBoolean("kei", true)).put("modelYol", p.getString("modelYol", "")).put("poz", p.getString("poz", ""))
                        .put("ustga", Build.VERSION.SDK_INT < 23 || android.provider.Settings.canDrawOverlays(MainActivity.this))
                        .put("mik", checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
                        .put("model", p.getString("model", "")).put("xato", p.getString("xato", "")).put("holat", Hamroh.men != null ? Hamroh.men.holat : 0)
                        .put("tarix", Hamroh.Aql.tarix(MainActivity.this)).put("xotira", Hamroh.Aql.xotira(MainActivity.this)).put("kundalik", Hamroh.Aql.kundalik(MainActivity.this));
                return o.toString();
            } catch (Exception e) { return "{}"; }
        }
        @JavascriptInterface
        public void neuronOvozlar() {
            new Thread(() -> {
                String r = NeuronOvoz.ovozlar(MainActivity.this);
                runOnUiThread(() -> js("window.rexNeuronOvozlar&&window.rexNeuronOvozlar(" + org.json.JSONObject.quote(r) + ")"));
            }).start();
        }
        // "Faqat mening ovozim": o'rganish, sinash, o'chirish
        @JavascriptInterface
        public String ovozimHolat() { return Ovozim.holat(MainActivity.this); }
        @JavascriptInterface
        public void ovozimYoz(boolean sinov) { Ovozim.yoz(MainActivity.this, sinov, null); }
        @JavascriptInterface
        public void ovozimBekor() { Ovozim.bekor(); }
        @JavascriptInterface
        public void ovozimOchir() { Ovozim.ochir(MainActivity.this); }
        // telefonda ishlaydigan o'zbekcha ovoz: holati va yuklab olish
        @JavascriptInterface
        public String uzOvozHolat() { return UzOvoz.holat(MainActivity.this); }
        @JavascriptInterface
        public void uzOvozYukla() { UzOvoz.yukla(MainActivity.this); }
        // tanlangan ovozdan namuna
        @JavascriptInterface
        public void ovozSinov(String tur, String ovoz) {
            new Thread(() -> {
                android.media.AudioTrack t = null;
                try {
                    final android.media.AudioTrack a = t = new android.media.AudioTrack(new android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_ASSISTANT).setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH).build(),
                            new android.media.AudioFormat.Builder().setSampleRate(24000).setEncoding(android.media.AudioFormat.ENCODING_PCM_16BIT).setChannelMask(android.media.AudioFormat.CHANNEL_OUT_MONO).build(),
                            48000, android.media.AudioTrack.MODE_STREAM, android.media.AudioManager.AUDIO_SESSION_ID_GENERATE);
                    a.play();
                    final long[] jami = {0};
                    final long bosh = System.currentTimeMillis();
                    final String gap = "Voy, Gojo, keldingmi? Haha, men seni kutib o'tirgandim! Qani, bugun ishda nimalar bo'ldi, gapirib ber.";
                    GeminiOvoz.Oqim o = b -> { jami[0] += b.length; a.write(b, 0, b.length); return true; };
                    boolean uz = "uz".equals(tur), ok = uz ? UzOvoz.ayt(MainActivity.this, gap, o) : GeminiOvoz.ayt(MainActivity.this, gap, ovoz, o);
                    if (uz) UzOvoz.keyinBoshat();
                    if (!ok) { String x = uz ? UzOvoz.oxirgiXato : GeminiOvoz.oxirgiXato; runOnUiThread(() -> js("window.rexXabar&&window.rexXabar(" + org.json.JSONObject.quote(x.isEmpty() ? "Ovoz kelmadi" : x) + ")")); return; }
                    a.stop();     // qolgan ovozni oxirigacha chaladi
                    while (a.getPlaybackHeadPosition() < jami[0] / 2 && System.currentTimeMillis() - bosh < 40000) Thread.sleep(100);
                } catch (Exception e) { }
                finally { if (t != null) try { t.release(); } catch (Exception e) { } }
            }).start();
        }
        @JavascriptInterface
        public void neuronSinov(String ovoz) {
            new Thread(() -> {
                byte[] pcm = NeuronOvoz.ayt(MainActivity.this, "Salom Gojo! [laughter] Bugun qalaysan? Men seni sog'indim-ku.", ovoz);
                if (pcm == null || pcm.length == 0) {
                    String x = NeuronOvoz.oxirgiXato;
                    runOnUiThread(() -> js("window.rexXabar&&window.rexXabar(" + org.json.JSONObject.quote(x.isEmpty() ? "Ovoz kelmadi" : x) + ")"));
                    return;
                }
                try {
                    android.media.AudioTrack t = new android.media.AudioTrack(new android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_ASSISTANT).setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH).build(),
                            new android.media.AudioFormat.Builder().setSampleRate(24000).setEncoding(android.media.AudioFormat.ENCODING_PCM_16BIT).setChannelMask(android.media.AudioFormat.CHANNEL_OUT_MONO).build(),
                            pcm.length, android.media.AudioTrack.MODE_STATIC, android.media.AudioManager.AUDIO_SESSION_ID_GENERATE);
                    t.write(pcm, 0, pcm.length);
                    t.play();
                    Thread.sleep(pcm.length / 48L + 400);
                    t.release();
                } catch (Exception e) { }
            }).start();
        }
        @JavascriptInterface
        public void hamrohKalit(String k) {
            Hamroh.sp(MainActivity.this).edit().putString("kalit", k == null ? "" : k.trim()).putString("model", "").apply();
        }
        @JavascriptInterface
        public void hamrohSozla(String json) {
            try {
                org.json.JSONObject j = new org.json.JSONObject(json);
                android.content.SharedPreferences.Editor e = Hamroh.sp(MainActivity.this).edit();
                if (j.has("ism")) e.putString("ism", j.getString("ism"));
                if (j.has("ovozUz")) e.putString("ovozUz", j.getString("ovozUz"));
                if (j.has("pufak")) e.putBoolean("pufak", j.getBoolean("pufak")).putBoolean("yashirin", false);
                if (j.has("ozi")) e.putBoolean("ozi", j.getBoolean("ozi"));
                if (j.has("kei")) e.putBoolean("kei", j.getBoolean("kei"));
                if (j.has("jonli")) e.putBoolean("jonli", j.getBoolean("jonli"));
                if (j.has("jonliOvoz")) e.putString("jonliOvoz", j.getString("jonliOvoz"));
                if (j.has("jonliTanlov")) e.putString("jonliTanlov", j.getString("jonliTanlov"));
                if (j.has("uzXizmat")) e.putString("uzXizmat", j.getString("uzXizmat"));
                if (j.has("ekran")) e.putBoolean("ekran", j.getBoolean("ekran"));
                if (j.has("xarakter")) e.putString("xarakter", j.getString("xarakter"));
                if (j.has("heyDoim")) e.putBoolean("heyDoim", j.getBoolean("heyDoim"));
                if (j.has("heySez")) e.putInt("heySez", j.getInt("heySez"));
                if (j.has("ovozim")) e.putBoolean("ovozim", j.getBoolean("ovozim"));
                if (j.has("ovozimQat")) e.putInt("ovozimQat", j.getInt("ovozimQat"));
                if (j.has("heyKei")) { e.putBoolean("heyKei", j.getBoolean("heyKei")).putString("heyXato", "").commit(); if (p0("yoniq")) Hamroh.buyruq(MainActivity.this, "chaqiruv", null); }
                if (j.has("boshqar")) e.putBoolean("boshqar", j.getBoolean("boshqar"));
                if (j.has("oyin")) e.putBoolean("oyin", j.getBoolean("oyin"));
                if (j.has("ekranXotira")) { e.putBoolean("ekranXotira", j.getBoolean("ekranXotira")).commit(); if (!j.getBoolean("ekranXotira")) Iz.tozala(MainActivity.this); }
                if (j.has("musiqada")) e.putBoolean("musiqada", j.getBoolean("musiqada"));
                if (j.has("ozTez")) e.putInt("ozTez", j.getInt("ozTez"));
                if (j.has("neuronKalit")) e.putString("neuronKalit", j.getString("neuronKalit").trim());
                if (j.has("neuronOvoz")) e.putString("neuronOvoz", j.getString("neuronOvoz"));
                e.apply();
                Hamroh h = Hamroh.men;
                if (h != null) { if (j.has("kei")) h.pufakQayta(); else h.pufakniYangila(); }
            } catch (Exception e) { }
        }
        @JavascriptInterface
        public void hamrohYoq(boolean on) {
            runOnUiThread(() -> {
                Hamroh.sp(MainActivity.this).edit().putBoolean("yoniq", on).apply();
                if (!on) { stopService(new Intent(MainActivity.this, Hamroh.class)); return; }
                if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REX_MIK);
                Hamroh.boshla(MainActivity.this);
            });
        }
        @JavascriptInterface
        public void hamrohQahramon(String k) {
            runOnUiThread(() -> {
                if ("kei".equals(k)) {
                    Hamroh.sp(MainActivity.this).edit().remove("modelYol").remove("poz").putBoolean("kei", true).apply();
                    Hamroh h = Hamroh.men; if (h != null) h.pufakQayta();
                    js("window.yodlaQaytdi&&window.yodlaQaytdi()");
                    return;
                }
                // "tanla" = telefonning fayl menejeri (Xiaomi'da ruxsat muammosi yo'q), "tanla2" = Android hujjat oynasi
                boolean hujjat = "tanla2".equals(k);
                try {
                    Intent i = new Intent(hujjat ? Intent.ACTION_OPEN_DOCUMENT : Intent.ACTION_GET_CONTENT);
                    i.addCategory(Intent.CATEGORY_OPENABLE);
                    i.setType(hujjat ? "*/*" : "application/zip");
                    if (hujjat) i.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"application/zip", "application/x-zip-compressed", "application/octet-stream"});
                    startActivityForResult(hujjat ? i : Intent.createChooser(i, "Zip faylni tanla"), QAHRAMON);
                } catch (Exception e) {
                    try {
                        Intent i = new Intent(Intent.ACTION_GET_CONTENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*");
                        startActivityForResult(i, QAHRAMON);
                    } catch (Exception e2) { js("window.rexXabar&&window.rexXabar('Fayl tanlash oynasi ochilmadi')"); }
                }
            });
        }
        @JavascriptInterface
        public void hamrohPoz(String json) {
            Hamroh.sp(MainActivity.this).edit().putString("poz", json).apply();
            Hamroh h = Hamroh.men; if (h != null) h.pozYangila();
        }
        @JavascriptInterface
        public void hamrohRuxsat(String k) {
            runOnUiThread(() -> {
                try {
                    if ("ustga".equals(k)) startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())));
                    else if ("mik".equals(k)) requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REX_MIK);
                    else if ("fayl".equals(k) && Build.VERSION.SDK_INT >= 30) {
                        try { startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:" + getPackageName()))); }
                        catch (Exception e) { startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)); }
                    }
                } catch (Exception e) { }
            });
        }
        @JavascriptInterface
        public void hamrohIngliz() { Hamroh.buyruq(MainActivity.this, "ingliz", null); }
        // --- Kei bilan dars ---
        @JavascriptInterface
        public void darsBoshla(boolean suhbatdan) { Hamroh.darsBoshla(MainActivity.this, suhbatdan); }
        @JavascriptInterface
        public void darsBet(String m) { Hamroh.darsBet = m == null ? "" : m; }
        @JavascriptInterface
        public void darsXabar(String m) { Hamroh.darsYubor(MainActivity.this, m); }
        @JavascriptInterface
        public void darsSavol() { Hamroh x = Hamroh.men; if (x != null) x.darsSavol(); }
        @JavascriptInterface
        public void darsJim() { Hamroh x = Hamroh.men; if (x != null) x.darsJim(); }
        @JavascriptInterface
        public void darsTugat(boolean gapirib) { Hamroh.darsTugat(gapirib); }
        @JavascriptInterface
        public void darsLugat(String s) { Talaffuz.lugat(s); }
        @JavascriptInterface
        public void darsJoy(final int past) {
            runOnUiThread(() -> {
                if (past <= 0) { Hamroh.darsJoy(0); return; }
                int[] l = new int[2];
                web.getLocationOnScreen(l);
                Hamroh.darsJoy(l[1] + Math.round(past * getResources().getDisplayMetrics().density));
            });
        }
        @JavascriptInterface
        public void anime(String amal) {
            if ("boshla".equals(amal)) Anime.boshla();
            else if ("bekor".equals(amal)) Anime.bekor();
            else if ("tugat".equals(amal)) Hamroh.buyruq(MainActivity.this, "anime", null);
        }
        @JavascriptInterface
        public String oyinchi(String amal) {
            if ("boshla".equals(amal)) return Oyinchi.boshla(MainActivity.this);
            if ("kuzat".equals(amal)) return Oyinchi.boshla(MainActivity.this, Oyinchi.KUZAT);
            if ("mashq".equals(amal)) return Oyinchi.boshla(MainActivity.this, Oyinchi.MASHQ);
            if ("usul".equals(amal)) return Oyinchi.boshla(MainActivity.this, Oyinchi.TAQLID);
            if ("usulHolat".equals(amal)) return Oyinchi.usul(MainActivity.this);
            if ("bilim".equals(amal)) return Oyinchi.bilim(MainActivity.this);
            if ("unut".equals(amal)) Oyinchi.unut(MainActivity.this);
            if ("toxta".equals(amal)) Oyinchi.toxta(true);
            if ("jurnal".equals(amal)) return Oyinchi.jurnal(MainActivity.this);
            return "";
        }
        @JavascriptInterface
        public void hamrohOchir(String tur, int i) {
            if ("eslatmalar".equals(tur) || "keiSoz".equals(tur) || "keiXato".equals(tur)) Asbob.ochir(MainActivity.this, tur, i);
        }
        private boolean p0(String k) { return Hamroh.sp(MainActivity.this).getBoolean(k, false); }
        // "Hey Kei" jonli o'lchagichi: eshityaptimi va oxirgi 3 soniyadagi ishonch (0-100)
        @JavascriptInterface
        public String heyHolat() { return "{\"on\":" + Chaqiruv.eshityapti + ",\"ball\":" + Math.round(Chaqiruv.ballOl() * 100) + "}"; }
        @JavascriptInterface
        public void hamrohJoy(boolean on) { Hamroh.sahifa(on); }
        @JavascriptInterface
        public String ekranIz() { return Iz.royxat(MainActivity.this); }
        @JavascriptInterface
        public void ekranIzTozala() { Iz.tozala(MainActivity.this); }
        // Kei nimani ko'rishini ko'rsatadi: kichik rasm (data URL) yoki "xato: ..."
        @JavascriptInterface
        public String ekranSinov() {
            byte[] b = Ekran.ol(700, 70);
            return b == null ? "xato: " + Ekran.oxirgiXato : "data:image/jpeg;base64," + android.util.Base64.encodeToString(b, android.util.Base64.NO_WRAP);
        }
        @JavascriptInterface
        public void hamrohYoz(String matn) { Hamroh.buyruq(MainActivity.this, "yoz", matn); }
        @JavascriptInterface
        public void hamrohGapir() { Hamroh.buyruq(MainActivity.this, "gapir", null); }
        @JavascriptInterface
        public void hamrohJim() { Hamroh h = Hamroh.men; if (h != null) h.ovozniToxtat(); }
        @JavascriptInterface
        public void hamrohUnut(int i) {
            org.json.JSONArray x = Hamroh.Aql.xotira(MainActivity.this), o = new org.json.JSONArray();
            for (int k = 0; k < x.length(); k++) if (k != i) o.put(x.optString(k));
            Hamroh.sp(MainActivity.this).edit().putString("xotira", o.toString()).apply();
        }
        @JavascriptInterface
        public void hamrohTozala() { Hamroh.sp(MainActivity.this).edit().putString("tarix", "[]").putString("kundalik", "[]").apply(); }
        @JavascriptInterface
        public void hamrohYodla(String json) { Hamroh.sp(MainActivity.this).edit().putString("yodla", json).apply(); }
        @JavascriptInterface
        public String sahifaKirish() {
            Intent i = getIntent();
            String s = i != null ? i.getStringExtra("sahifa") : null;
            if (s != null) i.removeExtra("sahifa");
            return s == null ? "" : s;
        }

        // --- Telefon qulfi ---
        @JavascriptInterface
        public boolean ustozKirish() {
            Intent i = getIntent();
            boolean b = i != null && i.getBooleanExtra("ustoz", false);
            if (b) i.removeExtra("ustoz");
            return b;
        }
        @JavascriptInterface
        public String qulfHolat() { return Qulf.holat(MainActivity.this); }

        @JavascriptInterface
        public String qulfUy() { return Qulf.uyBelgila(MainActivity.this); }

        @JavascriptInterface
        public void qulfSinov() { Qulf.sinov(MainActivity.this); }

        // uy joyini GPS bilan belgilash; javob window.yodlaQulfUy({ok, aniq}) ga keladi
        @JavascriptInterface
        public void qulfUyJoy() { runOnUiThread(() -> uyJoyOl()); }

        @JavascriptInterface
        public void qulfRuxsat(String k) { runOnUiThread(() -> qulfRuxsatOch(k)); }
    }

    private android.location.Location eng;
    private android.location.LocationListener uyL;

    private void uyJoyOl() {
        if (!Qulf.joyRuxsat(this)) { uyJoyJavob(null, "ruxsat"); return; }
        if (!Qulf.joyYoniq(this)) { uyJoyJavob(null, "ochiq"); return; }
        android.location.LocationManager lm = (android.location.LocationManager) getSystemService(LOCATION_SERVICE);
        eng = null;
        if (uyL != null) try { lm.removeUpdates(uyL); } catch (Exception e) { }
        uyL = new android.location.LocationListener() {
            @Override public void onLocationChanged(android.location.Location l) {
                if (l != null && l.hasAccuracy() && (eng == null || l.getAccuracy() < eng.getAccuracy())) eng = l;
                if (eng != null && eng.getAccuracy() <= 40) uyJoyTugat(lm);
            }
            @Override public void onStatusChanged(String pr, int st, Bundle b) { }
            @Override public void onProviderEnabled(String pr) { }
            @Override public void onProviderDisabled(String pr) { }
        };
        try {
            for (String pr : lm.getProviders(true)) {
                if ("passive".equals(pr)) continue;
                lm.requestLocationUpdates(pr, 1000, 0, uyL, getMainLooper());
            }
        } catch (SecurityException e) { uyJoyJavob(null, "ruxsat"); return; }
        final android.location.LocationListener bu = uyL;
        web.postDelayed(() -> { if (uyL == bu) uyJoyTugat(lm); }, 40000);
    }

    private void uyJoyTugat(android.location.LocationManager lm) {
        if (uyL == null) return;
        try { lm.removeUpdates(uyL); } catch (Exception e) { }
        uyL = null;
        if (eng != null && eng.getAccuracy() <= 150) { Qulf.uyJoyBelgila(this, eng); uyJoyJavob(eng, ""); }
        else uyJoyJavob(eng, "aniqmas");
    }

    private void uyJoyJavob(android.location.Location l, String xato) {
        try {
            JSONObject o = new JSONObject();
            o.put("ok", xato.isEmpty());
            o.put("xato", xato);
            if (l != null) o.put("aniq", Math.round(l.getAccuracy()));
            js("window.yodlaQulfUy&&window.yodlaQulfUy(" + o + ")");
        } catch (Exception e) { }
    }

    private void qulfRuxsatOch(String k) {
        String pkg = getPackageName();
        try {
            if ("xizmat".equals(k)) {
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
            } else if ("joy".equals(k)) {
                if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED)
                    requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, JOY);
                else if (Build.VERSION.SDK_INT >= 29 && checkSelfPermission(Manifest.permission.ACCESS_BACKGROUND_LOCATION) != PackageManager.PERMISSION_GRANTED)
                    requestPermissions(new String[]{Manifest.permission.ACCESS_BACKGROUND_LOCATION}, JOY);
                else startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS));
            } else if ("gps".equals(k)) {
                startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS));
            } else if ("popup".equals(k)) {
                try {
                    startActivity(new Intent("miui.intent.action.APP_PERM_EDITOR")
                            .setClassName("com.miui.securitycenter", "com.miui.permcenter.permissions.PermissionsEditorActivity")
                            .putExtra("extra_pkgname", pkg));
                } catch (Exception e) {
                    startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + pkg)));
                }
            } else if ("admin".equals(k)) {
                startActivity(new Intent(android.app.admin.DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
                        .putExtra(android.app.admin.DevicePolicyManager.EXTRA_DEVICE_ADMIN, new android.content.ComponentName(this, Himoya.class))
                        .putExtra(android.app.admin.DevicePolicyManager.EXTRA_ADD_EXPLANATION, "Yoqsang, Yodla'ni dangasalik paytida o'chirib tashlab bo'lmaydi: avval shu himoyani sozlamalardan olib tashlash kerak, dars vaqtida esa sozlamalar yopiq."));
            } else if ("ilova".equals(k)) {
                startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + pkg)));
            }
        } catch (Exception e) {
            try { startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + pkg))); } catch (Exception e2) { }
        }
    }

    // eslatmalar ishonchli kelishi uchun telefon sozlamalari
    private void ruxsatOch(String k) {
        String pkg = getPackageName();
        try {
            if ("bildirish".equals(k)) {
                Ustoz.kanal(this);
                SharedPreferences p = getPreferences(MODE_PRIVATE);
                if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED && !p.getBoolean("bildSorandi", false)) {
                    p.edit().putBoolean("bildSorandi", true).apply();
                    requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 8);
                } else startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, pkg));
            } else if ("batareya".equals(k)) {
                try { startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + pkg))); }
                catch (Exception e) { startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)); }
            } else if ("aniq".equals(k)) {
                if (Build.VERSION.SDK_INT >= 31) startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + pkg)));
            } else if ("xiaomi".equals(k)) {
                try { startActivity(new Intent().setComponent(new ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"))); }
                catch (Exception e) { startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + pkg))); }
            }
        } catch (Exception e) {
            try { startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + pkg))); } catch (Exception e2) { }
        }
    }

    private void aiXabar(String json) { runOnUiThread(() -> js("window.yodlaAI&&window.yodlaAI(" + json + ")")); }

    private File modelFayli() { return modelFayli(tanlanganModel()); }
    private File modelFayli(String k) { return new File(getExternalFilesDir(null), modelNomi(k)); }
    private boolean modelBor(String k) { File f = modelFayli(k); return f.exists() && f.length() > 100_000_000L; }

    private String modelHolati() {
        try {
            JSONObject o = new JSONObject();
            String k = tanlanganModel();
            o.put("model", k);
            o.put("bor", modelBor(k));
            o.put("e2b", modelBor("e2b")); o.put("e4b", modelBor("e4b"));
            long id = getPreferences(MODE_PRIVATE).getLong("yuk", -1);
            if (id >= 0 && !modelBor(k) && k.equals(getPreferences(MODE_PRIVATE).getString("yukModel", "e2b"))) {
                DownloadManager dm = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
                try (Cursor c = dm.query(new DownloadManager.Query().setFilterById(id))) {
                    if (c != null && c.moveToFirst()) {
                        int st = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));
                        long got = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR));
                        long all = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES));
                        o.put("holat", st == DownloadManager.STATUS_FAILED ? "xato" : st == DownloadManager.STATUS_SUCCESSFUL ? "tayyor" : "yuklanmoqda");
                        o.put("olindi", got); o.put("jami", all);
                        o.put("sabab", c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON)));
                    }
                }
            }
            return o.toString();
        } catch (Exception e) { return "{\"bor\":false,\"holat\":\"xato\"}"; }
    }

    private void modelniYukla() {
        DownloadManager dm = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
        long eski = getPreferences(MODE_PRIVATE).getLong("yuk", -1);
        if (eski >= 0) dm.remove(eski);
        String k = tanlanganModel();
        File f = modelFayli(k);
        if (f.exists()) f.delete();
        DownloadManager.Request r = new DownloadManager.Request(Uri.parse(modelUrl(k)))
                .setTitle("Yodla: Andrew miyasi")
                .setDescription("AI suhbatdosh modeli")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalFilesDir(this, null, modelNomi(k));
        long id = dm.enqueue(r);
        getPreferences(MODE_PRIVATE).edit().putLong("yuk", id).putString("yukModel", k).apply();
    }

    private static String googleTarjima(String matn) {
        HttpURLConnection c = null;
        try {
            URL u = new URL("https://translate.googleapis.com/translate_a/single?client=gtx&sl=en&tl=uz&dt=t&q=" + URLEncoder.encode(matn, "UTF-8"));
            c = (HttpURLConnection) u.openConnection();
            c.setConnectTimeout(4000); c.setReadTimeout(5000);
            if (c.getResponseCode() != 200) return null;
            StringBuilder b = new StringBuilder();
            try (BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream(), "UTF-8"))) {
                String l; while ((l = r.readLine()) != null) b.append(l);
            }
            JSONArray qismlar = new JSONArray(b.toString()).getJSONArray(0);
            StringBuilder t = new StringBuilder();
            for (int i = 0; i < qismlar.length(); i++) t.append(qismlar.getJSONArray(i).optString(0, ""));
            return t.toString().trim();
        } catch (Exception e) {
            return null;
        } finally {
            if (c != null) c.disconnect();
        }
    }

    // Andrew erkak kishi: en-US erkak ovozi tanlanadi (telefonda bor bo'lsa), topilmasa ovoz pastroq qilinadi
    private void erkakOvoz() {
        float past = 0.82f;
        try {
            Voice eng = null; int engBall = -1;
            for (Voice v : tts.getVoices()) {
                if (v.getLocale() == null || !"en".equals(v.getLocale().getLanguage())) continue;
                String n = v.getName().toLowerCase(Locale.ROOT);
                java.util.Set<String> f = v.getFeatures();
                if (f != null && f.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)) continue;
                boolean erkak = (f != null && f.contains("male")) || n.contains("#male") || n.contains("-male")
                        || n.matches(".*en-us-x-(iol|iom|tpd)-.*") || n.contains("smtm");
                if (!erkak || n.contains("female")) continue;
                int ball = ("US".equals(v.getLocale().getCountry()) ? 4 : 0) + (v.isNetworkConnectionRequired() ? 0 : 2) + (n.contains("iom") || n.contains("tpd") ? 1 : 0);
                if (ball > engBall) { eng = v; engBall = ball; }
            }
            if (eng != null && tts.setVoice(eng) == TextToSpeech.SUCCESS) past = 0.95f;
        } catch (Exception e) { }
        tts.setPitch(past);
    }

    private void ovozChiqar(String matn, float tezlik) {
        if (tts == null) {
            tts = new TextToSpeech(this, st -> {
                ttsTayyor = st == TextToSpeech.SUCCESS;
                if (ttsTayyor) { tts.setLanguage(Locale.US); erkakOvoz(); ovozChiqar(matn, tezlik); }
                else js("window.yodlaGapirdi&&window.yodlaGapirdi()");
            });
            tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                @Override public void onStart(String id) { }
                @Override public void onDone(String id) { runOnUiThread(() -> js("window.yodlaGapirdi&&window.yodlaGapirdi()")); }
                @Override public void onError(String id) { runOnUiThread(() -> js("window.yodlaGapirdi&&window.yodlaGapirdi()")); }
            });
            return;
        }
        if (!ttsTayyor) return;
        tts.setSpeechRate(tezlik);
        tts.speak(matn, TextToSpeech.QUEUE_FLUSH, null, "yodla");
    }


    private void js(String kod) { web.evaluateJavascript(kod, null); }

    // sahifadan javob kutadi (faqat ishchi oqimdan chaqiriladi). null = javob kelmadi
    String jsJavob(String kod, int ms) {
        final java.util.concurrent.LinkedBlockingQueue<String> q = new java.util.concurrent.LinkedBlockingQueue<>();
        runOnUiThread(() -> { try { web.evaluateJavascript(kod, v -> q.offer(v == null ? "null" : v)); } catch (Exception e) { q.offer("null"); } });
        try {
            String v = q.poll(ms, java.util.concurrent.TimeUnit.MILLISECONDS);
            return v == null || "null".equals(v) ? null : new JSONArray("[" + v + "]").getString(0);
        } catch (Exception e) { return null; }
    }

    @Override
    protected void onActivityResult(int kod, int natija, Intent d) {
        super.onActivityResult(kod, natija, d);
        if (kod != QAHRAMON) return;
        if (natija != RESULT_OK || d == null || d.getData() == null) return;
        final Uri u = d.getData();
        js("window.rexXabar&&window.rexXabar('Qahramon ochilyapti...')");
        new Thread(() -> {
            String xato = null, yol = null;
            try { yol = qahramonOch(this, u); }
            catch (SecurityException e) { xato = "RUXSAT".equals(e.getMessage()) ? "RUXSAT" : "telefon faylga ruxsat bermadi (" + e.getMessage() + ")"; }
            catch (Throwable e) { xato = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage(); }
            Hamroh.sp(this).edit().putString("qahramonXato", yol != null ? "" : "RUXSAT".equals(xato) ? "RUXSAT" : "Ochilmadi: " + (xato == null ? "noma'lum xato" : xato)).apply();
            final String x = xato, y = yol;
            runOnUiThread(() -> {
                if (y != null) {
                    Hamroh.sp(this).edit().putString("modelYol", y).remove("poz").putBoolean("kei", true).apply();
                    Hamroh h = Hamroh.men; if (h != null) h.pufakQayta();
                    js("window.rexXabar&&window.rexXabar('Yangi qahramon tayyor! Endi kattaligi va joyini sozla.')");
                } else js("window.rexXabar&&window.rexXabar(" + org.json.JSONObject.quote("RUXSAT".equals(x) ? "Telefon faylni bermadi. Pastdagi ruxsatni yoqib, qayta tanla" : "Ochilmadi: " + (x == null ? "noma'lum xato" : x)) + ")");
                js("window.yodlaQaytdi&&window.yodlaQaytdi()");
            });
        }).start();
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

    private void xato(String kod) { js("window.yodlaXato&&window.yodlaXato(" + JSONObject.quote(kod) + ")"); }

    private boolean jim = false, ovozYopiq = false;
    // tinglash davomidagi eng baland ovoz darajasi (dB): uzoqdagi ovozlarni ajratish uchun
    private float engBaland = -100f;
    private static final int[] JIM_OQIM = {AudioManager.STREAM_MUSIC, AudioManager.STREAM_NOTIFICATION, AudioManager.STREAM_SYSTEM};

    private void ovozYop(boolean yop) {
        if (yop == ovozYopiq) return;
        ovozYopiq = yop;
        try {
            AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
            for (int o : JIM_OQIM) try { am.adjustStreamVolume(o, yop ? AudioManager.ADJUST_MUTE : AudioManager.ADJUST_UNMUTE, 0); } catch (Exception e) { }
        } catch (Exception e) { }
    }

    private void ovozOch() { new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> ovozYop(false), 350); }

    private void eshit(String til) {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            kutilganTil = til;
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, MIK);
            return;
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) { xato("mavjud-emas"); return; }
        if (sr == null) {
            sr = SpeechRecognizer.createSpeechRecognizer(this);
            sr.setRecognitionListener(new RecognitionListener() {
                @Override public void onResults(Bundle b) {
                    eshityapti = false;
                    Jonli.tanishBand = 0;
                    ovozOch();
                    ArrayList<String> r = b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    js("window.yodlaEshitdi&&window.yodlaEshitdi(" + new JSONArray(r == null ? new ArrayList<String>() : r) + "," + (engBaland > -50f ? String.valueOf(engBaland) : "null") + ")");
                }
                @Override public void onError(int e) { eshityapti = false; Jonli.tanishBand = 0; ovozOch(); xato(String.valueOf(e)); }
                @Override public void onReadyForSpeech(Bundle b) { }
                @Override public void onBeginningOfSpeech() { }
                @Override public void onRmsChanged(float v) { if (v > engBaland) engBaland = v; }
                @Override public void onBufferReceived(byte[] b) { }
                @Override public void onEndOfSpeech() { }
                @Override public void onPartialResults(Bundle b) { }
                @Override public void onEvent(int t, Bundle b) { }
            });
        }
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, til);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, til);
        i.putExtra("android.speech.extra.EXTRA_ADDITIONAL_LANGUAGES", new String[]{til});
        i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5);
        i.putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, getPackageName());
        i.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1500L);
        sr.cancel();
        eshityapti = true;
        Jonli.tanishBand = System.currentTimeMillis() + 20000;
        engBaland = -100f;
        if (jim) ovozYop(true);
        sr.startListening(i);
    }

    @Override
    public void onRequestPermissionsResult(int kod, String[] p, int[] natija) {
        if (kod == REX_MIK) { if (Hamroh.sp(this).getBoolean("yoniq", false)) Hamroh.boshla(this); if (web != null) js("window.yodlaQaytdi&&window.yodlaQaytdi()"); return; }
        if (kod == JOY) { Qulf.yangila(); if (web != null) js("window.yodlaQaytdi&&window.yodlaQaytdi()"); return; }
        if (kod != MIK) return;
        String til = kutilganTil;
        kutilganTil = null;
        if (natija.length > 0 && natija[0] == PackageManager.PERMISSION_GRANTED && til != null) eshit(til);
        else xato("ruxsat");
    }

    @Override
    protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        setIntent(i);
        if (i != null && i.getBooleanExtra("qulfSinov", false)) Qulf.sinov(this);
        if (web != null && i != null && i.getBooleanExtra("ustoz", false)) js("window.yodlaUstoz&&window.yodlaUstoz()");
        if (web != null && i != null && i.getStringExtra("sahifa") != null) js("window.yodlaSahifa&&window.yodlaSahifa(YodlaNative.sahifaKirish())");
    }

    @Override
    protected void onResume() {
        super.onResume();
        faol = this;
        // ilova oldinda turganda xizmat mikrofon huquqi bilan qayta ulanadi
        if (Hamroh.sp(this).getBoolean("yoniq", false)) Hamroh.boshla(this);
        Ustoz.oldinda = true;
        Qulf.qaytaYoq(this);
        recentsdanYashir();
        if (web != null) js("window.yodlaQaytdi&&window.yodlaQaytdi()");
    }

    @Override
    protected void onPause() {
        super.onPause();
        recentsdanYashir();
        ovozYop(false);
        Ustoz.oldinda = false;
        Hamroh.darsJoy(0);
        Jonli.tanishBand = 0;
        if (sr != null && eshityapti) { eshityapti = false; sr.cancel(); xato("aborted"); }
    }

    @Override
    protected void onDestroy() {
        if (faol == this) faol = null;
        if (sr != null) sr.destroy();
        if (miya != null) miya.yop();
        if (tts != null) tts.shutdown();
        super.onDestroy();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        web.saveState(out);
    }

    @Override
    public void onBackPressed() {
        web.evaluateJavascript(ORQAGA, v -> { if (!"1".equals(v)) finish(); });
    }
}
