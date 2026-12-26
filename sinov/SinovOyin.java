package uz.zaveron.yodla;
import android.app.Activity;
import android.graphics.*;
import android.os.*;
import android.util.Log;
import android.view.*;
// FAQAT emulyator sinovi uchun: soxta voleybol o'yini
public class SinovOyin extends Activity {
    final SinovDunyo d = new SinovDunyo(); final int[] p = new int[1280 * 576]; Bitmap b = Bitmap.createBitmap(1280, 576, Bitmap.Config.ARGB_8888);
    long old = 0; int joyId = -1, tugId = -1, tug = -1; float joyX; int kadr = 0, chiqdi = 0, kop = 0;
    static final String[] ISM = {"Nishikawa", "Sanghyeon", "Jangmi", "Kwangin", "Nari"}; static volatile boolean avto, zal;
    // yog'och polli mashq zali
    static int boya(int c) { int r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255; if (b > 190 && g > 140 && r > 85 || Math.max(r, Math.max(g, b)) < 45) return c;
        if (b - r > 40 && b >= g + 18 || g - r > 18 && g - b > 12) { int y = (r + 2 * g + b) / 4; return Math.min(255, y * 27 / 20) << 16 | y * 19 / 20 << 8 | y * 11 / 20; } return c; }
    int aq = 0; double at;
    // "Gojo" o'ynayapti: podacha uchun aniq vaqtli bosishlar
    void avtoQadam() {
        if (d.holat == OyinKoz.PODACHA && aq == 0 && d.t - d.holatT > 1.2) { d.past(1); at = d.t; aq = 1; }
        else if (aq == 1 && d.t - at > .7) { d.kotar(1); at = d.t; aq = 2; }
        else if (aq == 2 && d.t - at > .53) { d.past(2); at = d.t; aq = 3; }
        else if (aq == 3 && d.t - at > .15) { d.kotar(2); aq = 4; }
        else if (aq == 4 && d.t - at > .55) { d.past(2); aq = 5; }
        else if (aq == 5 && d.t - at > .70) { d.kotar(2); aq = 6; }
        else if (aq == 6 && d.t - at > 1.08) { d.past(2); aq = 7; }
        else if (aq == 7 && d.t - at > 1.25) { d.kotar(2); aq = 8; }
        else if (aq == 8 && d.t - at > 2) aq = 0;
    }
    @Override protected void onCreate(Bundle s) { super.onCreate(s); d.yozuvsiz = true;
        getWindow().getAttributes().layoutInDisplayCutoutMode = 1;
        View v = new View(this) {
            @Override protected void onDraw(Canvas c) {
                long n = SystemClock.uptimeMillis(); if (old == 0) old = n; long q = Math.min(200, n - old); old = n;
                for (long i = 0; i < q; i += 5) d.qadam(.005);
                d.chiz(p); for (int i = 0; i < p.length; i++) p[i] = (zal ? boya(p[i]) : p[i]) | 0xff000000; d.mashqZal = zal;
                b.setPixels(p, 0, 1280, 0, 0, 1280, 576); c.drawBitmap(b, null, new Rect(0, 0, getWidth(), getHeight()), null);
                c.save(); c.scale(getWidth() / 1280f, getHeight() / 576f); Paint k = new Paint(1); k.setTypeface(Typeface.DEFAULT_BOLD);
                k.setTextAlign(Paint.Align.CENTER); k.setTextSize(13); k.setColor(0xff101010); for (int i = 0; i < 5; i++) c.drawText(ISM[i], (float) d.yx[i], SinovDunyo.POL + 107, k);
                k.setColor(-1); c.drawRect(575, 38, 612, 66, k); c.drawRect(668, 38, 705, 66, k); k.setColor(0xff202020); k.setTextSize(20); c.drawText("" + (d.ace + d.zarba) % 25, 593.5f, 60, k); c.drawText("" + d.aceYoq % 25, 686.5f, 60, k);
                c.restore(); if (avto) avtoQadam();
                if (++kadr % 300 == 0) Log.i("SINOVOYIN", "kadr " + kadr + " vaqt " + (int) d.t + " o'lcham " + getWidth() + "x" + getHeight());
                if (d.log.length() > chiqdi) { for (String x : d.log.substring(chiqdi).split("\n")) Log.i("SINOVOYIN", x); chiqdi = d.log.length(); Log.i("SINOVOYIN", "HISOB podacha " + d.ace + "/" + (d.ace + d.aceYoq) + " zarba " + d.zarba + "/" + (d.zarba + d.zarbaYoq) + " blok " + d.blok + "/" + (d.blok + d.blokYoq) + " ikki barmoq " + kop); }
                postInvalidateOnAnimation();
            }
            @Override public boolean onTouchEvent(MotionEvent e) {
                int a = e.getActionMasked(), i = e.getActionIndex(), id = e.getPointerId(i); float x = e.getX(i) * 1280 / getWidth(), y = e.getY(i) * 576 / getHeight();
                if (a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_POINTER_DOWN) {
                    if (e.getPointerCount() > 1) kop++;
                    if (x < 420) { joyId = id; joyX = x; } else for (int k = 0; k < 3; k++) if (Math.hypot(x - OyinKoz.TX[k], y - 492) < 52) { tugId = id; tug = k; d.past(k); }
                } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_POINTER_UP || a == MotionEvent.ACTION_CANCEL) {
                    if (id == joyId || a == MotionEvent.ACTION_CANCEL) { joyId = -1; d.joy = 0; } if (id == tugId || a == MotionEvent.ACTION_CANCEL) { if (tug >= 0) d.kotar(tug); tug = tugId = -1; }
                }
                for (int j = 0; j < e.getPointerCount(); j++) if (e.getPointerId(j) == joyId) { float q = e.getX(j) * 1280 / getWidth() - joyX; d.joy = q > 20 ? 1 : q < -20 ? -1 : 0; }
                return true;
            }
        };
        setContentView(v);
        v.setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
    }
}
