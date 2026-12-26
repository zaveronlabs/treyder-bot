package uz.zaveron.kei;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import android.os.PowerManager;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.FloatBuffer;
import java.util.Collections;

import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtSession;

// "Hey Kei" deb chaqirish. Hammasi telefonda hisoblanadi: ovoz hech qayerga yuborilmaydi va saqlanmaydi.
// Yo'li: 80 ms ovoz -> mel -> 96 sonli belgi (Google speech embedding, Apache 2.0, openWakeWord orqali) -> o'zimiz o'rgatgan kichik model.
final class Chaqiruv extends Thread {
    private static final int BOLAK = 1280, USTMA = 480, OYNA = 16, HALQA = 32 * BOLAK;      // 80 ms, mel uchun oldingi 30 ms, 16 belgi (~2 s), 2,5 s
    static volatile boolean eshityapti = false;
    static volatile float ball = 0;             // oxirgi 3 soniyadagi eng katta ishonch (sahifada ko'rsatish uchun)
    private static volatile long ballVaqt = 0;

    private final Hamroh hm;
    private volatile boolean tugadi = false;
    private final OrtEnvironment env = OrtEnvironment.getEnvironment();
    private OrtSession mel, emb, bosh;
    private final float[] halqa = new float[HALQA + USTMA];      // eng oxirgi ovoz (eskisi chapda)
    private final float[] m = new float[76 * 32];                // oxirgi 76 mel ustuni
    private final float[] e = new float[OYNA * 96];              // oxirgi 16 belgi

    Chaqiruv(Hamroh hm) { super("kei-chaqiruv"); this.hm = hm; setPriority(Thread.NORM_PRIORITY - 1); }

    void tugat() { tugadi = true; interrupt(); }

    static float ballOl() { return System.currentTimeMillis() - ballVaqt > 3000 ? 0 : ball; }

    private OrtSession och(String f, OrtSession.SessionOptions o) throws Exception {
        try (InputStream in = hm.getAssets().open("hey/" + f)) {
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            byte[] t = new byte[16384];
            for (int n; (n = in.read(t)) > 0; ) b.write(t, 0, n);
            return env.createSession(b.toByteArray(), o);
        }
    }

    private float[] yur(OrtSession s, float[] x, long... shakl) throws Exception {
        try (OnnxTensor t = OnnxTensor.createTensor(env, FloatBuffer.wrap(x), shakl);
             OrtSession.Result r = s.run(Collections.singletonMap(s.getInputNames().iterator().next(), t))) {
            FloatBuffer f = ((OnnxTensor) r.get(0)).getFloatBuffer();
            float[] y = new float[f.remaining()];
            f.get(y);
            return y;
        }
    }

    // oxirgi 80 ms ni (halqa oxiri - k*80 ms) belgiga aylantirib, navbatga qo'shadi
    private void belgi(int k) throws Exception {
        int oxir = halqa.length - k * BOLAK;
        float[] y = yur(mel, java.util.Arrays.copyOfRange(halqa, oxir - BOLAK - USTMA, oxir), 1, BOLAK + USTMA);
        int n = Math.min(y.length / 32, 8) * 32;
        System.arraycopy(m, n, m, 0, m.length - n);
        for (int i = 0; i < n; i++) m[m.length - n + i] = y[y.length - n + i] / 10f + 2f;
        float[] b = yur(emb, m, 1, 76, 32, 1);
        System.arraycopy(e, 96, e, 0, e.length - 96);
        System.arraycopy(b, 0, e, e.length - 96, 96);
    }

    @Override
    public void run() {
        AudioRecord ar = null;
        PowerManager.WakeLock wl = null;
        try (OrtSession.SessionOptions o = new OrtSession.SessionOptions()) {
            o.setIntraOpNumThreads(1);
            o.setInterOpNumThreads(1);
            o.addConfigEntry("session.intra_op.allow_spinning", "0");
            mel = och("mel.onnx", o); emb = och("emb.onnx", o); bosh = och("heykei.onnx", o);
            SharedPreferences p = Hamroh.sp(hm);
            PowerManager pm = (PowerManager) hm.getSystemService(Context.POWER_SERVICE);
            AudioManager am = (AudioManager) hm.getSystemService(Context.AUDIO_SERVICE);
            short[] s = new short[BOLAK];
            double pol = 200;                // xona shovqini darajasi
            int faol = 0, toldi = 0;   // faol = yana necha bo'lak hisoblanadi
            float oldingi = 0;
            long dam = 0;
            while (!tugadi) {
                boolean doim = p.getBoolean("heyDoim", false);
                if (!hm.chaqiruvMumkin() || !doim && !pm.isInteractive() || am.getMode() != AudioManager.MODE_NORMAL) {
                    eshityapti = false;
                    if (ar != null) { try { ar.stop(); } catch (Exception x) { } ar.release(); ar = null; }
                    if (wl != null) { wl.release(); wl = null; }
                    sleep(400);
                    continue;
                }
                if (ar == null) {
                    int min = AudioRecord.getMinBufferSize(16000, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
                    ar = new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, 16000, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, Math.max(min, 32000));
                    if (ar.getState() != AudioRecord.STATE_INITIALIZED) { ar.release(); ar = null; sleep(3000); continue; }
                    ar.startRecording();
                    if (doim) { wl = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "kei:chaqiruv"); wl.setReferenceCounted(false); wl.acquire(); }
                    java.util.Arrays.fill(halqa, 0); faol = 0; toldi = 0; oldingi = 0;
                    eshityapti = true;
                }
                if (doim && wl == null) { wl = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "kei:chaqiruv"); wl.setReferenceCounted(false); wl.acquire(); }
                int n = 0;
                while (n < BOLAK) { int r = ar.read(s, n, BOLAK - n); if (r <= 0) break; n += r; }
                if (n < BOLAK) { try { ar.stop(); } catch (Exception x) { } ar.release(); ar = null; sleep(1000); continue; }
                System.arraycopy(halqa, BOLAK, halqa, 0, halqa.length - BOLAK);
                double kv = 0;
                for (int i = 0; i < BOLAK; i++) { halqa[halqa.length - BOLAK + i] = s[i]; kv += (double) s[i] * s[i]; }
                double rms = Math.sqrt(kv / BOLAK);
                pol = rms < pol ? pol * 0.9 + rms * 0.1 : Math.min(pol * 1.01 + 0.05, 3000);
                if (toldi < 32) toldi++;
                boolean baland = rms > Math.max(25, pol * 1.5);
                // jimlikda hisoblanmaydi (batareya); ovoz chiqsa, oxirgi 2,5 soniya birdan hisoblanadi
                if (baland) {
                    if (faol == 0) { for (int k = Math.min(toldi, 32) - 1; k > 0; k--) belgi(k); oldingi = 0; }
                    faol = 14;
                } else if (faol > 0) faol--;
                if (faol == 0) continue;
                belgi(0);
                if (toldi < 12) continue;
                float b = yur(bosh, e, 1, OYNA, 96)[0];
                long now = System.currentTimeMillis();
                if (b > ball || now - ballVaqt > 3000) { ball = b; ballVaqt = now; }
                float ch = chegara(p.getInt("heySez", 1));
                if (am.isMusicActive()) ch = Math.min(0.97f, ch + (1 - ch) * 0.4f);      // musiqa, video ichidagi gaplarga adashmasin
                if (b > ch && oldingi > ch * 0.6f && now > dam) {
                    dam = now + 3000;
                    oldingi = 0;
                    try { ar.stop(); } catch (Exception x) { } ar.release(); ar = null; eshityapti = false;
                    p.edit().putLong("heyOxirgi", now).putInt("heySoni", p.getInt("heySoni", 0) + 1).apply();
                    hm.chaqirildi();
                    sleep(1500);
                    continue;
                }
                oldingi = b;
            }
        } catch (InterruptedException x) {
        } catch (Throwable x) {
            Hamroh.sp(hm).edit().putString("heyXato", String.valueOf(x.getMessage())).apply();
        } finally {
            eshityapti = false;
            if (ar != null) { try { ar.stop(); } catch (Exception x) { } ar.release(); }
            if (wl != null) wl.release();
            try { if (mel != null) mel.close(); if (emb != null) emb.close(); if (bosh != null) bosh.close(); } catch (Exception x) { }
        }
    }

    // sezgirlik: 0 = kam adashsin, 1 = o'rtacha, 2 = oson eshitsin
    private static float chegara(int s) { return s <= 0 ? 0.9f : s == 1 ? 0.65f : 0.4f; }
}
