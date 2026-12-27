package uz.zaveron.kei;
import java.io.*; import java.nio.file.*; import java.util.*; import java.util.concurrent.*;
// Ovoz oqimini o'lchaydi: birinchi tovush qachon chiqadi, gaplar orasida qancha jim qoladi (haqiqiy vaqtda, karnay taqlidi bilan)
public class Olchov {
    static final String[] GAP = {"Yaxshi savol.", "Osmon ko'k ko'rinadi, chunki havo quyosh nurini sochib yuboradi.", "Ko'k nur boshqalaridan ko'proq sochiladi.", "Shuning uchun qayerga qarasang ham, ko'k rang ko'rasan.", "Kechqurun esa nur uzoqroq yo'l bosadi.", "O'shanda ko'k rang yo'qolib, qizil rang qoladi."};
    static byte[] pcm(float[] a) { byte[] b = new byte[a.length * 2]; for (int i = 0; i < a.length; i++) { int v = Math.max(-32768, Math.min(32767, Math.round(a[i] * 32767f))); b[2 * i] = (byte) v; b[2 * i + 1] = (byte) (v >> 8); } return b; }
    static float[] son(org.json.JSONArray a) throws Exception { float[] f = new float[256]; for (int i = 0; i < 256; i++) f[i] = (float) a.getDouble(i); return f; }
    static UzMiya m; static Tus.Model tm; static float[] src, tgt;
    static void ayt(String g, long u, java.util.function.Consumer<byte[]> o) throws Exception { Jimlik j = new Jimlik(); m.ayt(g, UzMiya.ILIQ, u, a -> { byte[] d = pcm(j.ber(a)); if (d.length > 0) o.accept(d); return true; }); byte[] d = pcm(j.tugat(g)); if (d.length > 0) o.accept(d); }
    // karnay: yozilgan tovush kelgan vaqtiga qarab joylashadi, kechiksa oraliq jim qoladi
    static class Karnay { final long t0 = System.nanoTime(); double oxir = -1, bir = -1; List<Integer> uz = new ArrayList<>(); ByteArrayOutputStream o = new ByteArrayOutputStream();
        synchronized void yoz(byte[] b, double eng) throws Exception { if (b.length == 0) return; double t = (System.nanoTime() - t0) / 1e9; if (bir < 0) { bir = t; oxir = t; } else if (t > oxir) { int ms = (int) ((t - oxir) * 1000); if (ms > 5) uz.add(ms); o.write(new byte[ms * 48]); oxir = t; } o.write(b); oxir += b.length / 48000.0; while (oxir - (System.nanoTime() - t0) / 1e9 > eng) Thread.sleep(10); } }
    static String jimlar(byte[] b) { List<Integer> l = new ArrayList<>(); int k = 0; boolean g = false; for (int i = 0; i + 480 <= b.length; i += 480) { double q = 0; for (int j = i; j < i + 480; j += 2) { int v = (short) ((b[j] & 255) | (b[j + 1] << 8)); q += (double) v * v; } if (Math.sqrt(q / 240) < 250) k++; else { if (g && k >= 10) l.add(k * 10); k = 0; g = true; } } return l.toString(); }
    static Tus.Yur yur() { return new Tus.Yur(tm, src, tgt); }
    static Karnay eski() throws Exception {
        Karnay k = new Karnay(); ExecutorService x = Executors.newSingleThreadExecutor(); List<Future<byte[]>> l = new ArrayList<>();
        for (int i = 0; i < GAP.length; i++) { final int n = i; l.add(x.submit(() -> { ByteArrayOutputStream o = new ByteArrayOutputStream(); ayt(GAP[n], n, b -> o.write(b, 0, b.length)); Tus.Yur y = yur(); Jimlik j = new Jimlik(140); ByteArrayOutputStream z = new ByteArrayOutputStream(); z.write(y.ishla(j.ber(o.toByteArray()))); z.write(y.tugat()); return z.toByteArray(); })); }
        for (Future<byte[]> f : l) { byte[] b = f.get(); k.yoz(b, 0); Thread.sleep(60); } x.shutdown(); return k; }
    static Karnay yangi() throws Exception {
        Karnay k = new Karnay(); LinkedBlockingQueue<byte[]> q = new LinkedBlockingQueue<>(); List<String> l = new ArrayList<>(); for (String g : GAP) { int n = l.size() - 1; if (n >= 1 && l.get(n).length() + g.length() < 150) l.set(n, l.get(n) + " " + g); else l.add(g); }
        new Thread(() -> { try { int n = 0; for (String g : l) { ayt(g, n++, q::offer); q.offer(new byte[0]); } } catch (Exception e) { e.printStackTrace(); } q.offer(new byte[1]); }).start();
        Tus.Yur y = yur(); Jimlik j = new Jimlik(140); boolean dum = false;
        while (true) { byte[] b = q.take(); if (b.length < 2) { if (dum && (b.length == 1 || q.isEmpty())) { k.yoz(y.tugat(), 2); dum = false; j = new Jimlik(140); } if (b.length == 1) break; continue; } y.shosh = k.oxir - (System.nanoTime() - k.t0) / 1e9 < 0.6; k.yoz(y.ishla(j.ber(b)), 2); dum = true; }
        return k; }
    static void wav(String f, byte[] a) throws Exception { java.nio.ByteBuffer b = java.nio.ByteBuffer.allocate(44 + a.length).order(java.nio.ByteOrder.LITTLE_ENDIAN); b.put("RIFF".getBytes()).putInt(36 + a.length).put("WAVEfmt ".getBytes()).putInt(16).putShort((short) 1).putShort((short) 1).putInt(24000).putInt(48000).putShort((short) 2).putShort((short) 16).put("data".getBytes()).putInt(a.length).put(a); Files.write(Paths.get(f), b.array()); }
    public static void main(String[] a) throws Exception {
        File p = new File(a[0]); org.json.JSONObject t = new org.json.JSONObject(new String(Files.readAllBytes(new File(p, "tus.json").toPath()), "UTF-8")); src = son(t.getJSONArray("m1")); tgt = son(t.getJSONArray("jarvis"));
        for (boolean tinch : new boolean[]{false, true}) { UzMiya.TINCH = tinch; int n = Integer.parseInt(a[1]); m = new UzMiya(p, 2, "m1"); tm = new Tus.Model(new File(p, "tus_a_16.onnx"), new File(p, "tus_b_16.onnx"), new File(p, "tus_c_16.onnx"), n); eski();
            for (int i = 0; i < 2; i++) for (boolean y : new boolean[]{false, true}) { Karnay k = y ? yangi() : eski(); byte[] o = k.o.toByteArray(); System.out.printf(Locale.ROOT, "yadro %s tinch=%b %s: birinchi tovush %.2f s, jami %.1f s, kutib qolish %s ms, jimliklar %s ms%n", a[2], tinch, y ? "YANGI" : "eski ", k.bir, k.oxir, k.uz, jimlar(o)); if (i == 1) wav(a[3] + "/oqim_" + a[2] + "_" + tinch + "_" + (y ? "yangi" : "eski") + ".wav", o); }
            m.close(); tm.close(); }
    }
}
