package uz.zaveron.yodla;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Bitta usulni Gojo'dan ko'rib takrorlash. Gojo bir marta bajaradi, Kei har bosish va qo'yib yuborish vaqtini ekrandan yozib oladi.
 * Keyin o'sha holat kelganda aynan shunday bosadi, o'z bosishlarini ham ekrandan ko'rib, Gojo'nikidan farqini kamaytiradi.
 * Gojo ✓ yoki ✗ qo'yadi: ✓ bo'lsa shu vaqtlar yodda qoladi, ✗ bo'lsa farqni tuzatadi yoki vaqtni ozgina o'zgartirib ko'radi.
 */
final class OyinTaqlid {
    interface Qol { void yur(int d); void bos(int k, double s); void ushla(int k); void qoy(); }
    static final int KORSAT = 1, TAYYOR = 2, KUT = 3, TAKROR = 4, BAHO = 5;

    /** Bitta bosish: tugma, boshlanishi, tugashi; o'sha payt to'p menga nisbatan qayerda edi. */
    static final class Bosish { int k; double a, b = -1; boolean top, surildi; double dx, dy, vy; }
    static final class Yur { int d; double t; }

    private final Qol q; private final OyinMiya m;
    int bosqich = KORSAT; String xabar = "Bir marta o'zing ko'rsat";
    int tasdiq, rad;                                       // nechta ✓ va ✗
    // usul
    List<Bosish> usul = new ArrayList<>(); List<Yur> yurish = new ArrayList<>();
    private float[][] naqsh; private boolean toplik; private double bDx, bDy, bVy;      // boshlanish holati
    private double[] ust = {}, engA = {}, tuz = {}, tuzB = {}; private int izlash, kam;  // maqsadga qo'shimcha, eng yaxshisi, buyruq tuzatishi

    OyinTaqlid(OyinMiya m, Qol q) { this.m = m; this.q = q; }
    boolean bormi() { return !usul.isEmpty(); }

    // ================= ekrandan yozib olish =================
    private final int[] oldTug = {-1, -1, -1}; private int oldJoy = 0;
    private final List<Bosish> yoz = new ArrayList<>(); private final List<Yur> yozY = new ArrayList<>(); private final Bosish[] ochiq = new Bosish[3];
    private float[][] tinch, tinchOld; private double tinchT = -9; private boolean tTop, tTopO; private double[] tB = new double[3], tBO = new double[3];
    private void tozala() { yoz.clear(); yozY.clear(); ochiq[0] = ochiq[1] = ochiq[2] = null; }

    private double davr = .033, oxT;                       // kadrlar oralig'i: sekin telefonda bitta kadrlik bosish ham haqiqiy bo'lishi mumkin, kamera surilayotgan bo'lmasa
    private void yozib(double t) {
        if (t - oxT < .2 && t > oxT) davr += (t - oxT - davr) * .05; oxT = t;
        int nb = 0; for (int v : m.kirish.tug) if (v == OyinKirish.BOSILGAN) nb++;
        for (int k = 0; k < 3; k++) {
            int y = m.kirish.tug[k], e = oldTug[k];
            if (nb > 1 && y == OyinKirish.BOSILGAN && e != OyinKirish.BOSILGAN) y = e;                       // ekran chaqnashi
            oldTug[k] = y;
            if (y == OyinKirish.BOSILGAN && e != OyinKirish.BOSILGAN) {
                Bosish o = null; for (Bosish v : yoz) if (v.k == k) o = v;
                if (o != null && o.b > 0 && t - o.b < .045 && o.b - o.a > .1) { o.b = -1; ochiq[k] = o; continue; }        // ushlab turganda bir lahza uzilib ko'ringan
                Bosish b = new Bosish(); b.k = k; b.a = t; double[] c = new double[3]; b.top = m.topgaNisbatan(t, c); b.dx = c[0]; b.dy = c[1]; b.vy = c[2]; b.surildi = Math.abs(m.koz.siljish) > 9; ochiq[k] = b; yoz.add(b);
            } else if (y != OyinKirish.BOSILGAN && ochiq[k] != null) { Bosish b = ochiq[k]; b.b = t; ochiq[k] = null; boolean sekin = davr > .036; if (sekin ? b.surildi && t - b.a < davr * 1.5 : t - b.a < .048) { yoz.remove(b); if (yoz.isEmpty()) kNaqsh = null; } }      // bir lahzalik miltillash barmoq emas
        }
        int j = m.kirish.joy; if (j != 2 && j != oldJoy) { oldJoy = j; Yur y = new Yur(); y.d = j; y.t = t; yozY.add(y); }
    }
    private boolean bosiqmi() { return ochiq[0] != null || ochiq[1] != null || ochiq[2] != null; }
    private static float[][] nusxa(float[][] a) { float[][] r = new float[a.length][]; for (int i = 0; i < r.length; i++) r[i] = a[i].clone(); return r; }

    // ================= har kadrda =================
    private double mosT, boshT, tugaT; private boolean majbur;
    synchronized void kadr(double t) {
        if (!m.kirish.bor) { if (bosqich == KUT) mosT = -1; return; }
        yozib(t);
        if (!bosiqmi() && t - tinchT > .12) {                                                          // bosishdan oldingi tinch holat
            tinchOld = tinch; tTopO = tTop; tBO = tB; tinch = nusxa(m.koz.tugma); tB = new double[3]; tTop = m.topgaNisbatan(t, tB); tinchT = t;
        }
        if (bosqich == KORSAT) korsat(t); else if (bosqich == KUT) kut(t); else if (bosqich == TAKROR && t > tugaT) solishtir();
    }

    private float[][] kNaqsh; private boolean kTop; private double[] kB; private double oxB;
    private boolean ketdi;
    private void korsat(double t) {
        if (yoz.isEmpty()) { ketdi = false; while (yozY.size() > 1 && t - yozY.get(1).t > 1.2) yozY.remove(0); return; }
        if (kNaqsh == null) { kNaqsh = tinchOld != null ? tinchOld : tinch; kTop = tinchOld != null ? tTopO : tTop; kB = tinchOld != null ? tBO : tB; if (kNaqsh == null) kNaqsh = nusxa(m.koz.tugma); if (kB == null) kB = new double[3]; }
        Bosish o = yoz.get(yoz.size() - 1); oxB = o.b < 0 ? t : o.b;
        boolean boshida = moslik(kNaqsh) > .6; if (!boshida) ketdi = true;                                 // boshlang'ich holat qaytib keldi: bu endi keyingi urinish
        if (t - oxB < 1.0 && t - yoz.get(0).a < 8 && !(ketdi && boshida && !bosiqmi() && t - oxB > .25)) return;
        // tugadi
        if (o.b < 0) o.b = t;
        if (yoz.size() == 1 && o.b - o.a < Math.max(.075, davr * 1.5)) { kNaqsh = null; tozala(); return; }                      // yolg'iz qisqa miltillash usul emas
        double b0 = yoz.get(0).a; List<Yur> y = new ArrayList<>(); int j = 0;
        for (Yur v : yozY) { if (v.t < b0 - 1.2) j = v.d; else if (v.t <= oxB + .3) y.add(v); }
        double t0 = b0; if (!y.isEmpty() && y.get(0).t < t0) t0 = y.get(0).t;
        if (j != 0) { Yur v = new Yur(); v.d = j; v.t = t0; y.add(0, v); }
        usul = new ArrayList<>(yoz); yurish = y; for (Bosish b : usul) { b.a -= t0; b.b -= t0; } for (Yur v : yurish) v.t -= t0;
        naqsh = kNaqsh; toplik = usul.get(0).top && kTop; Bosish f = usul.get(0); bDx = f.dx; bDy = f.dy; bVy = f.vy;
        int n = usul.size(); ust = new double[n]; engA = new double[n]; tuz = new double[n]; tuzB = new double[n]; izlash = kam = tasdiq = rad = 0; ozgardi = true;
        bosqich = TAYYOR; kNaqsh = null; tozala();
        xabar = "Ko'rdim: " + n + " ta bosish, " + String.format(Locale.ROOT, "%.1f", usul.get(n - 1).b - usul.get(0).a) + " soniya. ▶ bos, takrorlayman";
    }

    /** Qaytadan ko'rsatish. */
    synchronized void korsatish() { toxta(); bosqich = KORSAT; kNaqsh = null; tozala(); xabar = "Bir marta o'zing ko'rsat"; }
    /** ▶: Gojo boshlagan holat kelishini kutadi. Kutayotganda yana bosilsa hoziroq boshlaydi. */
    synchronized void boshla(double t) {
        if (!bormi() || bosqich == TAKROR || bosqich == BAHO) return;
        if (bosqich == KUT) { majbur = true; return; }
        bosqich = KUT; mosT = -1; majbur = false; xabar = "O'sha holatni kutyapman. Hozir kerak bo'lsa ▶";
    }
    /** Ekranga tegilib, barmog'im uzilib qoldi. */
    synchronized void uzildi() { if (bosqich != TAKROR) return; navbat.clear(); bosqich = KUT; mosT = -1; majbur = false; xabar = "Barmog'im uzildi, yana kutyapman"; }
    synchronized void toxta() { if (bosqich == TAKROR) { q.yur(0); q.qoy(); } navbat.clear(); if (bosqich >= KUT) { bosqich = TAYYOR; xabar = "To'xtadim. ▶ bossang davom etaman"; } }

    synchronized void unut() { korsatish(); usul = new ArrayList<>(); tasdiq = rad = 0; ozgardi = false; }

    private static double oxshash(float[] a, float[] b) { double s = 0; for (int i = 0; i < a.length; i++) s += a[i] * b[i]; return s; }
    private double moslik(float[][] n) { double s = 0; for (int k = 0; k < 3; k++) s += Math.max(oxshash(n[k], m.koz.tugma[k]), k == 1 ? -1 : .3) * (k == 1 ? .6 : .2); return s; }
    private void kut(double t) {
        if (majbur) { ket(t); return; }
        if (bosiqmi()) { mosT = -1; return; }
        if (toplik) {                                                                                 // to'p Gojo boshlagan paytdagi joyiga yetishini kutadi
            double[] c = new double[3]; double k = kech;
            if (m.top.bor && m.top.nuqta() >= 4 && m.topgaNisbatan(t + k, c) && (c[2] > 0) == (bVy > 0) && Math.abs(c[2] - bVy) < 170 && Math.abs(c[0] - bDx) < 190) {
                double v = Math.max(60, Math.abs(c[2])), qol = (bDy - c[1]) / (c[2] >= 0 ? v : -v);        // o'sha balandlikka necha soniya qoldi
                if (qol < .02 && qol > -.12) { ket(t); return; }
            }
            return;
        }
        boolean mos = moslik(naqsh) > .6; if (mos) { if (mosT < 0) mosT = t; } else mosT = -1;
        if (mos && t - mosT > .7) ket(t);
    }

    // ================= takrorlash =================
    private final List<double[]> navbat = new ArrayList<>();            // {payt, tur, tugma/yo'nalish, davomiyligi}
    private double kech = .07;
    private void ket(double t) {
        majbur = false; tozala(); navbat.clear(); boshT = t + .04; double son = 0;
        for (Yur y : yurish) navbat.add(new double[]{boshT + y.t, 0, y.d, 0});
        if (yurish.isEmpty() || yurish.get(yurish.size() - 1).d != 0) navbat.add(new double[]{boshT + usul.get(usul.size() - 1).b + .3, 0, 0, 0});
        for (int i = 0; i < usul.size(); i++) {
            Bosish b = usul.get(i); double a = Math.max(0, b.a + ust[i] + tuz[i]), d = b.b - b.a;
            if (d < .25) navbat.add(new double[]{boshT + a, 1, b.k, Math.max(.07 + kam * .03, d)});
            else { navbat.add(new double[]{boshT + a, 2, b.k, 0}); navbat.add(new double[]{boshT + Math.max(a + .1, b.b + ust[i] + tuzB[i]), 3, 0, 0}); }
            son = Math.max(son, b.b);
        }
        navbat.sort((x, y) -> Double.compare(x[0], y[0])); tugaT = boshT + son + .9; bosqich = TAKROR; xabar = "Takrorlayapman...";
    }
    /** Juda tez-tez chaqiriladi: vaqti kelgan buyruqni bajaradi. */
    synchronized void tik(double t) {
        while (bosqich == TAKROR && !navbat.isEmpty() && t >= navbat.get(0)[0]) {
            double[] b = navbat.remove(0); int k = (int) b[2];
            if (b[1] == 0) q.yur(k); else if (b[1] == 1) q.bos(k, b[3]); else if (b[1] == 2) q.ushla(k); else q.qoy();
        }
    }
    synchronized boolean ishdami() { return bosqich == TAKROR; }

    /** O'z bosishlarimni Gojo'nikiga solishtirib, keyingi buyruqlarni farqiga qarab suraman. */
    private double farqTop; private boolean topBor; private double engFarq; private int engI; private boolean yetmadi;
    private void solishtir() {
        int n = usul.size(); Bosish[] o = new Bosish[n]; boolean[] b = new boolean[yoz.size()]; yetmadi = false; engFarq = 0; engI = -1; topBor = false;
        for (int i = 0, bosh = 0; i < n; i++) {                                                        // tartib bo'yicha juftlash
            double maq = boshT + kech + usul.get(i).a + ust[i]; int e = -1; double eng = .4;
            for (int j = bosh; j < yoz.size(); j++) if (!b[j] && yoz.get(j).k == usul.get(i).k && Math.abs(yoz.get(j).a - maq) < eng) { eng = Math.abs(yoz.get(j).a - maq); e = j; }
            if (e >= 0) { b[e] = true; o[i] = yoz.get(e); bosh = e + 1; } else yetmadi = true;
        }
        int z = 0; while (z < n && o[z] == null) z++;
        if (z < n) {
            double s0 = o[z].a - (usul.get(z).a + ust[z]); double v = s0 - boshT - tuz[z]; if (v > 0 && v < .5) kech += (v - kech) * .5;
            for (int i = z; i < n; i++) if (o[i] != null) {
                double f = o[i].a - s0 - usul.get(i).a - ust[i]; if (i > z) tuz[i] = chek(tuz[i] - f * .7);
                if (Math.abs(f) > Math.abs(engFarq)) { engFarq = f; engI = i; }
                if (usul.get(i).b - usul.get(i).a >= .25 && o[i].b > 0) { double g = o[i].b - s0 - usul.get(i).b - ust[i]; tuzB[i] = chek(tuzB[i] - g * .7); if (Math.abs(g) > Math.abs(engFarq)) { engFarq = g; engI = i; } }
            }
            Bosish x = o[n - 1], y = usul.get(n - 1); if (x != null && x.top && y.top) { topBor = true; farqTop = x.dy - y.dy; }
        }
        if (yetmadi && kam < 4) kam++;
        bosqich = BAHO; ozgardi = true; navbat.clear();
        xabar = "O'xshadimi? " + (z == n ? "(o'z bosishimni ko'rmadim)" : yetmadi ? "(bitta bosishim o'tmay qoldi)" : Math.abs(engFarq) < .03 ? "(vaqti senikidek)" : "(" + (engI + 1) + "-bosish " + son(engFarq) + ")");
    }
    private static double chek(double v) { return Math.max(-.25, Math.min(.25, v)); }
    private static String son(double f) { return String.format(Locale.ROOT, "%.2f s %s", Math.abs(f), f > 0 ? "kech" : "erta"); }

    private static final double[] QIDIR = {-.03, .03, -.06, .06, -.09, .09, -.12, .12};
    synchronized void baho(boolean togri, double t) {
        if (bosqich != BAHO) return; int i = usul.size() - 1; ozgardi = true;
        if (togri) { tasdiq++; engA = ust.clone(); izlash = 0; xabar = "✓ Shunday davom etaman"; }
        else {
            rad++;
            if (yetmadi) xabar = "✗ Bosishim o'tmagan edi, uzunroq bosaman";
            else if (Math.abs(engFarq) >= .03) xabar = "✗ " + (engI + 1) + "-bosishni " + (engFarq > 0 ? "ertaroq" : "kechroq") + " qilaman";
            else if (topBor && Math.abs(farqTop) > 12 && Math.abs(usul.get(i).vy) > 60) {
                double d = Math.max(-.06, Math.min(.06, -farqTop / usul.get(i).vy * .7)); ust[i] = chek(ust[i] + d);
                xabar = "✗ To'p " + (farqTop > 0 ? "pastroqda" : "balandroqda") + " edi, " + (d < 0 ? "ertaroq" : "kechroq") + " uraman";
            } else {
                int w = izlash / QIDIR.length % 2 == 1 && i > 0 ? i - 1 : i; ust = engA.clone(); ust[w] = chek(engA[w] + QIDIR[izlash++ % QIDIR.length]);
                xabar = "✗ " + (w + 1) + "-bosishni " + son(ust[w] - engA[w]).replace("kech", "kechroq").replace("erta", "ertaroq") + " sinab ko'raman";
            }
        }
        tozala(); bosqich = KUT; mosT = -1; majbur = false;
    }

    // ================= saqlash =================
    boolean ozgardi;
    private static String s(double v) { return String.format(Locale.ROOT, "%.4f", v); }
    synchronized String matn() {
        ozgardi = false; if (!bormi()) return "";
        StringBuilder b = new StringBuilder("usul " + tasdiq + " " + rad + " " + (toplik ? 1 : 0) + " " + s(bDx) + " " + s(bDy) + " " + s(bVy) + " " + s(kech) + " " + kam + "\n");
        for (int i = 0; i < usul.size(); i++) { Bosish x = usul.get(i); b.append("b " + x.k + " " + s(x.a) + " " + s(x.b) + " " + (x.top ? 1 : 0) + " " + s(x.dx) + " " + s(x.dy) + " " + s(x.vy) + " " + s(ust[i]) + " " + s(engA[i]) + " " + s(tuz[i]) + " " + s(tuzB[i]) + "\n"); }
        for (Yur y : yurish) b.append("y " + y.d + " " + s(y.t) + "\n");
        for (float[] n : naqsh) { b.append("n"); for (float v : n) b.append(' ').append(String.format(Locale.ROOT, "%.3f", v)); b.append('\n'); }
        return b.toString();
    }
    synchronized boolean oqi(String m) {
        List<Bosish> u = new ArrayList<>(); List<Yur> yy = new ArrayList<>(); List<float[]> n = new ArrayList<>(); List<double[]> z = new ArrayList<>();
        try {
            for (String l : m.split("\n")) {
                String[] a = l.trim().split(" "); double[] d = new double[a.length]; for (int i = 1; i < a.length; i++) d[i] = Double.parseDouble(a[i]);
                if (a[0].equals("usul")) { tasdiq = (int) d[1]; rad = (int) d[2]; toplik = d[3] > 0; bDx = d[4]; bDy = d[5]; bVy = d[6]; kech = d[7]; kam = (int) d[8]; }
                else if (a[0].equals("b")) { Bosish b = new Bosish(); b.k = (int) d[1]; b.a = d[2]; b.b = d[3]; b.top = d[4] > 0; b.dx = d[5]; b.dy = d[6]; b.vy = d[7]; u.add(b); z.add(d); }
                else if (a[0].equals("y")) { Yur y = new Yur(); y.d = (int) d[1]; y.t = d[2]; yy.add(y); }
                else if (a[0].equals("n")) { float[] f = new float[d.length - 1]; for (int i = 0; i < f.length; i++) f[i] = (float) d[i + 1]; n.add(f); }
            }
        } catch (RuntimeException e) { return false; }
        if (u.isEmpty() || n.size() != 3) return false;
        int k = u.size(); ust = new double[k]; engA = new double[k]; tuz = new double[k]; tuzB = new double[k];
        for (int i = 0; i < k; i++) { double[] d = z.get(i); ust[i] = d[8]; engA[i] = d[9]; tuz[i] = d[10]; tuzB[i] = d[11]; }
        usul = u; yurish = yy; naqsh = n.toArray(new float[0][]); bosqich = TAYYOR; xabar = "O'rgatgan usuling yodimda (" + k + " ta bosish). ▶ bos"; return true;
    }
    /** Jurnal uchun: usul va oxirgi urinishdagi bosishlar. */
    synchronized String batafsil() {
        StringBuilder b = new StringBuilder("usul:"); for (Bosish x : usul) b.append(String.format(Locale.ROOT, " %d@%.2f-%.2f%s", x.k, x.a, x.b, x.top ? String.format(Locale.ROOT, "(to'p %.0f,%.0f)", x.dx, x.dy) : ""));
        for (Yur y : yurish) b.append(String.format(Locale.ROOT, " joy%d@%.2f", y.d, y.t));
        b.append(" | meniki:"); for (Bosish x : yoz) b.append(String.format(Locale.ROOT, " %d@%.2f-%.2f%s", x.k, x.a - boshT - kech, x.b - boshT - kech, x.top ? String.format(Locale.ROOT, "(to'p %.0f,%.0f)", x.dx, x.dy) : ""));
        return b.append(String.format(Locale.ROOT, " | farq %.3f kech %.3f", engFarq, kech)).toString();
    }
}
