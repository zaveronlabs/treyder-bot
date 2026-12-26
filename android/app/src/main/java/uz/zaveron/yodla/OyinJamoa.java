package uz.zaveron.yodla;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Kim qayerda turibdi: oyoq tagidagi ismlarni kadrdan kadrga kuzatadi, ismini o'qitadi,
 * hisobni va raqib jamoasining nomini ham biladi. Joylar dunyoniki: x = ekran x + kamera.
 */
final class OyinJamoa {
    /** Rasm bo'lagidagi yozuvni o'qib beruvchi (telefonda alohida oqimda ishlaydi, javobi keyinroq keladi). */
    interface Oquvchi { boolean oqi(int kalit, int[] rgb, int w, int h); }

    static final class Odam {
        int id; double x, v, t, tOq = -9, kor; int en; Nom nom; int ovoz;
        boolean kesik, chala;                     // yozuvning bir qismi to'silgan; eni hali to'liq o'lchanmagan
    }
    static final class Nom {
        String ism; int soni, chap, ong; double en;
        final HashMap<String, Integer> yozilishi = new HashMap<>();
        boolean biznikimi() { return chap >= ong; }
    }

    final OyinKishi kishi = new OyinKishi();
    final List<Odam> odam = new ArrayList<>();
    final List<Nom> nomlar = new ArrayList<>();
    Nom menNom; private final Map<Nom, Double> menOvoz = new HashMap<>();
    int bizHisob = -1, ularHisob = -1; String raqibJamoa = "";
    int ochkoBiz, ochkoUlar;                      // shu matchda ko'rilgan ochkolar
    private int nBiz = -1, nUlar = -1, sBiz, sUlar; private final Map<String, Integer> jam = new HashMap<>();
    private double hisT = -9, jamT = -9; private int keyingi = 1; private double old;
    private Oquvchi oq; private final Map<Integer, Integer> kutilyapti = new HashMap<>();
    private final List<Object[]> javob = new ArrayList<>();
    static final int HB = -1, HU = -2, JU = -3;

    void oquvchi(Oquvchi o) { oq = o; }

    /** Yangi match: odamlar o'zgarishi mumkin. */
    void yangi() { odam.clear(); nomlar.clear(); menNom = null; menOvoz.clear(); bizHisob = ularHisob = nBiz = nUlar = -1; raqibJamoa = ""; jam.clear(); ochkoBiz = ochkoUlar = 0; }

    /** O'quvchidan javob (istalgan oqimdan). */
    void oqildi(int kalit, String s, double q) { synchronized (javob) { javob.add(new Object[]{kalit, s, q}); } }

    void kadr(int[] p, OyinKoz z, boolean match, double t, double torW, boolean torBilinadi) {
        List<Object[]> j = null;
        synchronized (javob) { if (!javob.isEmpty()) { j = new ArrayList<>(javob); javob.clear(); } }
        if (j != null) for (Object[] a : j) qabul((Integer) a[0], (String) a[1], (Double) a[2], torW, torBilinadi);
        if (!match) { kishi.n = 0; if (t - old > .4) odam.clear(); return; }
        if (t - old > .4 || Math.abs(z.siljish) >= 43) odam.clear();                 // kamera boshqa joyga sakradi
        kishi.kor(p, z.taxminiy ? -1 : z.polY); if (kishi.n > 0) z.ismQatori(kishi.qator);
        double d = Math.min(.3, Math.max(.001, t - old)); old = t;
        moslash(z.kamera, t, d, z.torBor ? z.torX : -1);
        for (Odam o : odam) if (torBilinadi && o.nom != null && o.kor == t && Math.abs(o.x - torW) > 45) { if (o.x < torW) o.nom.chap++; else o.nom.ong++; }
        if (oq == null) return;
        // ismini bilmaganlarni (yoki ancha tekshirilmaganlarni) o'qitamiz, kadriga bittadan
        Odam e = null; double eng = 0;
        for (Odam o : odam) {
            if (o.kor != t || o.kesik || o.chala) continue;
            double q = (t - o.tOq) * (o.nom == null ? 12 : o.ovoz < 4 ? 5 : 1.6);
            if (q > 1 && q > eng) { eng = q; e = o; }
        }
        if (e != null && kishi.qator > 12) {
            int w = e.en + 9, x0 = (int) Math.round(e.x - z.kamera - e.en / 2.0) - 4;
            if (x0 >= 0 && x0 + w < OyinKoz.W && yubor(e.id, p, x0, kishi.qator - 9, w, 20)) e.tOq = t;
        } else if (t - hisT > .8) {
            hisT = t; if (oqmi(p, 575, 612)) yubor(HB, p, 580, 44, 27, 18); if (oqmi(p, 668, 705)) yubor(HU, p, 674, 44, 27, 18);
        } else if (t - jamT > 3 && raqibJamoa.isEmpty()) { jamT = t; yubor(JU, p, 676, 17, 230, 20); }
    }

    /** Hisob katagining foni oppoqmi (ba'zan so'nib turadi yoki sariq bo'lib yonadi). */
    private static boolean oqmi(int[] p, int a, int b) {
        int n = 0, s = 0; for (int x = a; x <= b; x++) { int c = p[58 * OyinKoz.W + x]; if (Math.min(c >> 16 & 255, Math.min(c >> 8 & 255, c & 255)) > 205) n++; s++; }
        return n * 10 > s * 4;
    }

    private boolean yubor(int k, int[] p, int x0, int y0, int w, int h) {
        int[] r = new int[w * h];
        for (int y = 0; y < h; y++) System.arraycopy(p, (y0 + y) * OyinKoz.W + x0, r, y * w, w);
        return oq.oqi(k, r, w, h);
    }

    // ---- kuzatish ----
    private void moslash(double kam, double t, double d, double tor) {
        int n = kishi.n, m = odam.size(); int[] olindi = new int[n]; boolean[] topildi = new boolean[m];
        for (Odam o : odam) o.kesik = true;
        // eng yaqin juftlardan boshlab bog'laymiz; bitta yozuvni ikki odam faqat yozuvlar ustma-ust tushganda oladi
        for (int davr = 0; davr < m; davr++) {
            double eng = 1e9, qx = 0; int qo = -1, qi = -1; boolean kes = false;
            for (int k = 0; k < m; k++) if (!topildi[k]) {
                Odam o = odam.get(k); double px = o.x + o.v * Math.min(.25, t - o.t), chek = 24 + Math.min(46, 300 * (t - o.t));
                for (int i = 0; i < n; i++) {
                    double a = kishi.x0[i] + kam, b = kishi.x1[i] + kam, en = b - a + 1, c, jar = 0; boolean q = Math.abs(en - o.en) <= 6;
                    if (olindi[i] > 0 && en < olindi[i] + 9) continue;
                    if (q) c = (a + b) / 2;
                    else {
                        double l = a + o.en / 2.0, r = b - o.en / 2.0;       // qaysi cheti butun
                        boolean cT = tor > 0 && Math.abs(kishi.x0[i] - tor) < 22 || kishi.x0[i] < 8, oT = tor > 0 && Math.abs(kishi.x1[i] - tor) < 22 || kishi.x1[i] > OyinKoz.W - 9;
                        c = cT && !oT ? r : oT && !cT ? l : Math.abs(l - px) < Math.abs(r - px) ? l : r;
                        jar = cT || oT ? 5 : en > o.en ? 8 : 14 + (o.en - en) * .5;
                    }
                    double f = Math.abs(c - px); if (f > chek) continue;
                    f += jar + (o.nom == null ? 6 : 0);
                    if (f < eng) { eng = f; qo = k; qi = i; qx = c; kes = !q; }
                }
            }
            if (qo < 0) break;
            Odam o = odam.get(qo); double dt = Math.max(.01, t - o.t), v = Math.max(-900, Math.min(900, (qx - o.x) / dt));
            int en = kishi.x1[qi] - kishi.x0[qi] + 1; boolean chet = chetda(qi, tor);
            if (o.chala && !chet && en <= 80) { if (en > o.en + 4) qx = (kishi.x0[qi] + kishi.x1[qi]) / 2.0 + kam; o.en = en; o.chala = false; kes = false; }
            o.v += (v - o.v) * (dt > .15 ? 1 : .5); o.x = qx; o.t = o.kor = t; o.kesik = kes; topildi[qo] = true; olindi[qi] = Math.max(olindi[qi], o.en);
        }
        for (int i = odam.size() - 1; i >= 0; i--) { Odam o = odam.get(i); if (t - o.kor > (o.nom == null ? .3 : 1.5)) odam.remove(i); }
        for (int i = 0; i < n; i++) if (olindi[i] == 0 && odam.size() < 12) {
            Odam o = new Odam(); o.id = keyingi++; if (keyingi > 1 << 20) keyingi = 1; o.en = kishi.x1[i] - kishi.x0[i] + 1; o.x = (kishi.x0[i] + kishi.x1[i]) / 2.0 + kam; o.t = o.kor = t;
            o.chala = chetda(i, tor); o.kesik = o.en > 75; odam.add(o);
        }
    }

    private boolean chetda(int i, double tor) { return tor > 0 && (Math.abs(kishi.x0[i] - tor) < 22 || Math.abs(kishi.x1[i] - tor) < 22) || kishi.x0[i] < 8 || kishi.x1[i] > OyinKoz.W - 9; }

    // ---- ismlar ----
    private static String tozala(String s) { StringBuilder b = new StringBuilder(); for (char c : s.toCharArray()) if (Character.isLetter(c)) b.append(c); return b.toString(); }

    static int masofa(String a, String b) {
        a = a.toLowerCase(java.util.Locale.ROOT); b = b.toLowerCase(java.util.Locale.ROOT);
        int[] p = new int[b.length() + 1]; for (int j = 0; j < p.length; j++) p[j] = j;
        for (int i = 1; i <= a.length(); i++) { int d = p[0]; p[0] = i; for (int j = 1; j < p.length; j++) { int s = p[j]; char x = a.charAt(i - 1), y = b.charAt(j - 1); p[j] = Math.min(Math.min(p[j], p[j - 1]) + 1, d + (x == y ? 0 : 1)); d = s; } }
        return p[b.length()];
    }

    private Nom top(String s, double q) {
        Nom e = null; double eng = .36;
        for (Nom n : nomlar) {
            double m = masofa(s, n.ism) / (double) Math.max(s.length(), n.ism.length());
            String a = s.toLowerCase(java.util.Locale.ROOT), b = n.ism.toLowerCase(java.util.Locale.ROOT);
            if (a.length() >= 4 && a.length() < b.length() && (b.startsWith(a) || b.endsWith(a))) m = .05;
            if (m < eng) { eng = m; e = n; }
        }
        String kich = s.toLowerCase(java.util.Locale.ROOT);
        if (e == null && q > .85) for (Nom n : nomlar) { String b = n.ism.toLowerCase(java.util.Locale.ROOT); if (b.length() >= 3 && b.length() < s.length() && s.length() < 13 && (kich.startsWith(b) || kich.endsWith(b)) && n.soni < 4) { n.ism = s; n.yozilishi.clear(); return n; } }
        if (e != null) return e;
        if (q < .8 || s.length() < 3 || s.length() > 14 || nomlar.size() > 24) return null;
        e = new Nom(); e.ism = s; nomlar.add(e); return e;
    }

    private void qabul(int k, String s, double q, double torW, boolean tb) {
        if (k == HB || k == HU) { hisob(k == HB, s, q); return; }
        if (k == JU) {
            s = s.replaceAll("[^\\p{L}0-9 ]", "").trim(); if (q < .75 || s.length() < 3) return;
            int n = jam.merge(s, 1, Integer::sum); if (n >= 2) raqibJamoa = s; return;
        }
        s = tozala(s); if (s.length() < 3 || q < .6) return;
        Odam o = null; for (Odam x : odam) if (x.id == k) o = x;
        if (o == null || o.en > 95) return;
        Nom n = top(s, q); if (n == null) return;
        n.soni++; int y = n.yozilishi.merge(s, 1, Integer::sum);
        if (s.length() >= n.ism.length() && (y > n.yozilishi.getOrDefault(n.ism, 0) || y == n.yozilishi.getOrDefault(n.ism, 0) && s.length() > n.ism.length())) n.ism = s;
        // yangi o'qilgan ism eskisidan ustun; bitta ismda ikki odam bo'lmaydi
        if (n == o.nom) o.ovoz++; else { o.nom = n; o.ovoz = 1; }
        for (int i = odam.size() - 1; i >= 0; i--) { Odam b = odam.get(i); if (b != o && b.nom == n) { if (b.kor == o.kor && b.tOq > o.tOq - .5 && b.ovoz > 1) { o.nom = null; o.ovoz = 0; return; } odam.remove(i); } }
        Nom e = n;
        if (n == e && s.length() >= n.ism.length()) n.en = n.en == 0 ? o.en : n.en + (o.en - n.en) * .2;
    }

    private void hisob(boolean biz, String s, double q) {
        s = s.trim().replaceAll("^[oOD。QU]$", "0"); if (q < (s.equals("0") ? .4 : .75) || !s.matches("[0-9]{1,2}")) return;
        int v = Integer.parseInt(s); if (v > 40) return;
        if (biz) { if (v == nBiz) sBiz++; else { nBiz = v; sBiz = 1; } if (sBiz >= 2 && v != bizHisob) { if (bizHisob >= 0 && v == bizHisob + 1) ochkoBiz++; bizHisob = v; } }
        else { if (v == nUlar) sUlar++; else { nUlar = v; sUlar = 1; } if (sUlar >= 2 && v != ularHisob) { if (ularHisob >= 0 && v == ularHisob + 1) ochkoUlar++; ularHisob = v; } }
    }

    // ---- so'rovlar ----
    String tanilgan() {
        StringBuilder b = new StringBuilder(); int n = 0;
        for (Nom m : nomlar) if (m.soni >= 3 && n < 8) { b.append(n++ > 0 ? ", " : "").append(m.ism); if (m == menNom) b.append(" (sen)"); }
        return b.toString();
    }
    /** Boshim ustidagi belgi qaysi ismning tepasida ko'proq turgan bo'lsa, o'sha men. */
    void belgi(double x, double t) {
        int yaqin = 0; for (Odam o : odam) if (o.nom != null && o.kor == t && Math.abs(o.x - x) < 45) yaqin++;
        Nom e = null; double eng = 0, ikki = 0;
        for (Odam o : odam) if (o.nom != null && o.kor == t && !o.kesik) {
            double d = Math.abs(o.x - x), v = menOvoz.getOrDefault(o.nom, 0.0);
            if (d < 13 && yaqin == 1) v += 1; else if (d > 60) v -= .7;                // belgi boshqa joyda, demak bu men emas
            menOvoz.put(o.nom, Math.max(-60, Math.min(80, v)));
        }
        for (Map.Entry<Nom, Double> m : menOvoz.entrySet()) if (m.getValue() > eng) { ikki = eng; eng = m.getValue(); e = m.getKey(); } else ikki = Math.max(ikki, m.getValue());
        if (e != null && eng >= 8 && eng > ikki + 6) menNom = e; else if (menNom != null && menOvoz.getOrDefault(menNom, 0.0) < -8) menNom = null;
    }
    Odam men() { Odam e = null; if (menNom != null) for (Odam o : odam) if (o.nom == menNom && (e == null || o.kor > e.kor)) e = o; return e; }
    /** Shu joyga eng yaqin raqib (yoki sherik). */
    Odam yaqin(double x, boolean raqib, double torW, double chek) {
        Odam e = null; double eng = chek;
        for (Odam o : odam) {
            if (o.nom == menNom && o.nom != null) continue;
            boolean r = o.nom != null && o.nom.chap + o.nom.ong > 8 ? !o.nom.biznikimi() : o.x > torW;
            if (r != raqib) continue; double d = Math.abs(o.x - x); if (d < eng) { eng = d; e = o; }
        }
        return e;
    }
}
