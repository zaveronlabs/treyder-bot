package uz.zaveron.yodla;

import android.content.Context;
import android.media.AudioFormat;
import android.media.MediaCodec;
import android.media.MediaDataSource;
import android.media.MediaExtractor;
import android.media.MediaFormat;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

// Ustoz inglizchani to'g'ri talaffuz qilsin: o'zbekcha gap ichidagi butun inglizcha gaplarni inglizcha ovoz o'qiydi,
// yakka so'zlar ("am", "she") esa o'zbekcha ovoz to'g'ri aytadigan yozuvga o'giriladi.
final class Talaffuz {
    private static final Map<String, String> OQILISH = new HashMap<>();
    static {
        String[] s = ("i ay|am em|is iz|are ar|was voz|were vyor|he hi|she shi|we vi|you yu|they dey|the de|do du|does daz|did did|don't dont|doesn't daznt|didn't didnt|isn't iznt|aren't arnt|wasn't voznt|weren't vyornt|"
                + "have hev|has hez|had hed|haven't hevnt|hasn't heznt|this dis|that det|these diz|those douz|there der|where ver|what vot|who hu|why vay|when ven|how hau|which vich|whose huz|my may|your yor|his hiz|our aur|their der|"
                + "me mi|us as|them dem|can ken|can't kant|will vil|won't vount|would vud|could kud|should shud|must mast|might mayt|be bi|been bin|being biing|not not|going going|since sins|ago egou|yesterday yesterdey|just jast|already olredi|"
                + "yet yet|ever ever|never never|some sam|any eni|many meni|much mach|every evri|always olveyz|usually yujuali|often ofen|now nau|today tudey|tomorrow tumorou|work vork|works vorks|worked vorkt|working vorking|go gou|goes gouz|went vent|"
                + "like layk|likes layks|make meyk|made meyd|take teyk|took tuk|know nou|see si|saw so|eat it|ate eyt|write rayt|wrote rout|read rid|speak spik|spoke spouk|live liv|lived livd|play pley|played pleyd|good gud|"
                + "present prezent|past past|future fyucher|simple simpl|perfect perfekt|continuous kontinyus").split("\\|");
        for (String x : s) { int k = x.indexOf(' '); OQILISH.put(x.substring(0, k), x.substring(k + 1)); }
    }
    // o'zbekchada ham uchraydigan yoki juda qisqa so'zlar: o'zi yakka tursa inglizcha hisoblanmaydi
    private static final Set<String> SHUBHALI = new HashSet<>(Arrays.asList("a", "an", "to", "on", "in", "at", "it", "of", "or", "as", "so", "no", "men", "us", "past", "but", "bor", "son", "ham", "tub", "her", "not", "did", "never", "ever", "yet", "may", "for", "and", "u", "bu", "present", "read"));
    private static final Set<String> OZBEK = new HashSet<>(Arrays.asList("u", "bu", "men", "bor", "son", "ham", "tub"));
    private static volatile Set<String> lugat = new HashSet<>();

    // darslardagi inglizcha so'zlar (ilovadan keladi)
    static void lugat(String sozlar) { lugat = new HashSet<>(Arrays.asList(sozlar.toLowerCase(Locale.ROOT).split("\\s+"))); }

    private static String oz(String t) { return t.toLowerCase(Locale.ROOT).replaceAll("[ʻʼ‘’`\"“”«»]", "'").replaceAll("^[^a-z']+|[^a-z']+$", "").replaceAll("^'+|'+$", ""); }

    // 2 = aniq inglizcha, 1 = bo'lishi mumkin, 0 = o'zbekcha
    private static int daraja(String w) {
        if (w.isEmpty()) return 1;
        if (SHUBHALI.contains(w)) return 1;
        if (OQILISH.containsKey(w) || w.matches("(i|you|he|she|it|we|they|that|there|who|what)'(m|re|s|ll|ve|d)")) return 2;
        if (w.contains("o'") || w.contains("g'")) return 0;
        return lugat.contains(w) || w.length() > 4 && (lugat.contains(w.replaceAll("s$", "")) || lugat.contains(w.replaceAll("(es|ed|ing|er)$", ""))) ? 2 : 0;
    }

    // lug'atda yo'q, lekin inglizcha gap ichida kelishi mumkin bo'lgan so'z (o'zbekcha qo'shimchasi yo'q)
    private static boolean begona(String w) {
        return w.matches("[a-z][a-z']{2,}") && !w.contains("o'") && !w.contains("g'")
                && !w.matches(".*(ni|ning|dan|da|ga|ka|lar|di|dik|dim|gan|miz|siz|san|man|moq|sa|ib|lik|chi|mi|ymiz|adi|ydi|deb|degan|uchun|bilan|yoki|kerak|emas|keyin|demak|yani)$");
    }

    // gapni {til, matn} bo'laklarga ajratadi
    static List<String[]> bol(String gap) {
        String[] t = gap.trim().split("\\s+");
        int[] d = new int[t.length];
        for (int i = 0; i < t.length; i++) d[i] = daraja(oz(t[i]));
        List<String[]> o = new ArrayList<>();
        StringBuilder uz = new StringBuilder();
        for (int i = 0; i < t.length; ) {
            int j = i, kuch = 0;
            if (d[i] == 1 && OZBEK.contains(oz(t[i]))) { uz.append(t[i]).append(' '); i++; continue; }
            while (j < t.length && d[j] > 0) {
                if (d[j] == 2) kuch++;
                boolean oxir = t[j].matches(".*[.!?…:;][\"”»)]*$|.*[\"”»]$");
                j++;
                if (oxir) break;
                // notanish so'z: undan keyin ko'pi bilan uchta so'zda gap tugasa, inglizcha gapning davomi
                if (j < t.length && d[j] == 0 && kuch >= 2 && begona(oz(t[j]))) {
                    int k = j;
                    boolean tugadi = false;
                    while (k < t.length && k < j + 3 && (d[k] > 0 || begona(oz(t[k])))) { tugadi = t[k].matches(".*[.,!?…:;\"”»)]+$"); k++; if (tugadi) break; }
                    if (tugadi) { j = k; kuch += 1; break; }
                }
            }
            // oxiridagi shubhali so'zlar o'zbekcha tomonda qolsin ("I am bu ..." dagi "bu")
            if (j < t.length) while (j > i && OZBEK.contains(oz(t[j - 1])) && !t[j - 1].matches(".*[.!?,\"”»]$")) j--;
            if (j - i >= 3 && kuch * 2 >= j - i || j - i == 2 && kuch == 2 && t[j - 1].matches(".*[.!?\"”»][\"”»]*$")) {
                if (uz.length() > 0) { o.add(new String[]{"uz", uz.toString().trim()}); uz.setLength(0); }
                StringBuilder en = new StringBuilder();
                for (int k = i; k < j; k++) en.append(k > i ? " " : "").append(t[k]);
                o.add(new String[]{"en", en.toString().replaceAll("[\"“”«»*]", "")});
                i = j;
                continue;
            }
            uz.append(yakka(t[i], d[i])).append(' ');
            i++;
        }
        String q = uz.toString().trim();
        if (q.replaceAll("[^\\p{L}\\p{N}]", "").length() > 0) o.add(new String[]{"uz", q});
        return o;
    }

    // yakka inglizcha so'z: o'zbekcha ovoz to'g'ri aytadigan qilib yoziladi, qo'shimchasi bilan ("is'ni" -> "izni")
    private static String yakka(String t, int d) {
        String w = oz(t), ek = "";
        String y = d == 2 || "past".equals(w) || "present".equals(w) || "never".equals(w) ? OQILISH.get(w) : null;
        if (y == null) {
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("^([a-z']+?)['-]?(ni|ga|da|dan|ning|lar|larni|li|mi)$").matcher(w);
            if (m.matches() && Arrays.asList("i", "am", "is", "are", "was", "were", "does", "did", "has", "had", "have", "do", "he", "she", "they", "we", "the").contains(m.group(1))
                    && (w.contains("'") || w.contains("-") || m.group(1).length() >= 3 && !w.startsWith("did") || w.matches("(am|is)(ni|ning|dan)"))) { y = OQILISH.get(m.group(1)); ek = m.group(2); }
        }
        if (y == null) return t;
        java.util.regex.Matcher b = java.util.regex.Pattern.compile("^([^\\p{L}]*).*?([^\\p{L}]*)$").matcher(t);
        return b.matches() ? b.group(1).replace("'", "") + y + ek + b.group(2) : y + ek;
    }

    // ---------- inglizcha ovoz ----------
    private static final Map<String, byte[]> KESH = new LinkedHashMap<String, byte[]>(16, 0.75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<String, byte[]> e) { return size() > 24; }
    };

    // 24 kHz PCM yoki null
    static byte[] ingliz(Context c, String m) {
        String ovoz = Hamroh.sp(c).getString("ovozEn", Hamroh.qiz(c) ? "en-US-AvaNeural" : "en-US-AndrewNeural"), k = ovoz + m;
        synchronized (KESH) { byte[] b = KESH.get(k); if (b != null) return b; }
        try {
            byte[] mp3 = EdgeOvoz.ayt(m, ovoz, "-8%");
            byte[] p = mp3 == null ? null : och(mp3);
            if (p == null || p.length < 4800) return null;
            float[] f = new float[p.length / 2];
            for (int i = 0; i < f.length; i++) f[i] = (short) ((p[2 * i] & 0xFF) | (p[2 * i + 1] << 8)) / 32768f;
            Jimlik j = new Jimlik();
            float[] a = j.ber(f), b = j.tugat(m);
            byte[] o = new byte[(a.length + b.length) * 2];
            for (int i = 0; i < a.length + b.length; i++) { int v = Math.round((i < a.length ? a[i] : b[i - a.length]) * 32767f); o[2 * i] = (byte) v; o[2 * i + 1] = (byte) (v >> 8); }
            synchronized (KESH) { KESH.put(k, o); }
            return o;
        } catch (Throwable e) { return null; }
    }

    // mp3 -> PCM (telefonning o'z dekoderi)
    private static byte[] och(final byte[] mp3) throws Exception {
        MediaExtractor x = new MediaExtractor();
        MediaCodec k = null;
        try {
            x.setDataSource(new MediaDataSource() {
                @Override public int readAt(long p, byte[] b, int o, int n) {
                    if (p >= mp3.length) return -1;
                    int m = (int) Math.min(n, mp3.length - p);
                    System.arraycopy(mp3, (int) p, b, o, m);
                    return m;
                }
                @Override public long getSize() { return mp3.length; }
                @Override public void close() { }
            });
            MediaFormat f = x.getTrackFormat(0);
            x.selectTrack(0);
            k = MediaCodec.createDecoderByType(f.getString(MediaFormat.KEY_MIME));
            k.configure(f, null, null, 0);
            k.start();
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            MediaCodec.BufferInfo i = new MediaCodec.BufferInfo();
            boolean kirdi = false;
            int kanal = 1, tezlik = 24000;
            long t0 = System.currentTimeMillis();
            while (System.currentTimeMillis() - t0 < 8000) {
                if (!kirdi) {
                    int n = k.dequeueInputBuffer(5000);
                    if (n >= 0) {
                        int s = x.readSampleData(k.getInputBuffer(n), 0);
                        if (s < 0) { k.queueInputBuffer(n, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM); kirdi = true; }
                        else { k.queueInputBuffer(n, 0, s, x.getSampleTime(), 0); x.advance(); }
                    }
                }
                int n = k.dequeueOutputBuffer(i, 5000);
                if (n == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    MediaFormat g = k.getOutputFormat();
                    kanal = g.getInteger(MediaFormat.KEY_CHANNEL_COUNT);
                    tezlik = g.getInteger(MediaFormat.KEY_SAMPLE_RATE);
                    if (g.containsKey(MediaFormat.KEY_PCM_ENCODING) && g.getInteger(MediaFormat.KEY_PCM_ENCODING) != AudioFormat.ENCODING_PCM_16BIT) return null;
                } else if (n >= 0) {
                    ByteBuffer b = k.getOutputBuffer(n);
                    byte[] d = new byte[i.size];
                    b.position(i.offset);
                    b.get(d);
                    if (kanal == 1) o.write(d, 0, d.length); else for (int q = 0; q + 1 < d.length; q += 2 * kanal) o.write(d, q, 2);
                    k.releaseOutputBuffer(n, false);
                    if ((i.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) return tezlik == 24000 ? o.toByteArray() : null;
                }
            }
            return null;
        } finally {
            if (k != null) try { k.stop(); k.release(); } catch (Exception e) { }
            x.release();
        }
    }
}
