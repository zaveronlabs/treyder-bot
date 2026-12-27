package uz.zaveron.kei;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

// "Parda": Gojo'ga faqat natija kerak bo'lgan ishda ekranni qora oyna yopib turadi, ilovalar uning ostida ochiladi.
// Oxirida ish boshlangan joyga qaytiladi. Pardani bossa, ish to'xtaydi.
final class Parda {
    private static final Handler h = new Handler(Looper.getMainLooper());
    private static final long JIM = 6000, OYLASH = 25000, ENG_KOP = 240000;
    private static View v;
    private static WindowManager wm;
    private static WindowManager.LayoutParams lp;
    private static ValueAnimator an;
    private static volatile boolean bor = false;
    private static volatile String qayerdan = "", yozuv = "";
    private static volatile long boshi = 0;
    static volatile long faol = 0;
    static volatile String ochilgan = "";      // ish uchun ochilgan ilova: Gojo undan o'zi chiqib ketgan bo'lsa, qaytarib yurilmaydi

    private static volatile boolean kozda = false;       // qora parda haqiqatan ekranda
    static boolean bormi() { return bor && kozda; }
    static boolean yoniq(Context c) { return Imkon.yoniq(c, "parda") && Boshqar.yoniq(c); }
    static void yoz(String s) { yozuv = s == null ? "" : s.length() > 90 ? s.substring(0, 90) + "…" : s; h.post(() -> { if (v != null) v.invalidate(); }); }

    // asosiy oqimda bajarib, tugashini kutadi
    private static void asosiyda(Runnable r) {
        if (Looper.myLooper() == Looper.getMainLooper()) { r.run(); return; }
        CountDownLatch l = new CountDownLatch(1);
        h.post(() -> { try { r.run(); } finally { l.countDown(); } });
        try { l.await(1500, TimeUnit.MILLISECONDS); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }

    static void och(Context c) {
        faol = System.currentTimeMillis();
        if (bor || Xizmat.men == null) return;
        qayerdan = Boshqar.oldinda();
        if (qayerdan.isEmpty()) qayerdan = Xizmat.joriyIlova;
        yozuv = "Ishlayapman…";
        if (!yoniq(c)) {            // ko'rinadigan parda yo'q: faqat ish boshlangan joy eslab qolinadi
            bor = true; kozda = false; boshi = faol;
            h.removeCallbacks(qorovul); h.postDelayed(qorovul, 1000);
            return;
        }
        kozda = true;
        asosiyda(Parda::och0);
        uxla(120);          // parda chizilib ulgursin, keyin ilova ochiladi
    }

    private static void och0() {
        final Xizmat q = Xizmat.men;
        if (q == null || v != null) return;
        try {
            wm = (WindowManager) q.getSystemService(Context.WINDOW_SERVICE);
            final float z = q.getResources().getDisplayMetrics().density;
            final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG), t = new Paint(Paint.ANTI_ALIAS_FLAG);
            final float[] a = {0};
            t.setTextAlign(Paint.Align.CENTER);
            View x = new View(q) {
                @Override protected void onDraw(Canvas k) {
                    k.drawColor(Color.BLACK);
                    float cx = getWidth() / 2f, cy = getHeight() * 0.42f, r = 56 * z;
                    for (int i = 0; i < 3; i++) {
                        float f = (a[0] + i / 3f) % 1f;
                        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2 * z);
                        p.setColor(0xFFFFC93C); p.setAlpha((int) (170 * (1 - f)));
                        k.drawCircle(cx, cy, r * (0.55f + 0.75f * f), p);
                    }
                    p.setStyle(Paint.Style.FILL); p.setAlpha(255); p.setColor(0xFFFFC93C);
                    k.drawCircle(cx, cy, r * 0.32f, p);
                    t.setColor(0xFFEDEAF4); t.setTextSize(17 * z);
                    k.drawText(android.text.TextUtils.ellipsize(yozuv, new android.text.TextPaint(t), getWidth() - 48 * z, android.text.TextUtils.TruncateAt.END).toString(), cx, cy + r * 2.1f, t);
                    t.setColor(0xFF85808F); t.setTextSize(13 * z);
                    k.drawText("To'xtatish uchun bos", cx, getHeight() - 72 * z, t);
                }
            };
            x.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
            x.setOnTouchListener((w, e) -> {
                if (e.getAction() == MotionEvent.ACTION_UP) toxtat();
                return true;
            });
            lp = new WindowManager.LayoutParams(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON, PixelFormat.OPAQUE);
            lp.gravity = Gravity.TOP | Gravity.START;
            // chuqurcha va pastki tugmalar joyi ham yopilsin
            android.graphics.Point s = new android.graphics.Point();
            wm.getDefaultDisplay().getRealSize(s);
            lp.width = s.x; lp.height = s.y;
            if (Build.VERSION.SDK_INT >= 28) lp.layoutInDisplayCutoutMode = Build.VERSION.SDK_INT >= 30 ? WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS : WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            if (Build.VERSION.SDK_INT >= 30) lp.setFitInsetsTypes(0);
            wm.addView(x, lp);
            v = x; bor = true; boshi = System.currentTimeMillis();
            an = ValueAnimator.ofFloat(0, 1);
            an.setDuration(1800); an.setRepeatCount(ValueAnimator.INFINITE); an.setInterpolator(null);
            an.addUpdateListener(q2 -> { a[0] = (float) q2.getAnimatedValue(); x.invalidate(); });
            an.start();
            h.removeCallbacks(qorovul); h.postDelayed(qorovul, 1000);
        } catch (Exception e) { v = null; bor = false; }
    }

    private static void toxtat() {
        Fikr.toxta = true;
        Boshqar.bekor();
        Hamroh x = Hamroh.men;
        if (x != null) x.jonliToxtat();
        final Xizmat q = Xizmat.men;
        if (q != null) new Thread(() -> yop(q, true)).start();
    }

    // qaytsin = ish boshlangan joyga qaytish; false = ochilgan ilova Gojo'ga ko'rsatiladi
    static void yop(Context c, boolean qaytsin) {
        if (!bor) return;
        final String pk = qayerdan;
        if (qaytsin && !pk.isEmpty() && !pk.equals(Boshqar.oldinda())) try {
            Intent i = pk.equals(c.getPackageName()) ? new Intent(c, MainActivity.class) : c.getPackageManager().getLaunchIntentForPackage(pk);
            if (i != null) c.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            else if (Xizmat.men != null) Xizmat.men.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_HOME);
            for (int k = 0; k < 15 && i != null && !pk.equals(Boshqar.oldinda()); k++) uxla(100);
            uxla(150);
        } catch (Exception e) { }
        asosiyda(Parda::yop0);
    }

    private static void yop0() {
        h.removeCallbacks(qorovul); h.removeCallbacks(teg);
        if (an != null) an.cancel();
        an = null;
        try { if (v != null) wm.removeViewImmediate(v); } catch (Exception e) { }
        v = null; bor = false;
    }

    // dastur barmog'i pardaga emas, ostidagi ilovaga tegsin
    static void otkaz(int ms) { if (bormi()) asosiyda(() -> { h.removeCallbacks(teg); tegma(true); h.postDelayed(teg, ms); }); }
    private static final Runnable teg = () -> tegma(false);
    private static void tegma(boolean on) {
        int f = WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
        try { if (v != null) { if (on) lp.flags |= f; else lp.flags &= ~f; wm.updateViewLayout(v, lp); } } catch (Exception e) { }
    }

    // ish tugab, hech kim yopmagan bo'lsa (jonli suhbat, xato, uzilish), ekran qora bo'lib qolib ketmaydi
    private static final Runnable qorovul = new Runnable() {
        @Override public void run() {
            if (!bor) return;
            long now = System.currentTimeMillis();
            Hamroh x = Hamroh.men;
            boolean ish = Fikr.ishda || Boshqar.kutyapti() || x != null && x.jonliIshda();
            if (Xizmat.men == null || now - boshi > ENG_KOP || now - faol > (ish ? OYLASH * 2 : kozda ? JIM : 4000)) {
                final Context c = Xizmat.men != null ? Xizmat.men : x;
                if (c == null) yop0(); else new Thread(() -> yop(c, kozda || ochilgan.equals(Boshqar.oldinda()))).start();
                h.postDelayed(Parda::yop0, 3000);
                return;
            }
            h.postDelayed(this, 1000);
        }
    };

    private static void uxla(long ms) { try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); } }
}
