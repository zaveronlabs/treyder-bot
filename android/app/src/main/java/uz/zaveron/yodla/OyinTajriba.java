package uz.zaveron.yodla;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Kei'ning o'yin tajribasi: Gojo (yoki o'zi) nimani qanday vaziyatda qilgani. Yangi vaziyatda eng o'xshash
 * eski holatlarni topib, o'shalardan javob chiqaradi. Hammasi telefonda, faqat raqamlar saqlanadi.
 */
final class OyinTajriba {
    static final char PODACHA = 'P', SAKRASH = 'S', BLOK = 'B', QABUL = 'Q', TANLOV = 'T', YURISH = 'Y', HUJUM = 'H', NATIJA = 'N', QIYMAT = 'Z';
    static final class Namuna { char tur; String men = "", raqib = ""; double[] c, o; double w = 1; boolean asos; }
    /** Javob: o'rtacha natija va u nechta o'xshash holatga tayanishi. */
    static final class Javob { double[] o; double kuch; }

    final List<Namuna> hamma = new ArrayList<>();
    boolean ozgardi;

    /** Har xil o'lchovlar qancha farq qilsa "o'xshamaydi" deb hisoblanadi. */
    private static double[] keng(char t) {
        switch (t) {
            case SAKRASH: return new double[]{70, 60, 120};              // to'p qayerga tushadi, qancha baland, og'irlik kuchi
            case BLOK: return new double[]{80, 70, .35};                 // qayerdan uradi, balandlik, uchish vaqti
            case QABUL: return new double[]{140, 140, 70};
            case TANLOV: return new double[]{.3, .45, 80, .3, 110, 90};   // tomon, teginish, tushish joyi, vaqt, men, polga tushish
            case YURISH: return new double[]{.3, .5, 110, 110, .3, 60, .3};
            case HUJUM: return new double[]{60, .22, 90};
            default: return new double[]{1, 1, 1, 1, 1, 1, 1, 1};
        }
    }
    private static int chegara(char t) { return t == YURISH ? 1500 : t == TANLOV ? 600 : 300; }

    synchronized void qosh(char tur, String men, String raqib, double[] c, double[] o, double w) {
        Namuna n = new Namuna(); n.tur = tur; n.men = toza(men); n.raqib = toza(raqib); n.c = c; n.o = o; n.w = w;
        for (double v : c) if (Double.isNaN(v) || Double.isInfinite(v)) return;
        for (double v : o) if (Double.isNaN(v) || Double.isInfinite(v)) return;
        hamma.add(n); ozgardi = true;
        int s = 0; for (Namuna x : hamma) if (x.tur == tur && !x.asos) s++;
        if (s > chegara(tur)) for (int i = 0; i < hamma.size(); i++) if (hamma.get(i).tur == tur && !hamma.get(i).asos) { hamma.remove(i); break; }
    }
    void qoshAgar(boolean ha, char tur, String men, double[] c, double[] o) { if (ha) qosh(tur, men, "", c, o, 1); }
    private static String toza(String s) { return s == null ? "" : s.replaceAll("[^\\p{L}0-9]", ""); }

    /** men, raqib: shu nomdagi namunalar ustun; boshqalarniki kamroq hisobga olinadi. */
    synchronized Javob sora(char tur, String men, String raqib, double[] c) {
        men = toza(men); raqib = toza(raqib); double[] k = keng(tur); Javob j = new Javob(); double W = 0; int yosh = 0;
        for (int i = hamma.size() - 1; i >= 0; i--) {
            Namuna n = hamma.get(i); if (n.tur != tur || n.c.length != c.length) continue;
            double d = 0; for (int q = 0; q < c.length; q++) { double e = (c[q] - n.c[q]) / k[Math.min(q, k.length - 1)]; d += e * e; if (d > 18) break; }
            if (d > 18) continue;
            double w = n.w * Math.exp(-d / 2) * (n.asos ? .5 : 1);
            if (!men.isEmpty() && !men.equals(n.men)) w *= n.men.isEmpty() ? .6 : .3;
            if (!raqib.isEmpty() && !raqib.equals(n.raqib)) w *= n.raqib.isEmpty() ? .6 : .3;
            w *= Math.max(.35, 1 - yosh++ * .002);                      // yangi tajriba muhimroq
            if (j.o == null) j.o = new double[n.o.length]; if (n.o.length != j.o.length) continue;
            for (int q = 0; q < j.o.length; q++) j.o[q] += w * n.o[q]; W += w;
        }
        if (W > 0) for (int q = 0; q < j.o.length; q++) j.o[q] /= W;
        j.kuch = W; return j;
    }

    /** Tanlovlar ichidan har birining ulushi (0..n-1). */
    synchronized double[] ulush(char tur, String men, String raqib, double[] c, int soni) {
        double[] r = new double[soni + 1]; men = toza(men); raqib = toza(raqib); double[] k = keng(tur);
        for (Namuna n : hamma) {
            if (n.tur != tur || n.c.length != c.length) continue; int v = (int) n.o[0]; if (v < 0 || v >= soni) continue;
            double d = 0; for (int q = 0; q < c.length; q++) { double e = (c[q] - n.c[q]) / k[Math.min(q, k.length - 1)]; d += e * e; }
            if (d > 18) continue;
            double w = n.w * Math.exp(-d / 2) * (n.asos ? .5 : 1);
            if (!men.isEmpty() && !men.equals(n.men)) w *= .5;
            if (!raqib.isEmpty() && !raqib.equals(n.raqib)) w *= .5;
            r[v] += w; r[soni] += w;
        }
        return r;
    }

    // ---- nima foyda berdi: (kim, nima) -> yutilgan / jami ----
    synchronized void natija(String kalit, boolean yutdi) {
        for (Namuna n : hamma) if (n.tur == NATIJA && n.raqib.equals(toza(kalit))) { n.o[0] = n.o[0] * .97 + (yutdi ? 1 : 0); n.o[1] = n.o[1] * .97 + 1; ozgardi = true; return; }
        qosh(NATIJA, "", kalit, new double[]{0}, new double[]{yutdi ? 1 : 0, 1}, 1);
    }
    synchronized double foyda(String kalit, double boshi, double ishonch) {
        for (Namuna n : hamma) if (n.tur == NATIJA && n.raqib.equals(toza(kalit))) return (n.o[0] + boshi * ishonch) / (n.o[1] + ishonch);
        return boshi;
    }

    // ---- o'z tuzatishlari (vaqt va joy): keyingi safar noldan boshlamaydi ----
    synchronized double qiymat(String k) { for (Namuna n : hamma) if (n.tur == QIYMAT && n.raqib.equals(k)) return n.o[0]; return 0; }
    synchronized void qiymat(String k, double v) {
        for (Namuna n : hamma) if (n.tur == QIYMAT && n.raqib.equals(k)) { if (Math.abs(n.o[0] - v) > .0005) { n.o[0] = v; ozgardi = true; } return; }
        if (v != 0) qosh(QIYMAT, "", k, new double[]{0}, new double[]{v}, 1);
    }

    synchronized int soni(char tur, String raqib) { int s = 0; for (Namuna n : hamma) if (!n.asos && n.tur == tur && (raqib == null || n.raqib.equals(toza(raqib)))) s++; return s; }
    synchronized List<String> raqiblar() { List<String> r = new ArrayList<>(); for (int i = hamma.size() - 1; i >= 0; i--) { Namuna n = hamma.get(i); if (n.tur == HUJUM && !n.asos && !n.raqib.isEmpty() && !r.contains(n.raqib)) r.add(n.raqib); } return r; }
    /** Oddiy so'z bilan: birinchi qator nechta harakat, keyingilari har raqib haqida bittadan. */
    synchronized String tarif() {
        StringBuilder b = new StringBuilder();
        b.append(soni(SAKRASH, null) + soni(PODACHA, null) + soni(BLOK, null) + soni(QABUL, null) + soni(TANLOV, null) + soni(YURISH, null) / 5).append('\n');
        int k = 0;
        for (String r : raqiblar()) {
            int n = 0; double farq = 0, tush = 0, tez = 0;
            for (Namuna x : hamma) if (x.tur == HUJUM && !x.asos && x.raqib.equals(r) && x.o.length > 4) { n++; farq += x.o[0] - x.c[1]; tush += x.o[3]; tez += x.o[4]; }
            if (n < 2 || k++ >= 8) continue; farq /= n; tush /= n; tez /= n;
            b.append(r).append("|").append(n).append("|").append(farq < -.09 ? "to'pni balandda, erta uradi" : farq > .06 ? "to'pni pastga tushirib, kech uradi" : "o'z vaqtida uradi")
                    .append(tush < -420 ? ", ko'pincha orqaga" : tush > -220 ? ", ko'pincha to'r oldiga" : ", ko'pincha o'rtaga").append(tez > 900 ? ", zarbasi kuchli" : "").append('\n');
        }
        return b.toString();
    }
    synchronized void unut() { hamma.removeIf(n -> !n.asos); ozgardi = true; }

    // ---- saqlash ----
    synchronized String yoz(boolean asosiHam) {
        StringBuilder b = new StringBuilder();
        for (Namuna n : hamma) {
            if (n.asos && !asosiHam) continue;
            b.append(n.tur).append('|').append(n.men).append('|').append(n.raqib).append('|').append(String.format(Locale.ROOT, "%.2f", n.w)).append('|');
            for (int i = 0; i < n.c.length; i++) b.append(i > 0 ? "," : "").append(son(n.c[i])); b.append('|');
            for (int i = 0; i < n.o.length; i++) b.append(i > 0 ? "," : "").append(son(n.o[i])); b.append('\n');
        }
        return b.toString();
    }
    private static String son(double v) { return Math.abs(v) >= 20 ? String.valueOf(Math.round(v)) : String.format(Locale.ROOT, "%.3f", v); }
    synchronized void oqi(String s, boolean asos) {
        for (String q : s.split("\n")) try {
            String[] a = q.trim().split("\\|", -1); if (a.length < 6 || a[0].length() != 1) continue;
            Namuna n = new Namuna(); n.tur = a[0].charAt(0); n.men = a[1]; n.raqib = a[2]; n.w = Double.parseDouble(a[3]); n.c = sonlar(a[4]); n.o = sonlar(a[5]); n.asos = asos; hamma.add(n);
        } catch (RuntimeException e) { }
    }
    private static double[] sonlar(String s) { String[] a = s.split(","); double[] r = new double[a.length]; for (int i = 0; i < r.length; i++) r[i] = Double.parseDouble(a[i]); return r; }
}
