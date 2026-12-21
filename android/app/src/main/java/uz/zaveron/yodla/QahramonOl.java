package uz.zaveron.yodla;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;

// Fayllar ilovasidan zip'ni "Ulashish" -> Yodla qilinganda: qahramonni o'rnatadi
public class QahramonOl extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Intent i = getIntent();
        Uri u = null;
        if (i != null) {
            if (Intent.ACTION_SEND.equals(i.getAction())) u = i.getParcelableExtra(Intent.EXTRA_STREAM);
            else u = i.getData();
        }
        if (u == null) { finish(); return; }
        final Uri uri = u;
        Toast.makeText(this, "Qahramon ochilyapti...", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            String yol = null, xato = null;
            try { yol = MainActivity.qahramonOch(getApplicationContext(), uri); }
            catch (Throwable e) { xato = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage(); }
            final String y = yol;
            final String x = "RUXSAT".equals(xato) ? "Telefon faylni bermadi. Yodla → Kei sahifasida «Barcha fayllarga ruxsat»ni yoq" : xato;
            Hamroh.sp(this).edit().putString("qahramonXato", y != null ? "" : "Ochilmadi: " + (x == null ? "noma'lum xato" : x)).apply();
            runOnUiThread(() -> {
                if (y != null) {
                    Hamroh.sp(this).edit().putString("modelYol", y).remove("poz").putBoolean("kei", true).apply();
                    Hamroh h = Hamroh.men; if (h != null) h.pufakQayta();
                    Toast.makeText(this, "Yangi qahramon tayyor!", Toast.LENGTH_LONG).show();
                } else Toast.makeText(this, "Ochilmadi: " + (x == null ? "noma'lum xato" : x), Toast.LENGTH_LONG).show();
                finish();
            });
        }).start();
    }
}
