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
    @Override protected void onCreate(Bundle s) { super.onCreate(s);
        getWindow().getAttributes().layoutInDisplayCutoutMode = 1;
        View v = new View(this) {
            @Override protected void onDraw(Canvas c) {
                long n = SystemClock.uptimeMillis(); if (old == 0) old = n; long q = Math.min(200, n - old); old = n;
                for (long i = 0; i < q; i += 5) d.qadam(.005);
                d.chiz(p); for (int i = 0; i < p.length; i++) p[i] |= 0xff000000;
                b.setPixels(p, 0, 1280, 0, 0, 1280, 576); c.drawBitmap(b, null, new Rect(0, 0, getWidth(), getHeight()), null);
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
