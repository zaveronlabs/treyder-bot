package uz.zaveron.yodla;

import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioRecord;
import android.media.AudioTrack;
import android.media.MediaRecorder;
import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;
import okio.ByteString;

// Jonli suhbat: Gemini Live (ovozdan ovozga, real vaqtda). Mikrofon to'xtovsiz oqadi, javob ovozi kelishi bilan eshitiladi.
final class Jonli {
    static final String[] MODELLAR = {"gemini-3.8-live", "gemini-3.1-flash-live-preview", "gemini-2.5-flash-native-audio-preview-12-2025"};
    static final String URL = "wss://generativelanguage.googleapis.com/ws/google.ai.generativelanguage.v1beta.GenerativeService.BidiGenerateContent?key=";
    static final int[] SHAKLLAR = {4, 5, 6, 0, 3, 1, 2};  // sozlama shakllari: 4 = internet va amallar bilan, 5 = faqat amallar, 6 = faqat asosiy amallar, 0 = to'liq, 3 = gap tugashini sezish sozlamasisiz, qolganlari eski modellar uchun
    static final int SUKUT_MS = 25000;          // shuncha jimlikdan keyin suhbat o'zi yopiladi
    static final long MAKS_MS = 9 * 60000L;    // bitta suhbat eng ko'pi

    private final Hamroh hm;
    volatile boolean tirik = false;
    private volatile boolean modelGapir = false, tashla = false, turnTugadi = true, genTugadi = true;
    private volatile long tashlaVaqt = 0;
    // dars rejimi: mikrofon faqat savol tugmasidan yoki Keining gapidan keyin bir oz ochiladi
    volatile boolean dars = false;
    private volatile long mikGacha = 0;
    static volatile long tanishBand = 0;         // Yodla o'zi javobni tinglayapti: mikrofon unga kerak
    private volatile long oxirgiFaol = 0, boshi = 0, oxirgiOvoz = 0;
    private WebSocket ws;
    private OkHttpClient cl;
    private AudioRecord ar;
    private AudioTrack at;
    private final LinkedBlockingQueue<byte[]> navbat = new LinkedBlockingQueue<>();
    private final StringBuilder senM = new StringBuilder(), uM = new StringBuilder();
    private String xato = "";
    // alohida o'qiydigan ovoz rejimi: jonli model o'ylaydi, matnni esa boshqa ovoz (Gemini TTS yoki NeuronAI) o'qiydi
    private volatile boolean nr = false;
    private boolean gem = false, uz = false;     // gem = Gemini TTS, uz = telefondagi ovoz, ikkalasi ham bo'lmasa NeuronAI
    private volatile boolean ekran = false;      // Kei ekranni ko'radi
    private final java.util.concurrent.atomic.AtomicBoolean ekranBand = new java.util.concurrent.atomic.AtomicBoolean();
    private volatile long ekranVaqt = 0;
    private boolean inglizcha = false;           // shu javob inglizcha: jonli ovozning o'zi o'qiydi
    private volatile int aytilgan = 0;           // shu javobdan nechta harf o'qib bo'lindi
    private volatile boolean birinchiKetdi = false;
    private volatile long javobBosh = 0;
    private boolean bolakBor = false;            // shu javobdan o'qishga berilgan bo'lak bormi
    private volatile int avlod = 0;
    // o'lchov: gap tugadi -> model javob boshladi -> matni keldi -> ovoz chiqdi
    private volatile long gapOxiri = 0, modelBosh = 0, matnBosh = 0;
    private final java.util.concurrent.atomic.AtomicInteger ttsKut = new java.util.concurrent.atomic.AtomicInteger();
    private final LinkedBlockingQueue<Bolak> ttsNavbat = new LinkedBlockingQueue<>();
    private final StringBuilder jumla = new StringBuilder();
    private final java.util.List<byte[]> gBuf = new java.util.ArrayList<>();

    Jonli(Hamroh hm, boolean ingliz) { this.hm = hm; this.ingliz = ingliz; }

    // ulanadi (ishchi oqimda chaqiriladi). true = suhbat boshlandi
    boolean boshla(String ovoz, String tizim, String birinchiGap) {
        SharedPreferences p = Hamroh.sp(hm);
        String kalit = p.getString("kalit", "").trim();
        if (kalit.isEmpty()) return false;
        cl = new OkHttpClient.Builder().pingInterval(20, TimeUnit.SECONDS).readTimeout(0, TimeUnit.MILLISECONDS).connectTimeout(8, TimeUnit.SECONDS).build();
        String sm = p.getString("jonliModel", ""); int ss = p.getInt("jonliShakl", -1);
        String tanlov = p.getString("jonliTanlov", "");   // Gojo o'zi tanlagan model (bo'sh = avtomatik)
        if (!tanlov.isEmpty() && !tanlov.equals(sm)) { sm = tanlov; ss = -1; }
        if (GeminiOvoz.yoniq(hm)) GeminiOvoz.isit(hm);
        UzOvoz.isit(hm);
        ekran = Ekran.yoniq(hm) && !dars;        // darsda sahifa matni yuboriladi, rasm shart emas
        StringBuilder xatolar = new StringBuilder();
        // yangi imkoniyatlar (internet, amallar) qo'shilgach, eski shakl bir marta qayta tanlanadi
        // (3: bo'sh parametrli amal sabab Kei amallarsiz shaklda qolib ketgan edi). Amalsiz qolgan bo'lsa, 3 soatda bir qayta sinaladi
        if (p.getInt("jonliV", 0) < 3) ss = -1;
        if (ss >= 0 && ss < 4 && System.currentTimeMillis() - p.getLong("asbobSinov", 0) > 3 * 3600000L) ss = -1;
        StringBuilder asbobXato = new StringBuilder();
        boolean qidiruvYoq = System.currentTimeMillis() - p.getLong("qidiruvYoq", 0) < 12 * 3600000L;   // internetdan qidirish limiti tugagan
        if (qidiruvYoq && ss == 4) ss = 5;
        // avval oldin ishlagani, keyin qolganlari
        java.util.List<Object[]> urin = new java.util.ArrayList<>();
        java.util.LinkedHashSet<String> modellar = new java.util.LinkedHashSet<>();
        if (!tanlov.isEmpty()) modellar.add(tanlov);
        if (!sm.isEmpty()) modellar.add(sm);
        modellar.addAll(java.util.Arrays.asList(MODELLAR));
        if (!sm.isEmpty() && ss >= 0) urin.add(new Object[]{sm, ss});
        for (String m : modellar) for (int s : SHAKLLAR) if (!(m.equals(sm) && s == ss) && !(qidiruvYoq && s == 4)) urin.add(new Object[]{m, s});
        String oxirgiModel = null;
        for (Object[] u : urin) {
            String m = (String) u[0]; int s = (Integer) u[1];
            if (m.equals(oxirgiModel) && xato.contains("model")) continue;   // bu model umuman yo'q
            String r = ulan(kalit, m, s, ovoz, tizim);
            if (r == null) {
                p.edit().putString("jonliModel", m).putInt("jonliShakl", qidiruvYoq && s == 5 ? 4 : s).putInt("jonliV", 3).putString("jonliXato", "").apply();
                if (s >= 4 && s <= 5) p.edit().putString("asbobXato", "").apply();
                else if (asbobXato.length() > 0) p.edit().putString("asbobXato", (s == 6 ? "Amallarning bir qismi ishlaydi. " : "Bu modelda amallar ishlamayapti. ") + asbobXato).putLong("asbobSinov", System.currentTimeMillis()).apply();
                shakl = s;
                ishgaTushir(birinchiGap);
                return true;
            }
            oxirgiModel = m;
            xato = r;
            xatolar.append("• jonli ").append(m).append('/').append(s).append(": ").append(r).append('\n');
            if (s >= 4) asbobXato.append(m).append('/').append(s).append(": ").append(r).append('\n');
            String k = r.toLowerCase(Locale.ROOT);
            if (k.contains("api key") || k.contains("api_key") || k.contains("permission") || k.contains("prepay") || k.contains("billing") || k.contains("unauth")) break;
            if (s >= 4 && !k.contains("not found")) xato = "";       // model asbobni bilmasa, asbobsiz sinaladi
            else if (k.contains("not found") || k.contains("not supported") || k.contains("is not") && k.contains("model")) xato = "model " + r;
        }
        p.edit().putString("xato", xatolar.toString().trim()).putString("jonliXato", xatolar.toString().trim()).apply();
        yop();
        return false;
    }

    private volatile int shakl = 0;
    private final boolean ingliz;                // inglizcha suhbat darsi: o'ylashga ko'proq vaqt
    void yakunla() { yakun = System.currentTimeMillis(); }
    private volatile long yakun = 0;             // ilova yoki musiqa ochildi: gapi tugagach suhbat yopiladi

    private JSONObject setup(String m, int shakl0, String ovoz, String tizim) throws Exception {
        final int shakl = shakl0 >= 4 ? 0 : shakl0;
        if (shakl0 < 4) tizim += "MUHIM: hozir funksiyalar ulanmagan. Musiqa, ilova, eslatma yoki ekranni boshqarish so'ralsa, qildim dema: \"hozir bu ishim ishlamayapti\" deb rostini ayt.\n";
        JSONObject sp = new JSONObject().put("voiceConfig", new JSONObject().put("prebuiltVoiceConfig", new JSONObject().put("voiceName", ovoz)));
        JSONObject si = new JSONObject().put("parts", new JSONArray().put(new JSONObject().put("text", tizim)));
        JSONObject s = new JSONObject().put("model", "models/" + m).put("systemInstruction", si);
        // gap tugaganini tezroq bilsin (odatdagisi ~0.8 soniya kutadi)
        if (shakl == 0 || shakl == 1) s.put("realtimeInputConfig", new JSONObject().put("automaticActivityDetection", new JSONObject()
                .put("endOfSpeechSensitivity", "END_SENSITIVITY_HIGH").put("prefixPaddingMs", 200).put("silenceDurationMs", ingliz ? 1100 : 550)));
        // rasmli suhbat xotirani tez to'ldiradi: eskisi siqib boriladi, suhbat uzilib qolmasin
        if (ekran && (shakl == 0 || shakl == 1)) s.put("contextWindowCompression", new JSONObject().put("slidingWindow", new JSONObject()));
        if (shakl == 0 || shakl == 3) {
            JSONObject gc = new JSONObject().put("responseModalities", new JSONArray().put("AUDIO")).put("speechConfig", sp);
            if (m.contains("native-audio")) gc.put("enableAffectiveDialog", true);   // his-tuyg'uli ohang
            s.put("generationConfig", gc);
            s.put("inputAudioTranscription", new JSONObject()).put("outputAudioTranscription", new JSONObject());
        } else if (shakl == 1) {
            s.put("responseModalities", new JSONArray().put("AUDIO")).put("speechConfig", sp);
            s.put("inputAudioTranscription", new JSONObject()).put("outputAudioTranscription", new JSONObject());
        } else {
            s.put("generationConfig", new JSONObject().put("responseModalities", new JSONArray().put("AUDIO")));
        }
        if (shakl0 >= 4) {
            JSONArray t = new JSONArray();
            if (shakl0 == 4) t.put(new JSONObject().put("googleSearch", new JSONObject()));
            s.put("tools", t.put(new JSONObject().put("functionDeclarations", shakl0 == 6 ? Asbob.asosiy() : Asbob.elonlar(hm, dars))));
        }
        return new JSONObject().put("setup", s);
    }

    // null = tayyor, aks holda xato matni
    private String ulan(String kalit, String m, int shakl, String ovoz, String tizim) {
        final CountDownLatch l = new CountDownLatch(1);
        final String[] natija = {"javob kelmadi"};
        final boolean[] tayyor = {false};
        try {
            final String sJson = setup(m, shakl, ovoz, tizim).toString();
            Request r = new Request.Builder().url(URL + kalit).build();
            ws = cl.newWebSocket(r, new WebSocketListener() {
                @Override public void onOpen(WebSocket w, Response res) { w.send(sJson); }
                @Override public void onMessage(WebSocket w, String t) { keldi(t, l, natija, tayyor); }
                @Override public void onMessage(WebSocket w, ByteString b) { keldi(b.utf8(), l, natija, tayyor); }
                @Override public void onClosing(WebSocket w, int kod, String sabab) {
                    natija[0] = kod + " " + (sabab == null ? "" : sabab);
                    w.close(1000, null);
                    l.countDown();
                    if (tayyor[0] && Jonli.this.shakl == 4 && natija[0].toLowerCase(Locale.ROOT).matches("(?s).*(quota|exhaust|grounding|search).*"))
                        Hamroh.sp(hm).edit().putLong("qidiruvYoq", System.currentTimeMillis()).apply();
                    if (tayyor[0]) tugat(kod == 1000 ? null : "Suhbat uzildi: " + natija[0]);
                }
                @Override public void onFailure(WebSocket w, Throwable e, Response res) {
                    String kod = res != null ? res.code() + " " : "";
                    natija[0] = kod + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
                    l.countDown();
                    if (tayyor[0]) tugat("Internet uzildi");
                }
            });
            l.await(9, TimeUnit.SECONDS);
            if (tayyor[0]) return null;
            try { ws.cancel(); } catch (Exception e) { }
            return natija[0].length() > 160 ? natija[0].substring(0, 160) : natija[0];
        } catch (Exception e) { return String.valueOf(e.getMessage()); }
    }

    private void keldi(String t, CountDownLatch l, String[] natija, boolean[] tayyor) {
        try {
            JSONObject j = new JSONObject(t);
            if (j.has("setupComplete")) { tayyor[0] = true; l.countDown(); return; }
            if (j.has("error")) { natija[0] = j.optJSONObject("error") != null ? j.getJSONObject("error").optString("message") : j.optString("error"); l.countDown(); return; }
            if (j.has("goAway")) { tugat(null); return; }
            JSONObject tc = j.optJSONObject("toolCall");
            if (tc != null) { asboblar(tc.optJSONArray("functionCalls")); return; }
            JSONObject sc = j.optJSONObject("serverContent");
            if (sc == null) return;
            JSONObject it = sc.optJSONObject("inputTranscription");
            if (it != null) { Boshqar.eshitdim(it.optString("text")); synchronized (senM) { senM.append(it.optString("text")); } oxirgiFaol = System.currentTimeMillis(); }
            if (tashla && System.currentTimeMillis() - tashlaVaqt > 2500) tashla = false;
            if (gapOxiri > 0 && modelBosh == 0 && !tashla && (sc.has("outputTranscription") || sc.has("modelTurn"))) modelBosh = System.currentTimeMillis();
            JSONObject ot = sc.optJSONObject("outputTranscription");
            if (ot != null) {
                String tx = ot.optString("text");
                if (modelBosh > 0 && matnBosh == 0) matnBosh = System.currentTimeMillis();
                String hammasi;
                synchronized (uM) { if (!tashla) uM.append(tx); hammasi = toza(uM.toString()); }
                if (!tashla) { hm.izohKorsat(hammasi, 0); hm.keiMatn(hammasi); }
                if (nr && !tashla) {
                    if (!modelGapir) { modelGapir = true; hm.jonliHolat(Hamroh.GAPIRYAPTI); }
                    yangiJavob();
                    if (!birinchiKetdi && javobBosh == 0) javobBosh = System.currentTimeMillis();
                    synchronized (jumla) { jumla.append(tx); jumlaKes(false); }
                }
            }
            if (sc.optBoolean("interrupted")) { tozalaOvoz(); tashla = false; turnTugadi = genTugadi = true; }
            JSONObject mt = sc.optJSONObject("modelTurn");
            if (mt != null) {
                JSONArray ps = mt.optJSONArray("parts");
                if (ps != null) for (int i = 0; i < ps.length(); i++) {
                    JSONObject id = ps.getJSONObject(i).optJSONObject("inlineData");
                    if (id == null) continue;
                    if (tashla) continue;
                    byte[] pcm = Base64.decode(id.optString("data"), Base64.DEFAULT);
                    if (pcm.length == 0) continue;
                    yangiJavob();
                    if (!modelGapir) { modelGapir = true; hm.jonliHolat(Hamroh.GAPIRYAPTI); }
                    if (nr && !inglizcha) { synchronized (gBuf) { gBuf.add(pcm); } }
                    else navbat.offer(pcm);
                    oxirgiFaol = System.currentTimeMillis();
                }
            }
            // matn to'liq tayyor: turnComplete ovoz "chalib bo'linguncha" kechikadi, shuning uchun uni kutmaymiz
            if (sc.optBoolean("generationComplete") && nr && !tashla) synchronized (jumla) { jumlaKes(true); }
            if (sc.optBoolean("generationComplete")) genTugadi = true;
            if (sc.optBoolean("turnComplete") || sc.optBoolean("generationComplete")) {
                if (sc.optBoolean("turnComplete")) {
                    if (nr && !tashla) synchronized (jumla) { jumlaKes(true); }
                    synchronized (jumla) { jumla.setLength(0); }
                    turnTugadi = genTugadi = true;
                    tashla = false;
                    String sen, u;
                    synchronized (senM) { sen = toza(senM.toString()); senM.setLength(0); }
                    synchronized (uM) { u = toza(uM.toString()); uM.setLength(0); }
                    if (!sen.isEmpty() || !u.isEmpty()) hm.jonliMatn(sen.isEmpty() ? null : sen, u);
                }
            }
        } catch (Exception e) { }
    }

    // model so'ragan amallar: bajarib, natijasini qaytaramiz (u shu javobni kutib turadi)
    private void asboblar(final JSONArray f) {
        if (f == null || f.length() == 0) return;
        oxirgiFaol = System.currentTimeMillis();
        new Thread(() -> {
            try {
                JSONArray o = new JSONArray();
                for (int i = 0; i < f.length(); i++) {
                    JSONObject x = f.getJSONObject(i);
                    String nom = x.optString("name"), n;
                    boolean ekranda = Boshqar.bormi(nom);
                    if (!tirik) return;
                    if (ekranda || "ilova_och".equals(nom)) yakun = 0;       // ish hali davom etyapti
                    n = ekranda ? (dars ? "xato: darsda ekranni boshqarib bo'lmaydi" : Boshqar.bajar(hm, nom, x.optJSONObject("args"))) : Asbob.bajar(hm, nom, x.optJSONObject("args"));
                    Asbob.yozib(hm, nom, n);
                    if (ekranda && !n.startsWith("xato") && Boshqar.rasmKerak() && Ekran.holat().isEmpty()) {      // ro'yxat bo'sh chiqadigan ilovalarda (o'yin va h.k.) rasmga qarab bosadi
                        byte[] r = Ekran.ol(1024, 60);
                        if (r != null) { rasmYubor(r); n += "\nEkran rasmi ham yuborildi: ro'yxatda yo'q narsani x, y bilan bos."; }
                    }
                    if ("dars_tugat".equals(nom) || "anime_boshla".equals(nom) && !n.startsWith("xato")) yakun = System.currentTimeMillis();
                    if ("ekran_xotira".equals(nom) && !n.startsWith("xato")) {
                        byte[] r = Iz.rasm(x.optJSONObject("args") == null ? 5 : x.optJSONObject("args").optInt("daqiqa_oldin", 5));
                        if (r != null && rasmYubor(r)) {
                            Ekran.unut();        // keyingi gapda hozirgi ekran qaytadan yuborilsin
                            n = "Hozirgina kelgan rasm o'sha paytdagi ekran (hozirgi ekran emas).\n" + n;
                        }
                    }
                    if (Asbob.oynaOchadi(hm, nom) && !n.startsWith("xato")) yakun = System.currentTimeMillis();
                    o.put(new JSONObject().put("id", x.optString("id")).put("name", nom).put("response", new JSONObject().put("result", n)));
                }
                WebSocket w = ws;
                if (w != null) w.send(new JSONObject().put("toolResponse", new JSONObject().put("functionResponses", o)).toString());
                oxirgiFaol = System.currentTimeMillis();
            } catch (Exception e) { }
        }, "kei-asbob").start();
    }

    private boolean rasmYubor(byte[] r) throws Exception {
        WebSocket w = ws;
        return w != null && w.send(new JSONObject().put("realtimeInput", new JSONObject().put("video", new JSONObject()
                .put("data", Base64.encodeToString(r, Base64.NO_WRAP)).put("mimeType", "image/jpeg"))).toString());
    }

    // "<noise>", "[laughter]" kabi belgilar yozuvga tushmasin
    static String toza(String s) { return s.replaceAll("<[^<>]{1,30}>|\\[[^\\[\\]]{1,30}\\]", " ").replaceAll("\\s+", " ").trim(); }

    private void yangiJavob() {
        if (!turnTugadi) return;
        turnTugadi = genTugadi = false;
        aytilgan = 0;
        birinchiKetdi = false;
        inglizcha = false;
        bolakBor = false;
        javobBosh = 0;
        synchronized (gBuf) { gBuf.clear(); }
    }

    // bitta o'qiladigan bo'lak: ovozi alohida oqimda yuklanadi, eshittirish esa navbat bilan
    private static final class Bolak {
        final int av; final String gap;
        final LinkedBlockingQueue<byte[]> q = new LinkedBlockingQueue<>();
        volatile boolean tugadi = false, ok = false;
        Bolak(int av, String gap) { this.av = av; this.gap = gap; }
    }

    private void bolakBer(String g) {
        if (g.isEmpty() || inglizcha) return;
        if (!(dars && uz) && !bolakBor && "en".equals(NeuronOvoz.til(g))) {
            // inglizcha javob: jonli ovozning talaffuzi yaxshi, uni o'z holicha chalamiz
            inglizcha = true;
            synchronized (gBuf) { for (byte[] b : gBuf) navbat.offer(b); gBuf.clear(); }
            return;
        }
        bolakBor = true;
        final Bolak x = new Bolak(avlod, g);
        ttsKut.incrementAndGet();
        if (gem) {
            // keyingi bo'lak oldingisini kutmasdan darhol yuklana boshlaydi
            new Thread(() -> {
                try { x.ok = GeminiOvoz.ayt(hm, x.gap, null, b -> { if (x.av != avlod || !tirik || !nr) return false; x.q.offer(b); return true; }); }
                finally { x.tugadi = true; }
            }, "kei-tts-yukla").start();
        }
        ttsNavbat.offer(x);
    }

    // tayyor bo'lgan gaplarni o'qish navbatiga beradi. Gemini TTS'da birinchi bo'lak iloji boricha erta ketadi,
    // keyingilari esa yirikroq (kunlik so'rov tejalsin va ohang bo'linmasin)
    private void jumlaKes(boolean hammasi) {
        while (true) {
            int k = -1, kam = gem ? (birinchiKetdi ? 40 : 7) : uz ? 7 : 18;
            for (int i = kam; i < jumla.length(); i++) {
                char ch = jumla.charAt(i);
                boolean oxir = i + 1 >= jumla.length();
                if (ch == '.' || ch == '!' || ch == '?' || ch == '…') {
                    if (oxir ? hammasi || (gem || uz) && !Character.isDigit(jumla.charAt(i - 1)) : Character.isWhitespace(jumla.charAt(i + 1))) { k = i; break; }
                } else if ((gem || uz) && !birinchiKetdi && ch == ',' && i >= (uz ? 9 : 14) && !oxir && Character.isWhitespace(jumla.charAt(i + 1))) { k = i; break; }
            }
            if (k < 0) break;
            String g = jumla.substring(0, k + 1).trim();
            jumla.delete(0, k + 1);
            birinchiKetdi = true;
            bolakBer(g);
        }
        if (hammasi) {
            String g = jumla.toString().trim();
            jumla.setLength(0);
            if (g.length() > 1) bolakBer(g);
        }
    }

    // javob matni kela boshlaganidan ovoz eshitilguncha ketgan vaqt (sahifada ko'rinadi)
    private void vaqtYoz() {
        long b = javobBosh;
        if (b == 0) return;
        javobBosh = 0;
        Hamroh.sp(hm).edit().putInt("ovozMs", (int) (System.currentTimeMillis() - b)).apply();
    }

    // oxirgi javob vaqti bosqichlar bo'yicha (Kei sahifasi, Ovoz bo'limi)
    private void olchov() {
        long g = gapOxiri, m = modelBosh;
        if (g == 0 || m == 0) return;
        long now = System.currentTimeMillis(), t = matnBosh > 0 ? matnBosh : m;
        gapOxiri = modelBosh = matnBosh = 0;
        if (now - g > 60000) return;
        Hamroh.sp(hm).edit().putString("vaqt", "jonli " + (m - g) + " " + (t - m) + " " + (now - t)).apply();
    }

    private void ttsIsh() {
        while (tirik) {
            Bolak x;
            try { x = ttsNavbat.poll(200, TimeUnit.MILLISECONDS); } catch (InterruptedException e) { break; }
            if (x == null) continue;
            try {
                final int av = x.av;
                final String gap = x.gap;
                if (av != avlod) continue;
                boolean ok;
                if (gem) {
                    while (tirik && av == avlod) {
                        boolean oxiri = x.tugadi;      // avval belgi, keyin navbat: oxirgi bo'lak tushib qolmasin
                        byte[] b = x.q.poll(oxiri ? 0 : 40, TimeUnit.MILLISECONDS);
                        if (b != null) { vaqtYoz(); navbatga(b); }
                        else if (oxiri) break;
                    }
                    ok = x.ok;
                } else if (uz) {
                    GeminiOvoz.Oqim oq = b -> { if (av != avlod || !tirik) return false; vaqtYoz(); navbatga(b); return true; };
                    ok = dars ? darsAyt(gap, av, oq) : UzOvoz.ayt(hm, gap, oq);
                } else {
                    byte[] pcm = NeuronOvoz.ayt(hm, gap);
                    ok = pcm != null && pcm.length > 0;
                    if (ok && av == avlod) { vaqtYoz(); navbatga(pcm); }
                }
                if (av != avlod || !tirik) continue;
                if (ok) { aytilgan += gap.length(); continue; }
                // alohida ovoz ishlamadi: shu suhbatda jonli ovozga qaytamiz
                if (nr) {
                    nr = false;
                    Hamroh.sp(hm).edit().putString("xato", "Aniq talaffuzli ovoz: " + (uz ? UzOvoz.oxirgiXato : gem ? GeminiOvoz.oxirgiXato : NeuronOvoz.oxirgiXato)).apply();
                    bosh();
                    // javobning o'qilgan qismini taxminan tashlab, qolganini jonli ovozda beramiz
                    int jami; synchronized (uM) { jami = Math.max(1, uM.length()); }
                    if (turnTugadi) jami = Math.max(jami, aytilgan + gap.length());
                    double ulush = Math.min(1.0, aytilgan / (double) jami);
                    synchronized (gBuf) {
                        long hajm = 0, otdi = 0;
                        for (byte[] b : gBuf) hajm += b.length;
                        for (byte[] b : gBuf) { if (otdi >= hajm * ulush) navbat.offer(b); otdi += b.length; }
                        gBuf.clear();
                    }
                }
            } catch (InterruptedException e) { break; }
            finally { ttsKut.decrementAndGet(); }
        }
    }

    // darsda gap ichidagi inglizcha misollar inglizcha ovozda, qolgani telefon ovozida o'qiladi
    private boolean darsAyt(String gap, int av, GeminiOvoz.Oqim oq) {
        java.util.List<String[]> q = Talaffuz.bol(gap);
        java.util.List<java.util.concurrent.FutureTask<byte[]>> en = new java.util.ArrayList<>();
        for (String[] x : q) {
            java.util.concurrent.FutureTask<byte[]> f = "en".equals(x[0]) ? new java.util.concurrent.FutureTask<>(() -> Talaffuz.ingliz(hm, x[1])) : null;
            if (f != null) new Thread(f, "kei-en").start();
            en.add(f);
        }
        for (int i = 0; i < q.size(); i++) {
            if (av != avlod || !tirik) return true;
            byte[] b = null;
            if (en.get(i) != null) try { b = en.get(i).get(6, TimeUnit.SECONDS); } catch (Exception e) { }
            if (b != null) { oq.keldi(b); continue; }
            if (!UzOvoz.ayt(hm, q.get(i)[1], oq)) return false;
        }
        return true;
    }

    private void navbatga(byte[] pcm) {
        for (int i = 0; i < pcm.length; i += 4800) {
            int n = Math.min(4800, pcm.length - i);
            byte[] b = new byte[n]; System.arraycopy(pcm, i, b, 0, n);
            navbat.offer(b);
        }
        oxirgiFaol = System.currentTimeMillis();
    }

    private void bosh() {
        java.util.List<Bolak> o = new java.util.ArrayList<>();
        ttsNavbat.drainTo(o);
        if (!o.isEmpty()) ttsKut.addAndGet(-o.size());
    }

    private void tozalaOvoz() {
        avlod++;
        if (gem) GeminiOvoz.toxtat();
        bosh();
        synchronized (jumla) { jumla.setLength(0); }
        navbat.clear();
        AudioTrack a = at;
        if (a != null) try { a.pause(); a.flush(); a.play(); } catch (Exception e) { }
    }

    // mikrofon va karnay oqimlari
    private void ishgaTushir(String birinchiGap) {
        tirik = true;
        gem = GeminiOvoz.yoniq(hm);
        uz = UzOvoz.yoniq(hm);
        nr = gem || uz || NeuronOvoz.yoniq(hm);
        boshi = oxirgiFaol = System.currentTimeMillis();
        Boshqar.yangiSuhbat();
        Ekran.unut();       // salomlashishda rasm yo'q: birinchi rasm Gojo gapira boshlaganda ketadi
        try {
            int min = AudioTrack.getMinBufferSize(24000, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT);
            at = new AudioTrack(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANT).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build(),
                    new AudioFormat.Builder().setSampleRate(24000).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build(),
                    Math.max(min, 24000), AudioTrack.MODE_STREAM, AudioManager.AUDIO_SESSION_ID_GENERATE);
            at.play();
        } catch (Exception e) { at = null; }
        new Thread(this::karnay, "kei-karnay").start();
        Ovozim.bekor();
        Ovozim.isit(hm);
        new Thread(this::mikrofon, "kei-mik").start();
        if (nr) new Thread(this::ttsIsh, "kei-tts").start();
        if (birinchiGap != null) matnYubor(birinchiGap);
    }

    private boolean matnYubor(String m) {
        WebSocket w = ws;
        try {
            return w != null && w.send(new JSONObject().put("clientContent", new JSONObject()
                    .put("turns", new JSONArray().put(new JSONObject().put("role", "user").put("parts", new JSONArray().put(new JSONObject().put("text", m)))))
                    .put("turnComplete", true)).toString());
        } catch (Exception e) { return false; }
    }

    // ekrandagi tugma bosilgani haqida xabar
    void bildir(String m) { if (tirik) { oxirgiFaol = System.currentTimeMillis(); matnYubor(m); } }

    // dars sahifasidan xabar: Kei hozirgi gapini to'xtatib, shunga javob beradi
    boolean xabar(String m) {
        if (!tirik) return false;
        jim();
        mikYop();
        oxirgiFaol = System.currentTimeMillis();
        return matnYubor(m);
    }

    // gapirayotgan bo'lsa jim qiladi (qolgan ovozi ham tashlanadi)
    void jim() {
        if (!turnTugadi && !genTugadi) { tashla = true; tashlaVaqt = System.currentTimeMillis(); }
        tozalaOvoz();
        synchronized (gBuf) { gBuf.clear(); }
        modelGapir = false;
        hm.ogDaraja(0);
        oxirgiFaol = System.currentTimeMillis();
    }

    boolean mikOchiq() { return !dars || System.currentTimeMillis() < mikGacha && System.currentTimeMillis() > tanishBand; }
    void mikOch(int ms) { oxirgiFaol = System.currentTimeMillis(); mikGacha = Math.max(mikGacha, oxirgiFaol + ms); }
    void mikYop() { mikGacha = 0; }
    boolean gapiryapti() { return modelGapir; }

    private void karnay() {
        while (tirik) {
            try {
                byte[] b = navbat.poll(120, TimeUnit.MILLISECONDS);
                AudioTrack a = at;
                if (b != null && a != null) {
                    long q = 0; int n = 0;
                    for (int i = 0; i + 1 < b.length; i += 2) { int v = (short) ((b[i] & 0xFF) | (b[i + 1] << 8)); q += (long) v * v; n++; }
                    if (n > 0) hm.ogDaraja(Math.sqrt(q / (double) n) / 32768.0 * 5.0);
                    a.write(b, 0, b.length);
                    olchov();
                    oxirgiOvoz = System.currentTimeMillis();
                } else if (modelGapir && turnTugadi && navbat.isEmpty() && ttsKut.get() <= 0 && System.currentTimeMillis() - oxirgiOvoz > 350) {
                    modelGapir = false;
                    hm.ogDaraja(0);
                    oxirgiFaol = System.currentTimeMillis();
                    if (yakun > 0) { tugat(null); break; }
                    if (dars) { mikOch(9000); hm.jonliHolat(Hamroh.TINCH); } else hm.jonliHolat(Hamroh.TINGLAYAPTI);
                }
                long now = System.currentTimeMillis();
                if (yakun > 0 && !modelGapir && now - yakun > 7000) { tugat(null); break; }
                if (!modelGapir && now - oxirgiFaol > (dars ? 75000 : ingliz ? 50000 : SUKUT_MS)) { tugat(null); break; }
                if (now - boshi > MAKS_MS && !modelGapir && (!dars || now > mikGacha + 4000)) { tugat(null); break; }
            } catch (InterruptedException e) { break; }
        }
    }

    private void mikrofon() {
        try {
            int sr = 16000;
            int min = AudioRecord.getMinBufferSize(sr, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
            // VOICE_COMMUNICATION ba'zi telefonlarda (Xiaomi) musiqa ovozini o'chirib qo'yadi, shuning uchun VOICE_RECOGNITION
            ar = new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, sr, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, Math.max(min, sr));
            if (ar.getState() != AudioRecord.STATE_INITIALIZED) { tugat("Mikrofon ochilmadi"); return; }
            try { if (android.media.audiofx.AcousticEchoCanceler.isAvailable()) android.media.audiofx.AcousticEchoCanceler.create(ar.getAudioSessionId()).setEnabled(true); } catch (Throwable e) { }
            try { if (android.media.audiofx.NoiseSuppressor.isAvailable()) android.media.audiofx.NoiseSuppressor.create(ar.getAudioSessionId()).setEnabled(true); } catch (Throwable e) { }
            ar.startRecording();
            byte[] b = new byte[1280];          // 40 ms
            byte[] jim = new byte[1280];
            double fon = 300;
            int gapli = 0, sokin = 0;           // ketma-ket bo'laklar: gap va undan keyingi jimlik
            java.util.ArrayDeque<byte[]> oldin = new java.util.ArrayDeque<>();
            boolean ochiq = true;               // dars rejimida: mikrofon hozir yozyaptimi
            // "Faqat mening ovozim": boshqa odam yoki televizor ovozi serverga umuman ketmaydi
            Ovozim.Darvoza dv = Ovozim.yoniq(hm) ? new Ovozim.Darvoza(hm) : null;
            long begonaAytildi = 0;
            while (tirik) {
                if (dars) {
                    boolean kerak = mikOchiq() && !modelGapir;
                    if (kerak != ochiq) {
                        ochiq = kerak;
                        gapli = sokin = 0; oldin.clear();
                        hm.darsMik(kerak);
                        if (kerak) { ar.startRecording(); if (ar.getRecordingState() != AudioRecord.RECORDSTATE_RECORDING) { ar.stop(); ochiq = false; Thread.sleep(300); continue; } }
                        else {
                            ar.stop();
                            WebSocket w = ws;       // gap tugaganini server ham bilsin
                            if (w != null) for (int i = 0; i < 25; i++) yubor(w, jim, jim.length);
                        }
                    }
                    if (!ochiq) { Thread.sleep(50); continue; }
                } else if (!ochiq) { ar.startRecording(); ochiq = true; }
                int n = ar.read(b, 0, b.length);
                if (n <= 0) break;
                long q = 0; int k = 0;
                for (int i = 0; i + 1 < n; i += 2) { int v = (short) ((b[i] & 0xFF) | (b[i + 1] << 8)); q += (long) v * v; k++; }
                double rms = k > 0 ? Math.sqrt(q / (double) k) : 0;
                // Kei gapirayotganda o'z ovozini eshitib qolmasligi uchun jimlik yuboriladi
                byte[] yubor = modelGapir ? jim : b;
                boolean qayta = false;
                java.util.List<byte[]> dvChiq = null;
                boolean begona = false;
                if (dv != null) {
                    if (modelGapir) dv.tozala();
                    else {
                        int eski = dv.holat;
                        dvChiq = dv.qadam(java.util.Arrays.copyOf(b, n), rms > Math.max(fon * 1.8, 230));
                        begona = dv.holat == Ovozim.YOPIQ;
                        if (dv.holat == Ovozim.OCHIQ && eski != Ovozim.OCHIQ && gapli >= 8) Boshqar.ovozKeldi();
                        if (begona && eski != Ovozim.YOPIQ && System.currentTimeMillis() - begonaAytildi > 20000) { begonaAytildi = System.currentTimeMillis(); hm.izohKorsat("Bu ovoz seniki emasga o'xshadi, eshitmadim", 3000); }
                    }
                }
                boolean meniki = dv == null || dv.holat == Ovozim.OCHIQ;
                if (modelGapir) { gapli = sokin = 0; oldin.clear(); }
                else {
                    // fon shovqini: tez pasayadi, sekin ko'tariladi (ko'cha yoki ventilyator ovoziga ham moslashadi)
                    boolean gapda = gapli >= 4 && sokin <= 10;        // gap ichida pastroq ovoz ham gap hisoblanadi
                    boolean baland = rms > (gapda ? Math.max(fon * 1.7, 220) : Math.max(fon * 2.5, 400));
                    fon = rms < fon ? fon * 0.8 + rms * 0.2 : Math.min(rms, fon * 1.005);
                    if (baland) {
                        if (!begona) oxirgiFaol = System.currentTimeMillis();     // begona gap suhbatni ochiq ushlab turmaydi
                        gapli++;
                        if (dars && gapli >= 4 && !begona) mikOch(5000);     // gapirib turganda yopilib qolmasin
                        qayta = sokin > 10;     // jimlikdan keyin gap davom etdi: so'z boshi kesilmasin
                        sokin = 0;
                        if (gapli >= 4 && modelBosh == 0 && !begona) gapOxiri = oxirgiFaol;
                        if (gapli == 8 && meniki) Boshqar.ovozKeldi();      // yozuvi kechikib kelsa ham, Gojo gapirgani aniq
                        if (gapli >= 4 && meniki && oxirgiFaol - ekranVaqt > 4000) ekranYubor();
                    } else if (gapli >= 4) {
                        // gapdan keyingi shovqin o'rniga toza jimlik ketadi: server gap tugaganini darhol tushunadi
                        if (++sokin > 10) yubor = jim;
                        if (sokin > 45) { gapli = sokin = 0; }
                    } else if (++sokin > 10) { gapli = sokin = 0; }
                }
                WebSocket w = ws;
                if (w == null) break;
                if (dv != null && !modelGapir) {
                    if (dvChiq == null) { yubor(w, jim, n); oldin.clear(); continue; }
                    if (dvChiq.size() > 1) { for (byte[] o : dvChiq) yubor(w, o, o.length); oldin.clear(); continue; }
                }
                if (qayta) for (byte[] o : oldin) yubor(w, o, o.length);
                oldin.addLast(java.util.Arrays.copyOf(b, n));
                if (oldin.size() > 4) oldin.pollFirst();
                yubor(w, yubor, n);
            }
        } catch (Exception e) { }
        finally { AudioRecord a = ar; ar = null; if (a != null) try { a.stop(); a.release(); } catch (Exception e) { } }
    }

    // Gojo gapira boshlaganda (uzoq gapirsa, har 4 soniyada) ekranning bitta rasmini yuboradi
    private void ekranYubor() {
        if (!ekran || !ekranBand.compareAndSet(false, true)) return;
        ekranVaqt = System.currentTimeMillis();
        new Thread(() -> {
            try {
                byte[] j = Ekran.yangi();      // ekran o'zgarmagan bo'lsa, qayta yuborilmaydi (javob sekinlashmasin)
                WebSocket w = ws;
                if (j != null && tirik && w != null) w.send(new JSONObject().put("realtimeInput", new JSONObject().put("video", new JSONObject()
                        .put("data", Base64.encodeToString(j, Base64.NO_WRAP)).put("mimeType", "image/jpeg"))).toString());
            } catch (Exception e) { }
            finally { ekranBand.set(false); }
        }, "kei-ekran").start();
    }

    private static void yubor(WebSocket w, byte[] b, int n) throws Exception {
        w.send(new JSONObject().put("realtimeInput", new JSONObject().put("audio", new JSONObject()
                .put("data", Base64.encodeToString(b, 0, n, Base64.NO_WRAP)).put("mimeType", "audio/pcm;rate=16000"))).toString());
    }

    // Kei bosilganda: gapirayotgan bo'lsa jim bo'ladi, aks holda suhbat tugaydi
    void bosildi() {
        if (modelGapir) { jim(); hm.jonliHolat(Hamroh.TINGLAYAPTI); }
        else tugat(null);
    }

    void tugat(String sabab) {
        if (!tirik && ws == null) return;
        boolean edi = tirik;
        tirik = false;
        String sen, u;
        synchronized (senM) { sen = toza(senM.toString()); senM.setLength(0); }
        synchronized (uM) { u = toza(uM.toString()); uM.setLength(0); }
        if (!sen.isEmpty() || !u.isEmpty()) hm.jonliMatn(sen.isEmpty() ? null : sen, u);
        yop();
        if (edi) hm.jonliTugadi(sabab);
    }

    private void yop() {
        UzOvoz.keyinBoshat();
        WebSocket w = ws; ws = null;
        if (w != null) try { w.close(1000, null); } catch (Exception e) { }
        navbat.clear();
        AudioTrack a = at; at = null;
        if (a != null) try { a.pause(); a.flush(); a.release(); } catch (Exception e) { }
        if (cl != null) try { cl.dispatcher().executorService().shutdown(); } catch (Exception e) { }
    }
}
