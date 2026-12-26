package uz.zaveron.yodla;

/**
 * The Spike'da hozir qaysi tugma bosilganini rasmning o'zidan o'qiydi: bosilgan tugma to'qroq bo'ladi,
 * joystikning ichki halqasi yonga suriladi. Shu tufayli Gojo o'ynaganda Kei uning har bir harakatini ko'radi.
 */
final class OyinKirish {
    static final int YOQ = -1, BOSH = 0, BOSILGAN = 1;
    /** Uch tugma: yo'q, bo'sh, bosilgan. */
    final int[] tug = {YOQ, YOQ, YOQ};
    /** Joystik: -1 chap, 0 o'rtada, 1 o'ng; 2 = ko'rinmayapti. */
    int joy = 2;
    /** Tugmalar ekranda turibdimi (match ichidamizmi). */
    boolean bor; private final double[] Q1 = new double[3], Q = new double[3];

    private static final int CY = 492;
    private final int[] ich = new int[64], tash = new int[64], nis = new int[64];
    private static final double[][] J = {{169.5, 255}, {141.5, 208.5}, {216.5, 281.5}};
    private static final int[] JY = {0, -1, 1};

    void kor(int[] p) {
        int n = 0;
        for (int k = 0; k < 3; k++) {
            int cx = OyinKoz.TX[k], a = 0, b = 0;
            for (int d = 0; d < 48; d++) {
                double t = d * Math.PI / 24, c = Math.cos(t), s = Math.sin(t);
                if (s > .5) continue;
                ich[a++] = yor(p, (int) (cx + 47 * c), (int) (CY + 47 * s));
                tash[b++] = yor(p, (int) (cx + 60 * c), (int) (CY + 60 * s));
            }
            for (int i = 0; i < a; i++) nis[i] = (ich[i] + 3) * 1000 / (tash[i] + 3);
            java.util.Arrays.sort(ich, 0, a); java.util.Arrays.sort(tash, 0, b); java.util.Arrays.sort(nis, 0, a);
            Q[k] = (ich[a / 2] + 3) / (tash[b / 2] + 3.0); Q1[k] = nis[a / 2] / 1000.0;
        }
        // Tugma shaffof qora doira: bo'shi fonni 0.65, bosilgani 0.50 baravar qiladi, yo'g'i 1.0. Boshqacha son chiqsa ekran chaqnagan: eskisi qoladi
        for (int k = 0; k < 3; k++) {
            boolean toza = true; for (int i = 0; i < 3; i++) if (i != k) { double v = Q[i]; toza &= v > .44 && v < .74 || v > .84 && v < 1.16; }
            double q = Q[k];
            if (q > .84) { if (q < 1.16) tug[k] = YOQ; }
            else if (tug[k] == BOSILGAN) { if (q > .59) tug[k] = BOSH; }
            else tug[k] = q > .44 && q < .55 && Q1[k] < .80 && toza ? (tug[k] == YOQ ? BOSH : BOSILGAN) : q < .57 && tug[k] != YOQ ? tug[k] : BOSH;
            if (tug[k] != YOQ) n++;
        }
        double eng = 11; int qi = -1;
        for (int i = 0; i < 3; i++) { double s = Math.min(uch(p, J[i][0]), uch(p, J[i][1])); if (s > eng) { eng = s; qi = i; } }
        joy = qi < 0 ? 2 : JY[qi];
        bor = n >= 2 || joy != 2 && n >= 1;
    }

    private static int yor(int[] p, int x, int y) { int c = p[y * OyinKoz.W + x]; return ((c >> 16 & 255) + 2 * (c >> 8 & 255) + (c & 255)) / 4; }
    private static int oz(int[] p, int x, int y) { int c = p[y * OyinKoz.W + x]; return Math.min(c >> 16 & 255, Math.min(c >> 8 & 255, c & 255)); }

    /** Joystikdagi kichik uchburchak shu yerdami: o'rtasi atrofidan qancha yorug'. */
    private static double uch(int[] p, double x) {
        int x0 = (int) Math.round(x); double a = 0, b = 0; int n = 0, m = 0;
        for (int y = 487; y <= 496; y++) for (int d = -2; d <= 2; d++) { a += oz(p, x0 + d, y); n++; }
        for (int y = 487; y <= 496; y++) for (int d = 9; d <= 11; d++) { b += Math.max(oz(p, x0 - d, y), 0) + oz(p, x0 + d, y); m += 2; }
        return a / n - b / m;
    }
}
