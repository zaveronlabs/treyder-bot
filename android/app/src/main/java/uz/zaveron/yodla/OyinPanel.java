package uz.zaveron.yodla;

import android.accessibilityservice.AccessibilityService;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.function.IntConsumer;

/** Usul o'rgatish paneli: o'yinning chap tepasida uchta tugma va bir qator yozuv. Bosqichga qarab tugmalar almashadi. */
final class OyinPanel {
    static final int QAYTA = 1, BOSHLA = 2, TOXTA = 3, HA = 4, YOQ = 5, VIDEO = 6, CHIQ = 7;
    final LinearLayout v; private final TextView[] t = new TextView[3]; private final int[] amal = new int[3]; private final TextView yozuv;
    private final WindowManager wm; private String oxirgi = "";
    int en, boy;                                                         // ekranda qancha joy oladi (px)

    OyinPanel(AccessibilityService q, IntConsumer bos) {
        float dp = q.getResources().getDisplayMetrics().density; int s = Math.round(42 * dp), o = Math.round(6 * dp);
        wm = (WindowManager) q.getSystemService(android.content.Context.WINDOW_SERVICE);
        v = new LinearLayout(q); v.setOrientation(LinearLayout.VERTICAL); LinearLayout r = new LinearLayout(q); v.addView(r); v.setMinimumWidth(3 * (s + o));
        for (int i = 0; i < 3; i++) {
            final int k = i; TextView x = t[i] = new TextView(q); x.setTextSize(18); x.setTextColor(Color.WHITE); x.setGravity(Gravity.CENTER);
            x.setOnClickListener(w -> bos.accept(amal[k])); x.setOnLongClickListener(w -> { bos.accept(CHIQ); return true; });
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(s, s); p.rightMargin = o; r.addView(x, p);
        }
        yozuv = new TextView(q); yozuv.setTextSize(11); yozuv.setTextColor(Color.WHITE); yozuv.setMaxLines(2); yozuv.setMaxWidth(Math.round(190 * dp));
        GradientDrawable g = new GradientDrawable(); g.setCornerRadius(6 * dp); g.setColor(0xa0101020); yozuv.setBackground(g); yozuv.setPadding(o, o / 3, o, o / 3);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2); p.topMargin = Math.round(3 * dp); v.addView(yozuv, p);
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(-2, -2, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN, PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.LEFT; lp.x = Math.round(14 * dp); lp.y = Math.round(8 * dp);
        en = lp.x + Math.round(192 * dp); boy = lp.y + s + Math.round(38 * dp);
        wm.addView(v, lp);
    }

    /** Faqat o'zgargan bo'lsa yangilanadi. */
    void korsat(int bosqich, String x, boolean video) {
        String k = bosqich + "|" + x + "|" + video; if (k.equals(oxirgi)) return; oxirgi = k;
        if (bosqich == OyinTaqlid.BAHO) { qoy(0, HA, "✓", 0xf01fa35a); qoy(1, YOQ, "✗", 0xf0d23b4e); }
        else if (bosqich >= OyinTaqlid.KUT) { qoy(0, TOXTA, "❚❚", 0xc06a5acd); qoy(1, bosqich == OyinTaqlid.KUT ? BOSHLA : 0, "▶", 0xc06a5acd); }
        else { qoy(0, QAYTA, "🎓", bosqich == OyinTaqlid.KORSAT ? 0xf0e08a1e : 0xc06a5acd); qoy(1, bosqich == OyinTaqlid.TAYYOR ? BOSHLA : 0, "▶", 0xc06a5acd); }
        qoy(2, VIDEO, video ? "■" : "🎥", video ? 0xf0d23b4e : 0x906a5acd);
        yozuv.setText(x);
    }
    private void qoy(int i, int a, String s, int rang) {
        amal[i] = a; t[i].setVisibility(a == 0 ? View.INVISIBLE : View.VISIBLE); t[i].setText(s);
        GradientDrawable g = new GradientDrawable(); g.setShape(GradientDrawable.OVAL); g.setColor(rang); t[i].setBackground(g);
    }
    void korin(boolean b) { v.setVisibility(b ? View.VISIBLE : View.GONE); }
    void yop() { try { wm.removeView(v); } catch (Exception e) { } }
}
