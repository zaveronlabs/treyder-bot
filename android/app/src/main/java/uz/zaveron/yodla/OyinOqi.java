package uz.zaveron.yodla;

import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtSession;

import java.nio.FloatBuffer;
import java.util.Collections;

/**
 * O'yindagi mayda yozuvni (personaj ismi, hisob, jamoa nomi) telefonning o'zida o'qiydi: PP-OCRv3 (PaddleOCR, Apache-2.0).
 * Alohida sekin oqimda bitta-bitta ishlaydi, band bo'lsa yangi rasmni olmaydi, shuning uchun o'yinni sekinlashtirmaydi.
 */
final class OyinOqi implements OyinJamoa.Oquvchi, AutoCloseable {
    interface Javob { void oqildi(int kalit, String s, double q); }

    private final OrtSession ses; private final String kirish; private final String[] harf; private final Javob javob;
    private final Thread oqim; private int[] rasm; private int kalit, w, h; private boolean yop;
    volatile int soni; volatile double ms;

    OyinOqi(byte[] model, Javob j) throws Exception {
        javob = j;
        try (OrtSession.SessionOptions o = new OrtSession.SessionOptions()) {
            o.setIntraOpNumThreads(1); o.setInterOpNumThreads(1);
            ses = OrtEnvironment.getEnvironment().createSession(model, o);
        }
        kirish = ses.getInputNames().iterator().next();
        harf = ses.getMetadata().getCustomMetadata().get("character").split("\n", -1);
        oqim = new Thread(this::ishla, "oyin-oqi"); oqim.setDaemon(true); oqim.setPriority(Thread.MIN_PRIORITY + 1); oqim.start();
    }

    @Override public synchronized boolean oqi(int k, int[] rgb, int en, int bo) {
        if (rasm != null || yop) return false;
        rasm = rgb; kalit = k; w = en; h = bo; notifyAll(); return true;
    }

    private void ishla() {
        while (true) {
            int[] r; int k, en, bo;
            synchronized (this) {
                while (rasm == null && !yop) try { wait(); } catch (InterruptedException e) { return; }
                if (yop) break;
                r = rasm; k = kalit; en = w; bo = h;
            }
            try {
                long t = System.nanoTime(); Object[] a = tani(r, en, bo);
                double v = (System.nanoTime() - t) / 1e6; ms += (v - ms) * (soni < 5 ? .5 : .1); soni++;
                javob.oqildi(k, (String) a[0], (Double) a[1]);
            } catch (Throwable e) { android.util.Log.w("oyin", "oqi " + e); }
            synchronized (this) { rasm = null; }
        }
        try { ses.close(); } catch (Exception e) { }
    }

    /** {yozuv, ishonch 0..1} */
    Object[] tani(int[] r, int en, int bo) throws Exception {
        final int H = 48; int W = Math.min(320, Math.max(48, en * H / bo)), T = Math.max(W, 160);
        float[] x = new float[3 * H * T];
        for (int y = 0; y < H; y++) {
            float fy = Math.max(0, Math.min(bo - 1, (y + .5f) * bo / H - .5f)); int y0 = (int) fy, y1 = Math.min(bo - 1, y0 + 1); fy -= y0;
            for (int q = 0; q < W; q++) {
                float fx = Math.max(0, Math.min(en - 1, (q + .5f) * en / W - .5f)); int x0 = (int) fx, x1 = Math.min(en - 1, x0 + 1); fx -= x0;
                int a = r[y0 * en + x0], b = r[y0 * en + x1], c = r[y1 * en + x0], d = r[y1 * en + x1];
                for (int k = 0; k < 3; k++) {                                       // B, G, R tartibida
                    int s = 8 * k; float u = (a >> s & 255) * (1 - fx) + (b >> s & 255) * fx, v = (c >> s & 255) * (1 - fx) + (d >> s & 255) * fx;
                    x[(k * H + y) * T + q] = (u * (1 - fy) + v * fy) / 127.5f - 1;
                }
            }
        }
        try (OnnxTensor t = OnnxTensor.createTensor(OrtEnvironment.getEnvironment(), FloatBuffer.wrap(x), new long[]{1, 3, H, T});
             OrtSession.Result n = ses.run(Collections.singletonMap(kirish, t))) {
            OnnxTensor o = (OnnxTensor) n.get(0); long[] sh = o.getInfo().getShape(); FloatBuffer f = o.getFloatBuffer();
            int L = (int) sh[1], C = (int) sh[2], old = 0, m = 0; double q = 0; StringBuilder s = new StringBuilder(); float[] g = new float[C];
            for (int i = 0; i < L; i++) {
                f.get(g); int e = 0; for (int c = 1; c < C; c++) if (g[c] > g[e]) e = c;
                if (e != 0 && e != old) { s.append(e - 1 < harf.length ? harf[e - 1] : " "); q += g[e]; m++; }
                old = e;
            }
            return new Object[]{s.toString(), m == 0 ? 0.0 : q / m};
        }
    }

    @Override public synchronized void close() { yop = true; notifyAll(); }
}
