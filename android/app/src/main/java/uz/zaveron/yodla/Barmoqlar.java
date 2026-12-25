package uz.zaveron.yodla;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Path;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.SystemClock;

/**
 * Ikki barmoq bir vaqtda: chapdagisi joystikni ushlab turadi, o'ngdagisi tugmalarni bosadi.
 * Har ~30 ms da qisqa bo'lak yuboriladi va oldingisining davomi bo'ladi, shunda barmoq ko'tarilmaydi.
 */
final class Barmoqlar {
    interface Uzildi { void uzildi(); }
    private static final int BOLAK = 30;

    private static final class F {
        float x, y, tx, ty, bx, by; boolean past, kerak, tit; long gacha;
        GestureDescription.StrokeDescription s;
        boolean kutyapti; float kx, ky; long kms;       // navbatdagi bosish (kms = 0: qo'yib yuborilguncha)
    }

    private final F joy = new F(), tug = new F();
    private final HandlerThread oqim = new HandlerThread("barmoq", android.os.Process.THREAD_PRIORITY_DISPLAY);
    private final Handler h;
    private final Uzildi u;
    private boolean band; private long tanaffus;
    int yuborildi, bekor;
    static java.util.function.Consumer<String> iz;        // faqat sinovda
    private String oxirgi = "";

    Barmoqlar(Uzildi u) { this.u = u; oqim.start(); h = new Handler(oqim.getLooper()); }

    void yop() { h.post(() -> { joy.kerak = tug.kerak = tug.kutyapti = false; qadam(); h.postDelayed(oqim::quitSafely, 200); }); }

    /** Joystik: markazdan boshlab (tx, ty) ga suriladi va ushlab turiladi. */
    void joystik(boolean on, float bx, float by, float tx, float ty) {
        h.post(() -> {
            joy.kerak = on; joy.gacha = 0;
            if (on) { joy.bx = bx; joy.by = by; joy.tx = tx; joy.ty = ty; } else { joy.tx = joy.x; joy.ty = joy.y; }
            qadam();
        });
    }

    void bos(float x, float y, long ms) { h.post(() -> { tug.kutyapti = true; tug.kx = x; tug.ky = y; tug.kms = ms; if (tug.past) tug.kerak = false; qadam(); }); }

    void qoy() { h.post(() -> { tug.kutyapti = false; tug.kerak = false; qadam(); }); }

    private void qadam() {
        if (band) return;
        long now = SystemClock.uptimeMillis();
        Qulf q = Qulf.men;
        if (q == null) return;
        if (now < tanaffus) { h.removeCallbacks(keyin); h.postDelayed(keyin, tanaffus - now); return; }
        if (tug.kutyapti && !tug.past) {
            tug.kutyapti = false; tug.kerak = true;
            tug.bx = tug.tx = tug.kx; tug.by = tug.ty = tug.ky; tug.gacha = tug.kms == 0 ? 0 : now + tug.kms;
        }
        // Android davom etayotgan harakatga yangi barmoq qo'shtirmaydi: joystik bir lahza qo'yib yuborilib, ikkalasi birga boshlanadi,
        // tugma ushlab turilgan bo'lsa esa joystik uni kutadi (tugmani qo'yib yuborish o'yinda amal qiladi)
        boolean qayta = joy.past && tug.kerak && !tug.past, kut = tug.past && !joy.past && joy.kerak;
        GestureDescription.Builder b = new GestureDescription.Builder();
        int n = 0; StringBuilder t = iz == null ? null : new StringBuilder();
        for (F f : new F[]{joy, tug}) {
            if (!f.past && !f.kerak) continue;
            if (f == joy && kut || f == tug && qayta) continue;
            int bolak = qayta ? 8 : BOLAK;
            boolean davom = !qayta && f.kerak && (f.gacha == 0 || now + BOLAK < f.gacha);
            float x0 = f.past ? f.x : f.bx, y0 = f.past ? f.y : f.by;
            // Qimirlamagan davom bo'lagida tizim hech narsa yubormaydi va uni "bekor" deydi, shuning uchun 1 piksel tebranadi
            f.tit = f.past && !f.tit; float x1 = f.tx + (f.tit ? 1 : 0), y1 = f.ty;
            Path p = new Path(); p.moveTo(x0, y0);
            if (x0 != x1 || y0 != y1) p.lineTo(x1, y1);
            GestureDescription.StrokeDescription s = f.past && f.s != null ? f.s.continueStroke(p, 0, bolak, davom)
                    : new GestureDescription.StrokeDescription(p, 0, bolak, davom);
            b.addStroke(s); n++;
            if (t != null) t.append(f == joy ? " joy" : " tug").append(f.past ? " davomi" : " yangi").append(davom ? " ushlab" : " qo'yib").append(String.format(java.util.Locale.ROOT, " %.1f,%.1f>%.1f,%.1f", x0, y0, f.tx, f.ty));
            f.x = x1; f.y = y1; f.past = davom; f.s = davom ? s : null;
            if (!davom && !qayta) f.kerak = false;
        }
        if (n == 0) return;
        if (t != null) oxirgi = t.toString();
        try { band = q.dispatchGesture(b.build(), natija, h); } catch (Exception e) { band = false; }
        if (band) yuborildi++; else { if (iz != null) iz.accept("RAD" + oxirgi); tushdi(); }
    }
    private final Runnable keyin = this::qadam;

    private final AccessibilityService.GestureResultCallback natija = new AccessibilityService.GestureResultCallback() {
        @Override public void onCompleted(GestureDescription g) { band = false; qadam(); }
        @Override public void onCancelled(GestureDescription g) { band = false; bekor++; if (iz != null) iz.accept("BEKOR" + oxirgi); tushdi(); }
    };

    // Gojo ekranga tegsa tizim bizning barmoqni ko'taradi
    private void tushdi() {
        for (F f : new F[]{joy, tug}) { f.past = f.kerak = f.kutyapti = false; f.s = null; }
        tanaffus = SystemClock.uptimeMillis() + 500;
        u.uzildi();
    }
}
