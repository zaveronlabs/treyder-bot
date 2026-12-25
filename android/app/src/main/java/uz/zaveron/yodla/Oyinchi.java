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
 * Kei The Spike'ni o'ynaydi: ekranni sekundiga ~30 marta ko'radi (kadrlar faqat xotirada, hech qayerga yuborilmaydi)
 * va Qulf xizmati orqali barmoq o'rniga bosadi. Faqat shu o'yin ochiq turganda ishlaydi.
 */
public class Oyinchi extends Service implements OyinMiya.Barmoq, Barmoqlar.Uzildi {
    static volatile Oyinchi men;
    static volatile boolean oynayapti;
    static volatile String hisobot = "";
    static String sinovPaket = null;             // faqat sinov ilovasi uchun

    private final Handler h = new Handler(Looper.getMainLooper());
    private HandlerThread oqim; private Handler oh;
    private MediaProjection pr; private VirtualDisplay vd; private ImageReader ir;
    private OyinMiya miya; private Barmoqlar qol;
    private String paket; private TextView tugma; private WindowManager.LayoutParams lp; private WindowManager wm;
    private float mas = 1, sx, sy;               // kadr -> ekran
    private volatile boolean uzilgan; private long oxUzil, chetda, pauza;
    private int kadrlar, podachalar, zarbalar, bloklar, qabullar; private double t0, ms, kech; private boolean ishladi;
    private final ArrayDeque<String> jurnal = new ArrayDeque<>();
    private double hozir;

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
    static String boshla(Context c) {
        if (Build.VERSION.SDK_INT < 26) return "xato: bu telefonda ishlamaydi";
        Qulf q = Qulf.men;
        if (q == null) return "xato: avval \"Yodla qulfi\" maxsus imkoniyati yoqilishi kerak (Kei, Sozlash, Telefon)";
        if (!Boshqar.imoBor(q)) return "xato: Yodla qulfi xizmatini bir marta o'chirib yoqish kerak";
        if (q.qulfda()) return "xato: hozir dars yoki uyqu vaqti, o'yin keyin";
        if (oyinPaket(c) == null) return "xato: telefonda The Spike topilmadi";
        Oyinchi x = men;
        if (x != null && x.pr != null) {
            if (!oyindami(c)) try { c.startActivity(oyinNiyat(c).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); } catch (Exception e) { }
            x.h.postDelayed(() -> x.oyna(true), oyindami(c) ? 0 : 1500);
            return "";
        }
        try { c.startActivity(new Intent(c, OyinRuxsat.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION)); }
        catch (Exception e) { return "xato: ruxsat oynasi ochilmadi"; }
        return "";
    }
    static void toxta(boolean butunlay) {
        Oyinchi x = men;
        if (x != null) x.h.post(() -> { if (butunlay) x.stopSelf(); else x.oyna(false); });
    }

    // ---- xizmat ----
    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent i, int f, int id) {
        if (i == null) { stopSelf(); return START_NOT_STICKY; }
        men = this;
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        nm.createNotificationChannel(new NotificationChannel("oyin", "Kei o'ynayapti", NotificationManager.IMPORTANCE_LOW));
        Notification n = new Notification.Builder(this, "oyin").setSmallIcon(android.R.drawable.ic_media_play)
                .setContentTitle("Kei The Spike o'ynaydi").setContentText("To'xtatish: o'yindagi yumaloq tugma").setOngoing(true).build();
        try {
            if (Build.VERSION.SDK_INT >= 29) startForeground(77, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION); else startForeground(77, n);
            Intent d = i.getParcelableExtra("d");
            pr = ((MediaProjectionManager) getSystemService(MEDIA_PROJECTION_SERVICE)).getMediaProjection(i.getIntExtra("kod", 0), d);
            pr.registerCallback(new MediaProjection.Callback() { @Override public void onStop() { h.post(Oyinchi.this::stopSelf); } }, h);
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
        miya = new OyinMiya(this); qol = new Barmoqlar(this);
        oqim = new HandlerThread("oyin", android.os.Process.THREAD_PRIORITY_DISPLAY); oqim.start(); oh = new Handler(oqim.getLooper());
        ir = ImageReader.newInstance(OyinKoz.W, OyinKoz.H, PixelFormat.RGBA_8888, 3);
        ir.setOnImageAvailableListener(this::kadr, oh);
        vd = pr.createVirtualDisplay("kei-oyin", OyinKoz.W, OyinKoz.H, 240, DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, null, null, oh);
        tugmaQoy();
        h.postDelayed(() -> oyna(true), 1200);
        h.postDelayed(qara, 1000);
    }

    private void oyna(boolean on) {
        if (vd == null || on == oynayapti) return;
        if (on && Qulf.men != null && Qulf.men.qulfda()) { xabar("Hozir dars yoki uyqu vaqti"); return; }
        oynayapti = on; pauza = System.currentTimeMillis(); chetda = 0;
        if (on) { miya.yangi(); kadrlar = 0; ms = kech = 0; t0 = 0; ishladi = false; vd.setSurface(ir.getSurface()); }
        else { vd.setSurface(null); qol.joystik(false, 0, 0, 0, 0); qol.qoy(); yozib(); }
        Hamroh.oyinda(on);
        if (tugma != null) { tugma.setText(on ? "⏸" : "▶"); tugma.setAlpha(on ? .55f : .95f); }
    }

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
            miya.kadr(hozir);
            double q = (System.nanoTime() - n0) / 1e6, k = (System.nanoTime() - ts) / 1e9;
            kadrlar++; ms += (q - ms) * (kadrlar < 20 ? .2 : .03); kech += (k - kech) * (kadrlar < 20 ? .2 : .03);
            if (miya.olchangan < 0) miya.kechik = Math.max(.03, Math.min(.16, kech + .03));     // ko'rish kechikishi + barmoq bo'lagi
            if (miya.holat != 0) ishladi = true;
            if (hozir - Math.max(t0, miya.oxHolat) > 60) h.post(() -> { if (oynayapti) { oyna(false); xabar(ishladi ? "O'yin tugadi shekilli, to'xtadim 🏐" : "O'yin maydonini ko'rmayapman, match ichida ▶ ni bos"); } });
        } catch (Throwable e) { yoz("xato " + e); }
        finally { if (im != null) im.close(); }
    }

    private final Runnable qara = new Runnable() {
        @Override public void run() {
            long now = System.currentTimeMillis();
            if (Qulf.men == null || Qulf.men.qulfda()) { stopSelf(); return; }
            boolean shu = paket != null && ochiqmi(paket);
            if (shu) chetda = 0; else if (chetda == 0) chetda = now;
            if (!shu && oynayapti && now - chetda > 2500) oyna(false);
            if (tugma != null) tugma.setVisibility(shu ? android.view.View.VISIBLE : android.view.View.GONE);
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
        tugma.setOnClickListener(v -> oyna(!oynayapti));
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
        if (s.equals("podacha")) podachalar++; else if (s.startsWith("zarba") && !s.contains("sakrash")) zarbalar++; else if (s.equals("blok")) bloklar++; else if (s.equals("qabul")) qabullar++;
        yoz(s);
    }
    private void yoz(String s) { synchronized (jurnal) { if (jurnal.size() > 300) jurnal.poll(); jurnal.add(String.format(Locale.ROOT, "%.2f %s", hozir - t0, s)); } }

    @Override public void uzildi() {
        uzilgan = true; long now = System.currentTimeMillis();
        if (now - oxUzil < 4000) h.post(() -> { if (oynayapti) { oyna(false); xabar("O'zing o'ynayapsan-ku, mayli 😌 ▶ ni bossang davom etaman"); } });
        oxUzil = now;
    }

    private void yozib() {
        double s = hozir - t0;
        if (kadrlar < 30) return;
        StringBuilder b = new StringBuilder(String.format(Locale.ROOT, "%.0f daqiqa: %d podacha, %d zarba, %d blok, %d qabul. Sekundiga %.0f kadr, ko'rish %.0f ms, kechikish %.0f/%.0f ms, uzilish %d.",
                Math.ceil(s / 60), podachalar, zarbalar, bloklar, qabullar, kadrlar / Math.max(1, s), ms, kech * 1000, miya.olchangan * 1000, qol.bekor));
        hisobot = b.toString();
        try (java.io.FileWriter w = new java.io.FileWriter(new java.io.File(getFilesDir(), "oyin.txt"))) {
            w.write(b.append('\n').toString()); synchronized (jurnal) { for (String x : jurnal) w.write(x + "\n"); }
        } catch (Exception e) { }
    }

    @Override public void onDestroy() {
        if (oynayapti) { oynayapti = false; yozib(); Hamroh.oyinda(false); }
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
