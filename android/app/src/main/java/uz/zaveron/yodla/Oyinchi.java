package uz.zaveron.yodla;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.pm.ServiceInfo;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.Image;
import android.media.ImageReader;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.os.Build;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.TextView;
import android.widget.Toast;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;
import java.util.ArrayDeque;
import java.util.Locale;

/**
 * Kei The Spike'da: ekranni sekundiga ~30 marta ko'radi (kadrlar faqat xotirada, hech qayerga yuborilmaydi).
 *  KUZAT: Gojo o'ynaydi, Kei qarab o'rganadi, hech narsa bosmaydi;
 *  MASHQ: faqat podacha va oddiy zarba, har urishdan keyin o'zini to'g'rilaydi;
 *  TAQLID: Gojo bitta usulni ko'rsatadi, Kei takrorlaydi, Gojo ✓ yoki ✗ qo'yadi;
 *  OYNA:  Kei Qulf xizmati orqali barmoq o'rniga bosadi.
 * O'rgangani (faqat raqamlar va personaj ismlari) telefondagi faylda turadi. Faqat shu o'yin ochiq turganda ishlaydi.
 */
public class Oyinchi extends Service implements OyinMiya.Barmoq, Barmoqlar.Uzildi {
    static volatile Oyinchi men;
    static final int TOXTA = 0, KUZAT = 1, OYNA = 2, MASHQ = 3, TAQLID = 4;
    static volatile int rejim; static volatile boolean oynayapti;      // oynayapti: ekranga qarab turibdi (KUZAT yoki OYNA)
    private static volatile int niyat = OYNA;                           // ruxsatdan keyin qaysi rejim
    static volatile String hisobot = "";
    static String sinovPaket = null;             // faqat sinov ilovasi uchun

    private final Handler h = new Handler(Looper.getMainLooper());
    private HandlerThread oqim; private Handler oh;
    private MediaProjection pr; private VirtualDisplay vd; private ImageReader ir;
    private OyinMiya miya; private Barmoqlar qol; private OyinTajriba taj; private volatile OyinOqi oqi; private volatile boolean yopildi; private long saqT;
    private String paket; private TextView tugma; private WindowManager.LayoutParams lp; private WindowManager wm;
    private OyinPanel panel; private OyinVideo video; private Thread soat; private int oxBosqich;
    private volatile OyinTaqlid taqlid;
    private float mas = 1, sx, sy;               // kadr -> ekran
    private volatile boolean uzilgan; private long oxUzil, chetda, pauza;
    private int kadrlar, podachalar, zarbalar, bloklar, qabullar; private double t0, ms, kech; private boolean ishladi;
    private final ArrayDeque<String> jurnal = new ArrayDeque<>();
    private double hozir, holT;

    // ---- tashqaridan ----
    static String oyinPaket(Context c) {
        if (sinovPaket != null) return sinovPaket;
        PackageManager pm = c.getPackageManager();
        String t = null; int eng = 0;
        for (ResolveInfo r : pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)) {
            String n = String.valueOf(r.loadLabel(pm)).toLowerCase(Locale.ROOT), p = r.activityInfo.packageName.toLowerCase(Locale.ROOT);
            int b = n.startsWith("the spike") ? 3 : n.contains("spike") && (n.contains("volley") || n.contains("cross")) ? 2 : p.contains("thespike") ? 1 : 0;
            if (b > eng) { eng = b; t = r.activityInfo.packageName; }
        }
        return t;
    }
    static Intent oyinNiyat(Context c) { String p = oyinPaket(c); return p == null ? null : c.getPackageManager().getLaunchIntentForPackage(p); }
    static boolean oyindami(Context c) { String p = oyinPaket(c); return p != null && ochiqmi(p); }
    private static boolean ochiqmi(String p) { return p.equals(Qulf.joriyIlova) || p.equals(Boshqar.oldinda()); }

    /** "" = boshlandi (yoki ruxsat oynasi chiqdi), aks holda nima yetishmasligi. */
    static String boshla(Context c) { return boshla(c, OYNA); }
    static String boshla(Context c, int r) {
        if (Build.VERSION.SDK_INT < 26) return "xato: bu telefonda ishlamaydi";
        Qulf q = Qulf.men;
        if (q == null) return "xato: avval \"Yodla qulfi\" maxsus imkoniyati yoqilishi kerak (Kei, Sozlash, Telefon)";
        if (!Boshqar.imoBor(q)) return "xato: Yodla qulfi xizmatini bir marta o'chirib yoqish kerak";
        if (q.qulfda()) return "xato: hozir dars yoki uyqu vaqti, o'yin keyin";
        if (oyinPaket(c) == null) return "xato: telefonda The Spike topilmadi";
        Oyinchi x = men;
        if (x != null && x.pr != null) {
            if (!oyindami(c)) try { c.startActivity(oyinNiyat(c).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); } catch (Exception e) { }
            x.h.postDelayed(() -> x.oyna(r), oyindami(c) ? 0 : 1500);
            return "";
        }
        niyat = r;
        try { c.startActivity(new Intent(c, OyinRuxsat.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION)); }
        catch (Exception e) { return "xato: ruxsat oynasi ochilmadi"; }
        return "";
    }
    static void toxta(boolean butunlay) {
        Oyinchi x = men;
        if (x != null) x.h.post(() -> { if (butunlay) x.stopSelf(); else x.oyna(TOXTA); });
    }

    // ---- xizmat ----
    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent i, int f, int id) {
        if (i == null) { stopSelf(); return START_NOT_STICKY; }
        men = this;
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        nm.createNotificationChannel(new NotificationChannel("oyin", "Kei o'yinda", NotificationManager.IMPORTANCE_LOW));
        Notification n = new Notification.Builder(this, "oyin").setSmallIcon(android.R.drawable.ic_media_play)
                .setContentTitle("Kei The Spike'da").setContentText("Chiqarish: o'yindagi yumaloq tugmani bosib tur").setOngoing(true).build();
        try {
            if (Build.VERSION.SDK_INT >= 29) startForeground(77, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION); else startForeground(77, n);
            Intent d = i.getParcelableExtra("d");
            pr = ((MediaProjectionManager) getSystemService(MEDIA_PROJECTION_SERVICE)).getMediaProjection(i.getIntExtra("kod", 0), d);
            pr.registerCallback(new MediaProjection.Callback() { @Override public void onStop() { h.post(() -> { if (!yopildi) { xabar("Boshqa ekran yozuvi Kei'ning ko'zini yopdi. Video kerak bo'lsa Kei'ning 🎥 tugmasini bos"); hisobot = "Boshqa ekran yozuvi yoqilgani uchun to'xtadi. Video uchun Kei panelidagi 🎥 ni bos."; } stopSelf(); }); } }, h);
            tayyorla();
        } catch (Throwable e) {
            hisobot = "Boshlanmadi: " + e.getClass().getSimpleName() + " " + e.getMessage();
            stopSelf(); return START_NOT_STICKY;
        }
        return START_NOT_STICKY;
    }

    private void tayyorla() {
        paket = oyinPaket(this); pauza = System.currentTimeMillis();
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        DisplayMetrics d = new DisplayMetrics(); wm.getDefaultDisplay().getRealMetrics(d);
        float en = Math.max(d.widthPixels, d.heightPixels), bo = Math.min(d.widthPixels, d.heightPixels);
        mas = Math.max(en / OyinKoz.W, bo / OyinKoz.H);                 // rasm ichiga to'liq sig'adi, chetida bo'sh joy qolishi mumkin
        sx = (en - OyinKoz.W * mas) / 2; sy = (bo - OyinKoz.H * mas) / 2;
        tozala1(this); taj = new OyinTajriba();
        taj.oqi(matn(fayl(this)), false); taj.ozgardi = false;
        miya = new OyinMiya(this, taj); qol = new Barmoqlar(this);
        new Thread(() -> {                                              // ism o'qiydigan model yarim soniyacha yuklanadi
            try (java.io.InputStream in = getAssets().open("oyin_oqi.onnx")) {
                OyinJamoa j = miya.jamoa; OyinOqi o = new OyinOqi(baytlar(in), j::oqildi); oqi = o; j.oquvchi(o); if (yopildi) o.close();
            } catch (Throwable e) { yoz("ism o'qigich ochilmadi: " + e); }
        }, "oyin-model").start();
        oqim = new HandlerThread("oyin", android.os.Process.THREAD_PRIORITY_DISPLAY); oqim.start(); oh = new Handler(oqim.getLooper());
        OyinTaqlid tq = new OyinTaqlid(miya, new OyinTaqlid.Qol() {
            public void yur(int d) { Oyinchi.this.yur(d); }
            public void bos(int k, double s) { Oyinchi.this.bos(k, s); }
            public void ushla(int k) { Oyinchi.this.ushla(k); }
            public void qoy() { Oyinchi.this.qoy(); }
        });
        String us = matn(usulFayl(this)); if (!us.isEmpty()) tq.oqi(us); taqlid = tq;
        soat = new Thread(() -> {                                       // bosish vaqti kadrga bog'liq bo'lmasin
            android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_URGENT_DISPLAY);
            while (!yopildi) { boolean b = rejim == TAQLID && tq.ishdami(); if (b) tq.tik(System.nanoTime() / 1e9); try { Thread.sleep(b ? 3 : 30); } catch (InterruptedException e) { return; } }
        }, "oyin-soat"); soat.start();
        ir = ImageReader.newInstance(OyinKoz.W, OyinKoz.H, PixelFormat.RGBA_8888, 3);
        ir.setOnImageAvailableListener(this::kadr, oh);
        vd = pr.createVirtualDisplay("kei-oyin", OyinKoz.W, OyinKoz.H, 240, DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, null, null, oh);
        tugmaQoy();
        h.postDelayed(() -> oyna(niyat), 1200);
        h.postDelayed(qara, 1000);
    }

    private int oxRejim = OYNA, oxOyin = OYNA;
    private void oyna(int r) {
        if (vd == null || r == rejim) return;
        if (r != TOXTA && Qulf.men != null && Qulf.men.qulfda()) { xabar("Hozir dars yoki uyqu vaqti"); return; }
        final int old = rejim; rejim = r; oynayapti = r != TOXTA; pauza = System.currentTimeMillis(); chetda = 0;
        if (r != TOXTA) oxRejim = r; if (r >= OYNA) oxOyin = r;
        if (old >= OYNA) { qol.joystik(false, 0, 0, 0, 0); qol.qoy(); }
        if (old == TAQLID) taqlid.toxta();
        if (r == TOXTA) { if (video != null) video.toxta(); vd.setSurface(null); oh.post(() -> { yozib(); saqla(); }); }
        else {
            oh.post(() -> {                                              // miya bilan faqat o'z oqimida ishlaymiz
                if (old == TOXTA) { miya.yangi(); kadrlar = 0; ms = kech = 0; t0 = 0; ishladi = false; } else { miya.uzildi(); }
                miya.kuzat = r == KUZAT || r == TAQLID; miya.mashq = r == MASHQ; miya.taqlid = r == TAQLID ? taqlid : null; yoz(r == KUZAT ? "--- kuzataman" : r == MASHQ ? "--- mashq" : r == TAQLID ? "--- usul" : "--- o'ynayman"); if (old != TOXTA) saqla();
            });
            if (old == TOXTA) vd.setSurface(ir.getSurface());
            if (r != TAQLID) xabar(r == KUZAT ? "👁 Sen o'yna, men qarab o'rganaman" : r == MASHQ ? "🎯 Podacha mashq qilaman" : "🏐 Men o'ynayman");
        }
        if ((old != TOXTA) != oynayapti) Hamroh.oyinda(oynayapti);
        if (tugma != null) { tugma.setText(r == KUZAT ? "👁" : r == MASHQ ? "🎯" : r == OYNA ? "🏐" : "▶"); tugma.setAlpha(r != TOXTA ? .6f : .95f); }
        panelQoy(r == TAQLID);
    }

    // ---- usul o'rgatish ----
    static java.io.File usulFayl(Context c) { return new java.io.File(c.getFilesDir(), "oyin_usul.txt"); }
    private void panelQoy(boolean bor) {
        if (!bor) { if (panel != null) panel.yop(); panel = null; OyinKoz.panelX = OyinKoz.panelY = 0; h.removeCallbacks(panelYangi); return; }
        if (panel != null || Qulf.men == null) return;
        try { panel = new OyinPanel(Qulf.men, this::panelBos); } catch (Exception e) { yoz("panel " + e); return; }
        OyinKoz.panelX = Math.round((panel.en - sx) / mas); OyinKoz.panelY = Math.round((panel.boy - sy) / mas);
        if (tugma != null) tugma.setVisibility(android.view.View.GONE);
        h.post(panelYangi);
    }
    private final Runnable panelYangi = new Runnable() {
        @Override public void run() {
            OyinTaqlid q = taqlid; if (panel == null || q == null) return;
            panel.korsat(q.bosqich, q.xabar, video != null && video.yoniqmi()); h.postDelayed(this, 60);
        }
    };
    private void panelBos(int a) {
        OyinTaqlid q = taqlid; double t = System.nanoTime() / 1e9;
        if (a == OyinPanel.QAYTA) { q.korsatish(); yoz("qayta ko'rsatadi"); }
        else if (a == OyinPanel.BOSHLA) q.boshla(t);
        else if (a == OyinPanel.TOXTA) q.toxta();
        else if (a == OyinPanel.HA || a == OyinPanel.YOQ) { q.baho(a == OyinPanel.HA, t); yoz((a == OyinPanel.HA ? "✓ " : "✗ ") + q.xabar); usulSaqla(); }
        else if (a == OyinPanel.VIDEO) videoBos();
        else if (a == OyinPanel.CHIQ) { xabar("Kei o'yindan chiqdi"); stopSelf(); }
    }
    private void videoBos() {
        if (video != null && video.yoniqmi()) { video.toxta(); return; }
        final OyinVideo[] o = {null}; o[0] = new OyinVideo(this, s -> h.post(() -> { yoz(s + " " + o[0].xato); if (video == o[0]) video = null; Toast.makeText(getApplicationContext(), s, Toast.LENGTH_LONG).show(); }));
        if (o[0].boshla()) video = o[0]; else { yoz("video " + o[0].xato); xabar("Video boshlanmadi"); }
    }
    private void usulSaqla() {
        OyinTaqlid q = taqlid; if (q == null || !q.ozgardi) return; String s = q.matn(); java.io.File f = usulFayl(this), v = new java.io.File(getFilesDir(), "oyin_usul.yangi");
        if (s.isEmpty()) return; try { java.nio.file.Files.write(v.toPath(), s.getBytes("UTF-8")); if (!v.renameTo(f)) yoz("usul saqlanmadi"); } catch (Exception e) { yoz("usul saqlanmadi " + e); }
    }
    /** "" = hali usul yo'q, aks holda "bosishlar|✓|✗". */
    static String usul(Context c) {
        Oyinchi x = men; OyinTaqlid q = x == null ? null : x.taqlid;
        if (q == null) { q = new OyinTaqlid(null, null); if (!q.oqi(matn(usulFayl(c)))) return ""; }
        return q.bormi() ? q.usul.size() + "|" + q.tasdiq + "|" + q.rad : "";
    }
    /** Gojo eski o'rganganlari o'chsin degan (26-dekabr): shu versiyada bir marta. */
    static void tozala1(Context c) {
        android.content.SharedPreferences p = c.getSharedPreferences("oyin", MODE_PRIVATE); if (p.getInt("toza", 0) >= 1) return;
        fayl(c).delete(); if (!fayl(c).exists()) p.edit().putInt("toza", 1).apply();
    }

    // ---- o'rgangani ----
    static java.io.File fayl(Context c) { return new java.io.File(c.getFilesDir(), "oyin_tajriba.txt"); }
    private static String matn(java.io.File f) { try { return f.exists() ? new String(java.nio.file.Files.readAllBytes(f.toPath()), "UTF-8") : ""; } catch (Exception e) { return ""; } }
    private static byte[] baytlar(java.io.InputStream in) throws java.io.IOException { java.io.ByteArrayOutputStream b = new java.io.ByteArrayOutputStream(1 << 20); byte[] x = new byte[65536]; int n; while ((n = in.read(x)) > 0) b.write(x, 0, n); return b.toByteArray(); }
    private void saqla() {
        if (taj == null || !taj.ozgardi) return; taj.ozgardi = false; saqT = System.currentTimeMillis(); final String s = taj.yoz(false); final java.io.File f = fayl(this), v = new java.io.File(getFilesDir(), "oyin_tajriba.yangi");
        try { java.nio.file.Files.write(v.toPath(), s.getBytes("UTF-8")); if (!v.renameTo(f)) taj.ozgardi = true; } catch (Exception e) { yoz("saqlanmadi " + e); }
    }
    /** Kei sahifasi uchun: nechta harakat o'rgandi va raqiblar haqida nima biladi. */
    static String bilim(Context c) {
        tozala1(c); Oyinchi x = men; OyinTajriba t = x == null ? null : x.taj;
        if (t == null) { t = new OyinTajriba(); t.oqi(matn(fayl(c)), false); }
        return t.tarif();
    }
    static void unut(Context c) {
        Oyinchi x = men; if (x != null && x.taj != null) { x.taj.unut(); x.taj.ozgardi = false; }
        if (x != null && x.taqlid != null) x.taqlid.unut();
        fayl(c).delete(); usulFayl(c).delete();
    }
    /** Xatoni topish uchun oxirgi o'yin yozuvi (faqat matn). */
    static String jurnal(Context c) { String s = matn(new java.io.File(c.getFilesDir(), "oyin.txt")); int i = s.indexOf('\n'); return s.length() < 24000 || i < 0 ? s : s.substring(0, i + 1) + "...\n" + s.substring(s.length() - 23000); }

    private void kadr(ImageReader r) {
        Image im = null;
        try {
            im = r.acquireLatestImage();
            if (im == null || !oynayapti) return;
            long n0 = System.nanoTime(), ts = im.getTimestamp();
            if (ts <= 0 || Math.abs(n0 - ts) > 400_000_000L) ts = n0 - 20_000_000L;
            Image.Plane pl = im.getPlanes()[0];
            ByteBuffer b = pl.getBuffer().order(ByteOrder.LITTLE_ENDIAN); IntBuffer ib = b.asIntBuffer();
            int st = pl.getRowStride() / 4, W = OyinKoz.W, H = OyinKoz.H; int[] p = miya.koz.p;
            for (int y = 0; y < H; y++) { ib.position(y * st); ib.get(p, y * W, W); }
            for (int i = 0; i < p.length; i++) { int c = p[i]; p[i] = (c & 255) << 16 | c & 0xff00 | c >> 16 & 255; }
            if (uzilgan) { uzilgan = false; miya.uzildi(); }
            hozir = ts / 1e9; if (t0 == 0) t0 = hozir;
            synchronized (miya) { miya.kadr(hozir); }
            OyinTaqlid tq = taqlid; OyinVideo vi = video;
            if (rejim == TAQLID && tq.bosqich != oxBosqich) {
                oxBosqich = tq.bosqich; if (oxBosqich == OyinTaqlid.TAYYOR || oxBosqich == OyinTaqlid.BAHO) { yoz(tq.xabar); yoz(tq.batafsil()); }
                if (tq.ozgardi) usulSaqla();
            }
            if (vi != null) vi.kadr(p, hozir, miya, rejim == TAQLID ? tq.xabar : miya.holatMatn());
            double q = (System.nanoTime() - n0) / 1e6, k = (System.nanoTime() - ts) / 1e9;
            kadrlar++; ms += (q - ms) * (kadrlar < 20 ? .2 : .03); kech += (k - kech) * (kadrlar < 20 ? .2 : .03);
            if (miya.olchangan < 0) miya.kechik = Math.max(.03, Math.min(.16, kech + .03));     // ko'rish kechikishi + barmoq bo'lagi
            if (miya.holat != 0) ishladi = true;
            if (hozir - holT > 1.5 && miya.holat != 0) { holT = hozir; yoz(miya.holatMatn()); }
            if (miya.kuzat && taj.ozgardi && System.currentTimeMillis() - saqT > 60000) saqla();
            if (hozir - Math.max(t0, miya.oxHolat) > (rejim == TAQLID ? 600 : 150)) h.post(() -> { if (oynayapti) { oyna(TOXTA); xabar(ishladi ? "O'yin tugadi shekilli, to'xtadim 🏐" : "O'yin maydonini ko'rmayapman, match ichida ▶ ni bos"); } });
        } catch (Throwable e) { yoz("xato " + e); }
        finally { if (im != null) im.close(); }
    }

    private final Runnable qara = new Runnable() {
        @Override public void run() {
            long now = System.currentTimeMillis();
            if (Qulf.men == null || Qulf.men.qulfda()) { stopSelf(); return; }
            boolean shu = paket != null && ochiqmi(paket);
            if (shu) chetda = 0; else if (chetda == 0) chetda = now;
            if (!shu && oynayapti && now - chetda > 2500) oyna(TOXTA);
            if (tugma != null) tugma.setVisibility(shu && panel == null ? android.view.View.VISIBLE : android.view.View.GONE);
            if (panel != null) panel.korin(shu);
            if (!oynayapti && now - pauza > 15 * 60000L) { stopSelf(); return; }
            h.postDelayed(this, 1000);
        }
    };

    // ---- o'yindagi kichik tugma ----
    private void tugmaQoy() {
        Qulf q = Qulf.men; if (q == null) return;
        float dp = getResources().getDisplayMetrics().density;
        tugma = new TextView(q); tugma.setText("▶"); tugma.setTextSize(16); tugma.setTextColor(Color.WHITE); tugma.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable(); g.setShape(GradientDrawable.OVAL); g.setColor(0xcc6a5acd); tugma.setBackground(g);
        tugma.setOnClickListener(v -> oyna(rejim == KUZAT ? oxOyin : rejim >= OYNA ? KUZAT : oxRejim));      // ko'rish <-> o'ynash
        tugma.setOnLongClickListener(v -> { xabar("Kei o'yindan chiqdi"); stopSelf(); return true; });
        int s = Math.round(40 * dp);
        lp = new WindowManager.LayoutParams(s, s, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN, PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.LEFT; lp.x = Math.round(14 * dp); lp.y = Math.round(10 * dp);
        try { ((WindowManager) q.getSystemService(WINDOW_SERVICE)).addView(tugma, lp); } catch (Exception e) { tugma = null; }
    }

    private void xabar(String s) { try { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); } catch (Exception e) { } }

    // ---- barmoqlar ----
    private float X(float x) { return x * mas + sx; }
    private float Y(float y) { return y * mas + sy; }
    @Override public void yur(int d) { qol.joystik(d != 0, X(212), Y(500), X(212 + 78 * d), Y(505)); }
    @Override public void bos(int k, double s) { qol.bos(X(OyinKoz.TX[k]), Y(498), Math.round(s * 1000)); }
    @Override public void ushla(int k) { qol.bos(X(OyinKoz.TX[k]), Y(498), 0); }
    @Override public void qoy() { qol.qoy(); }
    @Override public void ayt(String s) {
        if (s.equals("podacha")) podachalar++; else if (s.startsWith("zarba") && !s.contains("sakrash")) zarbalar++; else if (s.startsWith("blok") && (s.length() == 4 || s.charAt(4) == ':')) bloklar++; else if (s.equals("qabul")) qabullar++;
        if (s.startsWith("podacha natijasi: ") && rejim == MASHQ) { String x = "🎯 " + miya.mashqTegdi + "/" + miya.mashqBor + ": " + s.substring(18, s.lastIndexOf('[')).trim(); h.post(() -> { if (toast != null) toast.cancel(); toast = Toast.makeText(this, x, Toast.LENGTH_SHORT); toast.show(); }); }
        yoz(s);
    }
    private Toast toast;
    private void yoz(String s) { synchronized (jurnal) { if (jurnal.size() > 900) jurnal.poll(); jurnal.add(String.format(Locale.ROOT, "%.2f %s", hozir - t0, s)); } }

    @Override public void uzildi() {
        if (rejim < OYNA) return;
        if (rejim == TAQLID) { taqlid.uzildi(); return; }
        uzilgan = true; long now = System.currentTimeMillis();
        if (now - oxUzil < 4000) h.post(() -> { if (rejim >= OYNA) { oyna(KUZAT); xabar("Mayli, o'zing o'yna, men qarab o'rganaman 👁"); } });
        oxUzil = now;
    }

    private void yozib() {
        double s = hozir - t0;
        if (kadrlar < 30) return;
        StringBuilder b = new StringBuilder(String.format(Locale.ROOT, "%.0f daqiqa. ", Math.ceil(s / 60)));
        if (podachalar + miya.zarbaTegdi + miya.zarbaOtdi + bloklar + qabullar > 0) b.append(String.format(Locale.ROOT, "Kei: %d podacha, to'pga %d/%d marta tegdi, %d blok, %d qabul. ", podachalar, miya.zarbaTegdi, miya.zarbaTegdi + miya.zarbaOtdi, bloklar, qabullar));
        if (miya.mashqBor > 0) b.append(String.format(Locale.ROOT, "Podacha %d tadan %d tasi tegdi. ", miya.mashqBor, miya.mashqTegdi));
        OyinTaqlid tq = taqlid; if (tq != null && tq.bormi()) b.append("Usul: ✓ ").append(tq.tasdiq).append(", ✗ ").append(tq.rad).append(". ");
        if (miya.korilgan > 0) b.append("Seni kuzatib ").append(miya.korilgan).append(" ta harakat ko'rdi. ");
        String kim = miya.jamoa.tanilgan(); if (!kim.isEmpty()) b.append("Tanigani: ").append(kim).append(". ");
        OyinOqi o = oqi;
        b.append(String.format(Locale.ROOT, "Sekundiga %.0f kadr, ko'rish %.0f ms, kechikish %.0f/%.0f ms, ism o'qish %d ta (%.0f ms), uzilish %d.",
                kadrlar / Math.max(1, s), ms, kech * 1000, miya.olchangan * 1000, o == null ? 0 : o.soni, o == null ? 0 : o.ms, qol.bekor));
        hisobot = b.toString();
        try (java.io.FileWriter w = new java.io.FileWriter(new java.io.File(getFilesDir(), "oyin.txt"))) {
            w.write(b.append('\n').toString()); synchronized (jurnal) { for (String x : jurnal) w.write(x + "\n"); }
        } catch (Exception e) { }
    }

    @Override public void onDestroy() {
        yopildi = true; panelQoy(false); if (video != null) video.toxta(); boolean edi = oynayapti; rejim = TOXTA; oynayapti = false;
        if (miya != null) synchronized (miya) { if (edi) yozib(); saqla(); }
        if (edi) Hamroh.oyinda(false);
        OyinOqi o = oqi; if (o != null) o.close();
        h.removeCallbacksAndMessages(null); men = null;
        try { if (qol != null) qol.yop(); } catch (Exception e) { }
        try { if (tugma != null) ((WindowManager) tugma.getContext().getSystemService(WINDOW_SERVICE)).removeView(tugma); } catch (Exception e) { }
        try { if (vd != null) vd.release(); } catch (Exception e) { }
        try { if (pr != null) pr.stop(); } catch (Exception e) { }
        try { if (oqim != null) oqim.quitSafely(); } catch (Exception e) { }
        final ImageReader r = ir; if (r != null) h.postDelayed(() -> { try { r.close(); } catch (Exception e) { } }, 300);
        super.onDestroy();
    }
}
