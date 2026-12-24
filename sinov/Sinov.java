package uz.zaveron.yodla;

import java.io.*;
import java.nio.*;
import java.nio.file.*;

public class Sinov {
    static void wav(String f, float[] a) throws Exception {
        ByteBuffer b = ByteBuffer.allocate(44 + a.length * 2).order(ByteOrder.LITTLE_ENDIAN);
        b.put("RIFF".getBytes()).putInt(36 + a.length * 2).put("WAVEfmt ".getBytes()).putInt(16).putShort((short) 1).putShort((short) 1).putInt(24000).putInt(48000).putShort((short) 2).putShort((short) 16).put("data".getBytes()).putInt(a.length * 2);
        for (float x : a) b.putShort((short) Math.max(-32768, Math.min(32767, Math.round(x * 32767))));
        Files.write(Paths.get(f), b.array());
    }
    public static void main(String[] g) throws Exception {
        for (String s : new String[]{"Soat 20:00 da 3 ta dars, 85% bor", "2026-yil 28-dekabr", "IELTS 6.5 kerak", "1 250 000 so'm", "15 daqiqa, 1000 ta, 5-dars", "9:30 da kel"}) System.out.println(s + " => " + UzMiya.sonlar(s));
        long t = System.nanoTime();
        UzMiya m = new UzMiya(new File(g[0]), Integer.parseInt(g[1]));
        System.out.println("yuklash ms " + (System.nanoTime() - t) / 1000000);
        String[][] x = {
            {"iliq", UzMiya.ILIQ, "Voy, Gojo, keldingmi? Men seni kutib o'tirgandim!"},
            {"quvnoq", UzMiya.QUVNOQ, "Zo'r-ku! Barakalla senga, bugun rostdan yaxshi ishladingmi?"},
            {"hazil", UzMiya.HAZIL, "Hechqisi yo'q, [laugh] ertaga albatta bajarasan, men ishonaman."},
            {"hamdard", UzMiya.HAMDARD, "Charchabsan-da, [sigh] mayli, bugun yaxshilab dam ol."},
            {"dost", UzMiya.DOST, "Nima gap, qalaysan? Bugun ishda nimalar bo'ldi, gapirib ber."},
            {"qiziq", UzMiya.QIZIQ, "Rostdanmi? Keyin nima bo'ldi?"},
            {"qisqa", UzMiya.ILIQ, "Ha, eshityapman!"},
            {"solishtir", UzMiya.ILIQ, "Safaringiz oldidan telefoningizda eSIM sozlamalarini yoqib qo'ydim. Aeroportda online check-in qilish va begona yozuvlarni Google Lens orqali o'qish juda qulay."}};
        for (String[] s : x) {
            System.out.println("IDS " + s[0] + " " + java.util.Arrays.toString(m.belgilar(s[2], s[1])));
            FloatArr a = new FloatArr(); long b = System.nanoTime(); long[] bir = {0};
            int n = m.ayt(s[2], s[1], 1, p -> { if (bir[0] == 0) bir[0] = System.nanoTime(); a.qosh(p); return true; });
            double sek = n / 24000.0, ish = (System.nanoTime() - b) / 1e9; double q = 0; for (float v : a.ol()) q += v * v;
            System.out.printf("%s: %.2f s ovoz, birinchi %d ms, %.1fx real vaqtdan tez, rms %.4f%n", s[0], sek, (bir[0] - b) / 1000000, sek / ish, Math.sqrt(q / Math.max(1, n)));
            wav(g[2] + "/" + s[0] + ".wav", a.ol());
        }
        int[] tx = {0}; int n = m.ayt(x[7][2], x[7][1], 1, p -> ++tx[0] < 3); System.out.println("to'xtatish: " + n);
        m.close();
    }
    static class FloatArr { float[] d = new float[0]; void qosh(float[] p) { int o = d.length; d = java.util.Arrays.copyOf(d, o + p.length); System.arraycopy(p, 0, d, o, p.length); } float[] ol() { return d; } }
}
