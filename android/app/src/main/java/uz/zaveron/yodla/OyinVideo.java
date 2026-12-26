package uz.zaveron.yodla;

import android.content.ContentValues;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.media.MediaRecorder;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.os.HandlerThread;
import android.provider.MediaStore;
import android.view.Surface;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.function.Consumer;

/**
 * Kei'ning o'z videosi. Android ekranni bir vaqtda bitta ilovaga ko'rsatadi: telefonning ekran yozuvi yoqilsa Kei ko'r bo'lib qoladi.
 * Shuning uchun Kei ko'rayotgan kadrlarning o'zi yoziladi. Faqat Gojo 🎥 ni bossa boshlanadi, ovozsiz, 3 daqiqagacha, telefon galereyasiga tushadi.
 */
final class OyinVideo {
    static final int ENG_KOP = 180_000;
    private final Context c; private final Consumer<String> tugadi;      // xabar matni; "" bo'lmaydi
    private final HandlerThread oqim = new HandlerThread("oyin-video"); private final Handler h;
    private MediaRecorder rec; private Surface yuza; private File fayl;
    private Bitmap bm; private final int[] buf = new int[OyinKoz.W * OyinKoz.H];
    private volatile boolean band, yoniq; private double oxirgi; private int soni;
    private final Paint yozuv = new Paint(Paint.ANTI_ALIAS_FLAG), chiz = new Paint(Paint.ANTI_ALIAS_FLAG), fon = new Paint();
    String xato = "";                                                    // jurnal uchun
    private void xatoYoz(String q, Throwable e) { if (xato.length() < 300) xato += q + ": " + e + " "; android.util.Log.w("KeiVideo", q, e); }
    private String matn = ""; private float tx, ty, mx, my;               // to'p va men (ekranda), -1 = ko'rinmayapti

    OyinVideo(Context c, Consumer<String> tugadi) {
        this.c = c.getApplicationContext(); this.tugadi = tugadi; oqim.start(); h = new Handler(oqim.getLooper());
        yozuv.setColor(Color.WHITE); yozuv.setTextSize(17); fon.setColor(0x99000000); chiz.setStyle(Paint.Style.STROKE); chiz.setStrokeWidth(3);
    }
    boolean yoniqmi() { return yoniq; }

    @SuppressWarnings("deprecation")
    boolean boshla() {
        try {
            fayl = new File(c.getCacheDir(), "kei-oyin.mp4"); fayl.delete();
            rec = new MediaRecorder();
            rec.setVideoSource(MediaRecorder.VideoSource.SURFACE); rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4); rec.setVideoEncoder(MediaRecorder.VideoEncoder.H264);
            rec.setVideoSize(OyinKoz.W, OyinKoz.H); rec.setVideoFrameRate(20); rec.setVideoEncodingBitRate(3_000_000); rec.setOutputFile(fayl.getPath());
            rec.prepare(); yuza = rec.getSurface(); rec.start();
            bm = Bitmap.createBitmap(OyinKoz.W, OyinKoz.H, Bitmap.Config.ARGB_8888); bm.setHasAlpha(false);
            yoniq = true; h.postDelayed(this::toxta, ENG_KOP); return true;
        } catch (Exception e) { xatoYoz("boshlash", e); tozala(); oqim.quitSafely(); return false; }
    }

    /** Ko'rish oqimidan: kadr nusxalanadi, chizish boshqa oqimda. t soniyada. */
    void kadr(int[] p, double t, OyinMiya m, String s) {
        if (!yoniq || band || t - oxirgi < .045) return;
        oxirgi = t; band = true; System.arraycopy(p, 0, buf, 0, buf.length); matn = s;
        boolean b = m.top.bor && m.koz.polY >= 0 && t - m.top.t < .2; tx = b ? (float) (m.top.x - m.koz.kamera) : -1; ty = b ? (float) (m.top.y + m.koz.pol) : -1;
        mx = m.koz.menBor ? (float) m.koz.menX : -1; my = m.koz.menBor ? (float) m.koz.menY : -1;
        if (!h.post(this::chizib)) band = false;
    }
    private void chizib() {
        try {
            if (!yoniq) return;
            for (int i = 0; i < buf.length; i++) buf[i] |= 0xff000000;
            bm.setPixels(buf, 0, OyinKoz.W, 0, 0, OyinKoz.W, OyinKoz.H);
            Canvas k = yuza.lockHardwareCanvas();
            try {
                k.drawBitmap(bm, 0, 0, null);
                if (ty > 0) { chiz.setColor(0xff00ff7f); k.drawCircle(tx, ty, 22, chiz); }
                if (mx > 0) { chiz.setColor(0xffffd400); k.drawRect(mx - 26, my - 6, mx + 26, my + 60, chiz); }
                float en = yozuv.measureText(matn); k.drawRect(340, 552, 352 + en, 576, fon); k.drawText(matn, 346, 570, yozuv);
            } finally { yuza.unlockCanvasAndPost(k); }
            soni++;
        } catch (Exception e) { xatoYoz("kadr", e); } finally { band = false; }
    }

    void toxta() { if (yoniq) { yoniq = false; h.removeCallbacksAndMessages(null); h.post(this::yakun); } }
    private void yakun() {
        String x;
        try { rec.stop(); tozala(); x = soni < 5 ? "Video chiqmadi" : saqla() ? "🎥 Video galereyada, Kei papkasida" : "Videoni saqlab bo'lmadi"; }
        catch (Exception e) { xatoYoz("tugatish", e); tozala(); x = "Video chiqmadi"; }
        if (fayl != null) fayl.delete();
        android.util.Log.i("KeiVideo", soni + " kadr, " + x); tugadi.accept(x); oqim.quitSafely();
    }
    private void tozala() { try { if (rec != null) rec.release(); } catch (Exception e) { } rec = null; try { if (yuza != null) yuza.release(); } catch (Exception e) { } yuza = null; }

    private boolean saqla() {
        String nom = "kei-" + new java.text.SimpleDateFormat("MMdd-HHmmss", java.util.Locale.ROOT).format(new java.util.Date()) + ".mp4";
        if (Build.VERSION.SDK_INT < 29) return fayl.renameTo(new File(c.getExternalFilesDir(Environment.DIRECTORY_MOVIES), nom));
        ContentValues v = new ContentValues(); v.put(MediaStore.Video.Media.DISPLAY_NAME, nom); v.put(MediaStore.Video.Media.MIME_TYPE, "video/mp4");
        v.put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/Kei"); v.put(MediaStore.Video.Media.IS_PENDING, 1);
        Uri u = c.getContentResolver().insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, v); if (u == null) return false;
        try (InputStream i = new FileInputStream(fayl); OutputStream o = c.getContentResolver().openOutputStream(u)) { byte[] b = new byte[1 << 16]; int n; while ((n = i.read(b)) > 0) o.write(b, 0, n); }
        catch (Exception e) { xatoYoz("saqlash", e); c.getContentResolver().delete(u, null, null); return false; }
        v.clear(); v.put(MediaStore.Video.Media.IS_PENDING, 0); c.getContentResolver().update(u, v, null, null); return true;
    }
}
