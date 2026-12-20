package uz.zaveron.yodla;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;
import okio.ByteString;

// Microsoft Edge "o'qib berish" ovozlari (Sardor, Madina, Andrew): matn -> mp3.
// Kirish kaliti (Sec-MS-GEC) edge-tts 7.4.2 kutubxonasidagi drm.py dan aynan ko'chirilgan.
final class EdgeOvoz {
    static final String TOKEN = "6A5AA1D4EAFF4E9FB37E23D68491D6F4";
    static final String VERSIYA = "143.0.3650.75";
    private static final long WIN_EPOCH = 11644473600L;
    static volatile long soatFarqi = 0;   // telefon soati noto'g'ri bo'lsa, server vaqtiga tuzatish (sekund)

    private static final int[] IV = {0x6A09E667, 0xBB67AE85, 0x3C6EF372, 0xA54FF53A, 0x510E527F, 0x9B05688C, 0x1F83D9AB, 0x5BE0CD19};
    private static final int[] ST = {0xFD9FBEA2, 0x91243CE7, 0xBE499094, 0xCD2E1E0A, 0x6C006F49, 0x04BD35AB, 0xFEB0A7E4, 0x03EFFBD2};
    private static final int[] SCH = {0xEB24BF9E, 0x1558691F, 0xA0C09EE2, 0x0CFA32BA, 0xA622EE8C, 0xD1DD9491, 0xC0DD25A0, 0xF9E70AB6, 0xF0C31573, 0x7058CE4E, 0x7188E606, 0x00E5AB33, 0xD258B060, 0x72766564};
    private static final int[] K = {0x428A2F98, 0x71374491, 0xB5C0FBCF, 0xE9B5DBA5, 0x3956C25B, 0x59F111F1, 0x923F82A4, 0xAB1C5ED5, 0xD807AA98, 0x12835B01, 0x243185BE, 0x550C7DC3, 0x72BE5D74, 0x80DEB1FE, 0x9BDC06A7, 0xC19BF174, 0xE49B69C1, 0xEFBE4786, 0x0FC19DC6, 0x240CA1CC, 0x2DE92C6F, 0x4A7484AA, 0x5CB0A9DC, 0x76F988DA, 0x983E5152, 0xA831C66D, 0xB00327C8, 0xBF597FC7, 0xC6E00BF3, 0xD5A79147, 0x06CA6351, 0x14292967, 0x27B70A85, 0x2E1B2138, 0x4D2C6DFC, 0x53380D13, 0x650A7354, 0x766A0ABB, 0x81C2C92E, 0x92722C85, 0xA2BFE8A1, 0xA81A664B, 0xC24B8B70, 0xC76C51A3, 0xD192E819, 0xD6990624, 0xF40E3585, 0x106AA070, 0x19A4C116, 0x1E376C08, 0x2748774C, 0x34B0BCB5, 0x391C0CB3, 0x4ED8AA4A, 0x5B9CCA4F, 0x682E6FF3, 0x748F82EE, 0x78A5636F, 0x84C87814, 0x8CC70208, 0x90BEFFFA, 0xA4506CEB, 0xBEF9A3F7, 0xC67178F2};
    private static final int[] CSC = {0xE82E91B1, 0x44DE24C6, 0x3BEB65BC, 0xC89C5933, 0x8D1EC211, 0x314EF5D5, 0xE92491B1, 0xF0A5B9D5, 0x06064CF3, 0xDA79FA60, 0xBED20560, 0x89F9C9F8, 0x35FA38C6, 0xCB49E3C6};
    private static final int[] CSO = {0xB32700D0, 0x88DFF51D, 0x29514038, 0xB328CBDF, 0xD405B4D5, 0x26E55F3C, 0x607801C6, 0x82B2C1FB, 0xFA51A3DA, 0x207CC464, 0x3C3C74F3, 0xD2D14B61, 0xBB04A2C1, 0xC5626167};
    private static final int ADJ = 0xC9DC06A7, S0A = 0x059C0B80, S1A = 0x000B92C0;
    private static final int CS_F = 0x82893933, CS_A0 = 0xF2F90B1A, CS_A1 = 0x0B1A0000;

    private static int r(int x, int n) { return Integer.rotateRight(x, n); }
    private static int sig0(int x) { return r(x, 7) ^ r(x, 18) ^ (x >>> 3); }
    private static int sig1(int x) { return r(x, 17) ^ r(x, 19) ^ (x >>> 10); }

    private static void yoy(int[] w, int dan) {
        for (int i = dan; i < 64; i++) w[i] = sig1(w[i - 2]) + w[i - 7] + sig0(w[i - 15]) + w[i - 16];
    }

    private static int[] aylan(int[] st, int[] w, int dan, int[] kk) {
        int a = st[0], b = st[1], c = st[2], d = st[3], e = st[4], f = st[5], g = st[6], h = st[7];
        for (int i = dan; i < 64; i++) {
            int t1 = h + (r(e, 6) ^ r(e, 11) ^ r(e, 25)) + (g ^ (e & (f ^ g))) + kk[i] + w[i];
            int t2 = (r(a, 2) ^ r(a, 13) ^ r(a, 22)) + ((a & b) | (c & (a | b)));
            h = g; g = f; f = e; e = d + t1; d = c; c = b; b = a; a = t1 + t2;
        }
        return new int[]{a, b, c, d, e, f, g, h};
    }

    private static int be(byte[] b, int o, int n) {
        int v = 0;
        for (int i = 0; i < n; i++) v = (v << 8) | (b[o + i] & 0xFF);
        return v;
    }

    private static int[] boshHolat(byte[] d) {
        int[] w = new int[64];
        w[14] = be(d, 0, 3);
        w[15] = be(d, 3, 4);
        for (int i = 16; i < 30; i++) {
            int v = SCH[i - 16];
            if (i - 2 >= 14) v += i == 16 ? (sig1(w[i - 2]) ^ S1A) : sig1(w[i - 2]);
            if (i - 7 >= 14) v += w[i - 7];
            if (i - 15 >= 14) v += i == 29 ? (sig0(w[i - 15]) ^ S0A) : sig0(w[i - 15]);
            w[i] = v;
        }
        w[30] = sig1(w[28]) + w[23] + sig0(w[15]) + w[14] + ADJ - K[14];
        yoy(w, 31);
        int[] kb = K.clone();
        kb[14] = ADJ;
        int[] x = aylan(ST, w, 14, kb), o = new int[8];
        for (int i = 0; i < 8; i++) o[i] = IV[i] + x[i];
        return o;
    }

    private static byte[] sha(byte[] d) {
        int uz = 57 + d.length;
        int qol = d.length - 7;
        int pad = Math.floorMod(55 - uz, 64);
        byte[] p = new byte[qol + 1 + pad + 8];
        System.arraycopy(d, 7, p, 0, qol);
        p[qol] = (byte) 0x80;
        long bit = (long) uz * 8;
        for (int i = 0; i < 8; i++) p[p.length - 1 - i] = (byte) (bit >>> (8 * i));
        int[] st = boshHolat(d);
        for (int o = 0; o < p.length; o += 64) {
            int[] w = new int[64];
            for (int i = 0; i < 16; i++) w[i] = be(p, o + 4 * i, 4);
            yoy(w, 16);
            int[] x = aylan(st, w, 0, K);
            for (int i = 0; i < 8; i++) st[i] += x[i];
        }
        byte[] out = new byte[32];
        for (int i = 0; i < 8; i++) for (int j = 0; j < 4; j++) out[4 * i + j] = (byte) (st[i] >>> (24 - 8 * j));
        return out;
    }

    private static int le(byte[] b, int o) {
        return (b[o] & 0xFF) | (b[o + 1] & 0xFF) << 8 | (b[o + 2] & 0xFF) << 16 | (b[o + 3] & 0xFF) << 24;
    }

    private static int rol16(int x) { return Integer.rotateLeft(x, 16); }

    private static int[] cs64(byte[] d, byte[] dig) {
        int ka = le(dig, 0) | 1, kb = le(dig, 4) | 1;
        int f0 = ka * CS_F, f1 = kb * CS_F;
        byte[] dd = new byte[d.length + 1];
        System.arraycopy(d, 0, dd, 1, d.length);
        int nw = (dd.length + 3) / 4;
        if (nw % 2 == 1) nw++;
        byte[] pd = new byte[nw * 4];
        System.arraycopy(dd, 0, pd, 0, dd.length);
        int n = CSC.length + nw;
        int[] terms = new int[n], offs = new int[n];
        for (int i = 0; i < CSC.length; i++) { terms[i] = CSC[i] * (i % 2 == 0 ? f0 : f1); offs[i] = CSO[i]; }
        for (int i = 0; i < nw; i++) {
            int w = le(pd, 4 * i);
            int t = w * (i % 2 == 0 ? ka : kb);
            int of = rol16(w) * (i % 2 == 0 ? 0xEF0569FB : 0xC31713DB);
            if (i == 0) { t += CS_A0 * f0; of += CS_A1; }
            terms[CSC.length + i] = t;
            offs[CSC.length + i] = of;
        }
        int sAcc = 0, sLast = 0, st = 0, acc = 0;
        for (int i = 0; i < n; i += 2) {
            int x = terms[i], y = terms[i + 1];
            int t = rol16(offs[i] + x);
            int q = t * 0x76F50F34;
            sAcc += rol16(q) * 0xC3EFEA97 + q;
            t = rol16(offs[i + 1] + y);
            q = t * 0x1881CE3C;
            sLast = rol16(q) * 0x35BD1EC9 + q;
            sAcc += sLast;
            st = st * ka + x;
            st = rol16(st) * 0xCF98B111;
            st = rol16(st) * 0x87085B9F;
            st = rol16(st) * 0x12CEB96D;
            st = rol16(st) * 0x257E1D83;
            acc += st;
            t = st * kb + y;
            t = rol16(t) * 0xA27416F5;
            t = rol16(t) * 0xD38396FF;
            st = rol16(rol16(t) * 0x7C932B89) * 0xBFA49F69;
            acc += st;
        }
        return new int[]{sLast ^ st, sAcc ^ acc};
    }

    private static String hex(byte[] b) {
        StringBuilder s = new StringBuilder();
        for (byte x : b) s.append(String.format(Locale.ROOT, "%02X", x & 0xFF));
        return s.toString();
    }

    static String gec(long unixSek) {
        long t = unixSek + WIN_EPOCH;
        t -= t % 300;
        t *= 10_000_000L;
        byte[] d = (t + TOKEN).getBytes(StandardCharsets.US_ASCII);
        byte[] dig = sha(d);
        int[] c = cs64(d, dig);
        byte[] cb = new byte[8];
        for (int i = 0; i < 4; i++) { cb[i] = (byte) (c[0] >>> (8 * i)); cb[4 + i] = (byte) (c[1] >>> (8 * i)); }
        return hex(cb) + "-" + hex(dig);
    }

    // ---------- ovoz olish ----------
    private static final OkHttpClient HTTP = new OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS).readTimeout(20, TimeUnit.SECONDS).build();

    private static String sana() {
        SimpleDateFormat f = new SimpleDateFormat("EEE MMM dd yyyy HH:mm:ss 'GMT+0000 (Coordinated Universal Time)'", Locale.US);
        f.setTimeZone(TimeZone.getTimeZone("UTC"));
        return f.format(new Date());
    }

    static String xml(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("'", "&apos;").replace("\"", "&quot;");
    }

    private static String hex32() {
        byte[] b = new byte[16];
        new java.security.SecureRandom().nextBytes(b);
        return hex(b);
    }

    // matnni ovozga aylantiradi (mp3 baytlari); xato bo'lsa null. Tarmoqli ish: asosiy oqimda chaqirilmasin.
    static byte[] ayt(String matn, String ovoz, String tezlik) {
        for (int urinish = 0; urinish < 2; urinish++) {
            byte[] b = birMarta(matn, ovoz, tezlik);
            if (b != null) return b;
        }
        return null;
    }

    private static byte[] birMarta(String matn, String ovoz, String tezlik) {
        final ByteArrayOutputStream out = new ByteArrayOutputStream();
        final CountDownLatch tugadi = new CountDownLatch(1);
        final boolean[] ok = {false};
        String mv = VERSIYA.substring(0, VERSIYA.indexOf('.'));
        String url = "wss://speech.platform.bing.com/consumer/speech/synthesize/readaloud/edge/v1?TrustedClientToken=" + TOKEN
                + "&ConnectionId=" + UUID.randomUUID().toString().replace("-", "")
                + "&Sec-MS-GEC=" + gec(System.currentTimeMillis() / 1000 + soatFarqi)
                + "&Sec-MS-GEC-Version=2-" + VERSIYA;
        Request req = new Request.Builder().url(url)
                .header("Pragma", "no-cache").header("Cache-Control", "no-cache")
                .header("Origin", "chrome-extension://jdiccldimpdaibmpdkjnbmckianbfold")
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/" + mv + ".0.0.0 Safari/537.36 Edg/" + mv + ".0.0.0")
                .header("Accept-Language", "en-US,en;q=0.9")
                .header("Cookie", "muid=" + hex32() + ";")
                .build();
        String ssml = "<speak version='1.0' xmlns='http://www.w3.org/2001/10/synthesis' xml:lang='en-US'><voice name='" + ovoz + "'>"
                + "<prosody pitch='+0Hz' rate='" + tezlik + "' volume='+0%'>" + xml(matn) + "</prosody></voice></speak>";
        WebSocket ws = HTTP.newWebSocket(req, new WebSocketListener() {
            @Override public void onOpen(WebSocket w, Response r) {
                w.send("X-Timestamp:" + sana() + "\r\nContent-Type:application/json; charset=utf-8\r\nPath:speech.config\r\n\r\n"
                        + "{\"context\":{\"synthesis\":{\"audio\":{\"metadataoptions\":{\"sentenceBoundaryEnabled\":\"true\",\"wordBoundaryEnabled\":\"false\"},"
                        + "\"outputFormat\":\"audio-24khz-48kbitrate-mono-mp3\"}}}}\r\n");
                w.send("X-RequestId:" + UUID.randomUUID().toString().replace("-", "") + "\r\nContent-Type:application/ssml+xml\r\nX-Timestamp:" + sana() + "Z\r\nPath:ssml\r\n\r\n" + ssml);
            }
            @Override public void onMessage(WebSocket w, String t) {
                if (t.contains("Path:turn.end")) { ok[0] = true; w.close(1000, null); tugadi.countDown(); }
            }
            @Override public void onMessage(WebSocket w, ByteString b) {
                byte[] d = b.toByteArray();
                if (d.length < 2) return;
                int hl = ((d[0] & 0xFF) << 8) | (d[1] & 0xFF);
                if (hl + 2 > d.length) return;
                String h = new String(d, 2, hl, StandardCharsets.UTF_8);
                if (h.contains("Path:audio")) out.write(d, hl + 2, d.length - hl - 2);
            }
            @Override public void onFailure(WebSocket w, Throwable t, Response r) {
                // soat noto'g'ri bo'lsa server 403 qaytaradi: uning vaqtiga moslab keyingi urinishda tuzatamiz
                if (r != null) {
                    String sd = r.header("Date");
                    if (sd != null) try {
                        SimpleDateFormat f = new SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss zzz", Locale.US);
                        long srv = f.parse(sd).getTime() / 1000;
                        soatFarqi = srv - System.currentTimeMillis() / 1000;
                    } catch (Exception e) { }
                }
                tugadi.countDown();
            }
            @Override public void onClosed(WebSocket w, int c, String s) { tugadi.countDown(); }
        });
        try { tugadi.await(25, TimeUnit.SECONDS); } catch (InterruptedException e) { }
        ws.cancel();
        return ok[0] && out.size() > 0 ? out.toByteArray() : null;
    }
}
