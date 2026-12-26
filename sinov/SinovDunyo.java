package uz.zaveron.yodla;
/** Sinov uchun soxta voleybol: o'yinning ranglari va vaqtlariga o'xshash oddiy dunyo. Haqiqiy ilovaga qo'shilmaydi. */
public class SinovDunyo {
    static final int W = 1280, H = 576, POL = 343;
    double t, cam = -900, mx = -560, my = -3, bx = -540, by = -20, bvx, bvy, g = 620, bt, tk; int holat = OyinKoz.PODACHA;  // dunyo: to'r x=0
    double sakT = -1, bos1 = -1, blokT = -1, keyT = 9e9, holatT; int bosq, joy, tomon, teg; boolean ushla, uchmoqda, nur; java.util.Random r = new java.util.Random(7);
    public StringBuilder log = new StringBuilder(); public int ace, aceYoq, zarba, zarbaYoq, blok, blokYoq;
    double tushX, tushT;
    void l(String s) { log.append(String.format("%.2f [dunyo] %s%n", t, s)); }
    // to'p (x,y) dan ketib, s soniyadan keyin (x2,y2) da bo'ladi
    void ot(double x2, double y2, double s) { bvx = (x2 - bx) / s; bvy = (y2 - by - g * s * s / 2) / s; uchmoqda = true; keyT = t + s; }
    public void yangi() { holat = OyinKoz.PODACHA; holatT = t; mx = -560; my = -3; bx = mx + 12; by = -10; uchmoqda = false; podacha = false; tomon = teg = 0; sakT = bos1 = blokT = zT = -1; keyT = 9e9; ushla = false; nur = false; g = 620; }
    public void past(int k) { bosiq = k;                // o'ng tugma bosildi
        if (holat == OyinKoz.PODACHA && k == 1 && !uchmoqda) { ushla = true; bos1 = t; }
        else if (holat == OyinKoz.TOR && k == 1) { ushla = true; }
        else if (holat == OyinKoz.YER && k == 2 && sakT < 0) { sakT = t; l("sakradi x=" + (int) mx); }
        else if (holat == OyinKoz.HAVO && (k == 2 || k == 1) && t - sakT > .8 * sakTez && zT < 0) zT = t + .05;
    }
    double zT = -1; public double blokEhtimol = .5;
    void urish() {
        double dx = bx - mx, dy = by - my; zT = -1;
        boolean ok = uchmoqda && Math.abs(dx) < 55 && Math.abs(dy + 8) < 42 && tomon == 0;
        if (podacha) { if (ok) { ace++; l("PODACHA TEGDI dx=" + (int) dx + " dy=" + (int) dy); bx = mx; ot(330, 60, .5); tomon = 1; teg = 0; } else { aceYoq++; l("podacha tegmadi dx=" + (int) dx + " dy=" + (int) dy); } podacha = false; }
        else if (ok) { zarba++; l("ZARBA TEGDI dx=" + (int) dx + " dy=" + (int) dy); ot(400, 70, .45); tomon = 1; teg = 0; nur = false; g = 620; } else { zarbaYoq++; l("zarba tegmadi dx=" + (int) dx + " dy=" + (int) dy); }
    }
    boolean podacha;
    public void kotar(int k) { bosiq = -1;
        if (holat == OyinKoz.PODACHA && ushla) { ushla = false; if (t - bos1 > .55) { podacha = true; bx = mx + 14; by = -20; uchmoqda = true; ot(mx + 175, -205, otS); keyT = 9e9; tk = t; l("to'p tashlandi kuch=" + String.format("%.2f", t - bos1)); } }
        else if (holat == OyinKoz.TOR && ushla) { ushla = false; blokT = t; l("blok sakradi"); }
    }
    public void qadam(double dt) {
        t += dt;
        if (holat == OyinKoz.PODACHA && podacha && t - tk > .45) holat = OyinKoz.YER;
        if (sakT >= 0) {
            double d = (t - sakT) / sakTez;
            if (d < .15) mx += 600 * dt * (joy > 0 ? 1 : 0); else if (d > .55) { if (d > .61) holat = OyinKoz.HAVO; double q = d - .55; my = q < .6 ? -3 - 212 * Math.pow(q / .6, .55) : -215 + 700 * (q - .6) * (q - .6); mx += joy * 90 * dt; if (my > -3) { my = -3; sakT = -1; holat = OyinKoz.YER; } }
        } else if (blokT >= 0) { double d = t - blokT; holat = d > .1 ? OyinKoz.HAVO : holat; my = d < .1 ? -3 : d < .5 ? -3 - 172 * Math.pow((d - .1) / .4, .6) : -175 + 700 * (d - .5) * (d - .5); if (my > -3) { my = -3; blokT = -1; holat = OyinKoz.YER; } }
        else if (!(holat == OyinKoz.PODACHA)) { if (!ushla) mx = Math.max(-700, Math.min(-18, mx + joy * 700 * dt)); holat = mx > -40 && (tomon == 1 || ushla) ? OyinKoz.TOR : OyinKoz.YER; }
        else mx = Math.max(-640, Math.min(-500, mx + joy * 200 * dt));
        for (int i = 0; i < 3; i++) { double w = tomon == 1 && teg == 2 && i == uradi ? uradiX : new double[]{60, 230, 420}[i]; double dd = w - rx[i]; rx[i] += Math.max(-500 * dt, Math.min(500 * dt, dd)); }
        if (uchmoqda) { bx += bvx * dt; by += bvy * dt + g * dt * dt / 2; bvy += g * dt; }
        if (zT > 0 && t >= zT) urish();
        if (t >= keyT) { keyT = 9e9; teginish(); }
        if (uchmoqda && by > 74) { l("to'p tushdi x=" + (int) bx); uchmoqda = false; yangiT = t + 1.2; }
        if (mashqZal && tomon == 1 && yangiT < 0) yangiT = t + 1.5;
        if (yangiT > 0 && t > yangiT) { yangiT = -1; yangi(); }
        cam += ((bx - 800) - cam) * Math.min(1, 5 * dt);
    }
    double yangiT = -1, uradiX; int uradi; public double[] ERTA = {.30, 0, .0}; public boolean mashqZal; public double sakTez = 1, otS = 1.66; public int[] urB = new int[3], urT = new int[3];
    void teginish() {
        if (tomon == 1) {
            teg++;
            if (teg == 1) { nur = false; g = 620; by = 40; ot(150 + r.nextInt(120), -110, 1.5); }
            else if (teg == 2) { uradi = r.nextInt(3); double s = 1.15 + r.nextDouble() * .5; ot(90 + r.nextInt(220), -198, s); keyT = t + s - ERTA[uradi]; uradiX = bx + bvx * (s - ERTA[uradi]); }
            else { // raqib uradi
                double d = blokT < 0 ? -1 : t - blokT; boolean ok = d > .18 && d < .75 && mx > -45;
                if (ok) blok++; else blokYoq++; if (ok) urT[uradi]++; urB[uradi]++;
                if (ok && r.nextDouble() < blokEhtimol) { l("BLOK TUTDI " + String.format("%.2f", d)); ot(160, 72, .45); tomon = 2; }
                else { l((ok ? "blokdan o'tdi " : "blok kech/erta ") + String.format("%.2f", d)); tomon = 0; teg = 0; ot(-300 - r.nextInt(200), 40, .5); }
            }
        } else if (tomon == 0) {
            teg++;
            if (teg == 1) { by = 40; ot(-190 - r.nextInt(80), -130, 1.5); }
            else if (teg == 2) { nur = r.nextInt(3) == 0; g = nur ? 450 : 620; ot(-50 - r.nextInt(90), -215, 1.45 + r.nextDouble() * .35); keyT += .35; }
            else { l("sherik urdi"); nur = false; g = 620; tomon = 1; teg = 0; ot(350, 50, .6); }
        }
    }
    // ---- chizish ----
    int[] p;
    void tort(int x0, int y0, int x1, int y1, int c) { for (int y = Math.max(0, y0); y < Math.min(H, y1); y++) for (int x = Math.max(0, x0); x < Math.min(W, x1); x++) p[y * W + x] = c; }
    public void chiz(int[] q) {
        p = q; int c = (int) Math.round(cam);
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
            int w = x + c, v;
            if (y < 165) v = (Math.floorMod(w, 53) < 3 || y % 38 < 3) ? 0x3a1a22 : 0x5a2a36;
            else if (y < 200) v = Math.floorMod(w, 400) < 20 ? 0x303030 : 0x8c857f;
            else if (y < 298) v = Math.floorMod(w, 370) < 110 ? 0x8f8f92 : (y % 14 < 2 ? 0x2c1d15 : 0x3f2a1e);
            else if (y < 336) v = Math.floorMod(w, 218) < 109 ? 0xd0ccc5 : 0x3f7daf;
            else if (y < POL + 1) v = 0xd4c49f;
            else { boolean ich = y > 382 && y < 492 && w > -545 - (y - 382) * .25 && w < 545 + (y - 382) * .25; boolean chiziq = ich && (y < 388 || y > 485 || Math.abs(Math.abs(w) - 540 - (y - 382) * .25) < 6 || Math.abs(Math.abs(w) - 180) < 5); v = chiziq ? 0xfcfefc : ich ? 0x97be98 : y > 495 ? 0x4a90cc : 0x387eb7; }
            p[y * W + x] = v;
        }
        int nx = -c; tort(nx - 18, 273, nx + 18, 395, 0x24348c); tort(nx - 10, 395, nx + 10, 510, 0x0a5aa4);
        // tushish halqasi
        if (uchmoqda && bvy > -900) { double s = (-bvy + Math.sqrt(Math.max(0, bvy * bvy + 2 * g * (74 - by)))) / g; double lx = bx + bvx * s - c; for (int k = 0; k < 90; k++) { int x = (int) Math.round(lx + 14 * Math.cos(k * Math.PI / 45)), y = (int) Math.round(417 + 6.5 * Math.sin(k * Math.PI / 45)); tort(x - 1, y - 1, x + 1, y + 1, 0xfcfffc); } }
        // o'yinchi
        int x = (int) Math.round(mx - c), y = (int) Math.round(my + POL);
        tort(x - 8, y + 20, x + 8, y + 34, 0xe0b040); tort(x - 10, y + 34, x + 10, y + 62, 0x2b2522); tort(x - 8, y + 62, x + 8, y + 92, 0x7a7a7c);
        for (int d = -8; d <= 8; d++) { int yy = y - Math.abs(d) * 9 / 8; tort(x + d, yy - 5 + Math.abs(d) / 3, x + d + 1, yy + 1, 0x7ab4fc); }
        for (int d = -8; d <= 8; d++) { int hh = Math.max(1, (int) (9 - 3.2 * Math.sqrt(Math.abs(d)) * 1.0)); tort(x + 20 + d, y - 1 - hh, x + 21 + d, y - 1 + hh, 0xe4ff40); }
        // to'p
        int px = (int) Math.round(bx - c), py = (int) Math.round(by + POL);
        if (nur) for (int k = 0; k < 360; k += 3) for (int rr = 15; rr < 18; rr++) { int xx = (int) (px + rr * Math.cos(Math.toRadians(k))), yy = (int) (py + rr * Math.sin(Math.toRadians(k))); tort(xx, yy, xx + 1, yy + 1, 0xf5e4f4); }
        for (int j = -7; j <= 7; j++) for (int i = -7; i <= 7; i++) if (i * i + j * j < 44) tort(px + i, py + j, px + i + 1, py + j + 1, (i * 3 + j) % 11 == 0 && i > 0 ? 0xc03040 : 0xece6e4);
        if (py < -8) for (int j = 0; j < 9; j++) tort(px - j / 2 - 1, 2 + j, px + j / 2 + 2, 3 + j, 0xffffff);
        // tablo
        tort(365, 18, 600, 24, 0xffffff); tort(680, 18, 940, 24, 0x903040); for (int j = 0; j < 40; j++) tort(610, 20 + j, 670, 21 + j, 0xf0d818);
        if (rang > 0) for (int i = 0; i < p.length; i++) p[i] = boya(p[i], rang);
        // tugmalar: haqiqiy o'yindagidek bosilgani to'qroq, joystik halqasi yonga suriladi
        boolean pod = holat == OyinKoz.PODACHA, hv = holat == OyinKoz.HAVO;
        for (int k = 0; k < 3; k++) if (!(hv && k == 0)) doira(OyinKoz.TX[k], 492, bosiq == k ? 52 : 55, bosiq == k ? .5 : .65);
        for (int y0 = 450; y0 < 535; y0++) for (int x0 = 110; x0 < 314; x0++) xira(x0, y0, joy == 0 ? .63 : .5);
        double[][] ar = {{169.5, 255}, {141.5, 208.5}, {216.5, 281.5}}; for (double v : ar[joy == 0 ? 0 : joy < 0 ? 1 : 2]) tort((int) Math.round(v) - 2, 486, (int) Math.round(v) + 3, 498, 0xc8d8e0);
        String nq = OyinNaqsh.S[holat == OyinKoz.YER ? 0 : hv ? 1 : pod ? 2 : 3];
        for (int j = 0; j < 16; j++) for (int i = 0; i < 16; i++) { int v = 90 + (nq.charAt(j * 16 + i) - 0x180) * 45 / 100; v = Math.max(0, Math.min(255, v)); int cc = v << 16 | v << 8 | v; tort(OyinKoz.TX[1] - 32 + i * 4, OyinKoz.TY - 34 + j * 4, OyinKoz.TX[1] - 28 + i * 4, OyinKoz.TY - 30 + j * 4, cc); }
        // ismlar: har birining eni har xil chiziqchalar, sinovdagi o'quvchi enidan taniydi
        yx = new double[]{mx - c, -330 - c, rx[0] - c, rx[1] - c, rx[2] - c};
        yozuv(mx - c, 48); for (int i = 0; i < rx.length; i++) if (tomon == 1 || true) { yozuv(rx[i] - c, 22 + i * 9); odam((int) (rx[i] - c), (int) (POL + ry[i])); }
        yozuv(-330 - c, 58);
    }
    public int rang = 0;
 static int boya(int c,int t){int r=c>>16&255,g=c>>8&255,b=c&255;if(b>190&&g>140&&r>85||Math.max(r,Math.max(g,b))<45)return c;
  if(b-r>40&&b>=g+18){int y=(r+2*g+b)/4;return t==1?rgb(y*1.35,y*.95,y*.55):t==2?rgb(y*.75,y*1.15,y*.8):rgb(y*1.0,y*.98,y*.95);}      // ko'k pol, hoshiya, ustun
  if(g-r>18&&g-b>12){int y=(r+2*g+b)/4;return t==1?rgb(y*1.25,y*1.0,y*.7):t==2?rgb(y*1.3,y*.85,y*.7):rgb(y*.7,y*.9,y*1.35);}return c;}
 static int rgb(double r,double g,double b){return cl(r)<<16|cl(g)<<8|cl(b);}static int cl(double v){return(int)Math.max(0,Math.min(255,v));}
    public int bosiq = -1; public double[] rx = {60, 230, 420}, ry = {-3, -3, -3}; public static final String[] RI = {"Tez", "Baland", "Past"}; public static final int MEN_EN = 48, SHERIK_EN = 58;
    void odam(int x, int y) { tort(x - 8, y + 20, x + 8, y + 34, 0xb02020); tort(x - 10, y + 34, x + 10, y + 62, 0x301018); tort(x - 7, y + 62, x + 7, y + 90, 0xc09070); }
    public boolean yozuvsiz; public double[] yx = new double[5];
    void yozuv(double x, int en) { if (yozuvsiz) return; int a = (int) Math.round(x - en / 2.0); for (int i = 0; i < en; i += 4) tort(a + i, POL + 97, Math.min(a + en, a + i + 2), POL + 107, 0x101410); tort(a, POL + 101, a + en, POL + 102, 0x101410); }
    void xira(int x, int y, double f) { int v = p[y * W + x]; p[y * W + x] = (int) ((v >> 16 & 255) * f) << 16 | (int) ((v >> 8 & 255) * f) << 8 | (int) ((v & 255) * f); }
    void doira(int x, int y, int r, double f) { for (int j = -r; j <= r; j++) for (int i = -r; i <= r; i++) if (i * i + j * j <= r * r) xira(x + i, y + j, f); }
}
