package uz.zaveron.kei;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;

// Fayllar ilovasidan zip'ni "Ulashish" -> Kei qilinganda: qahramonni o'rnatadi
public class QahramonOl extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Intent i = getIntent();
        final Uri u = i == null ? null : Intent.ACTION_SEND.equals(i.getAction()) ? (Uri) i.getParcelableExtra(Intent.EXTRA_STREAM) : i.getData();
        if (u == null) { finish(); return; }
        Toast.makeText(this, "Qahramon ochilyapti...", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            String x = Qahramon.ornat(getApplicationContext(), u);
            runOnUiThread(() -> {
                Toast.makeText(this, x.isEmpty() ? "Yangi qahramon tayyor!" : "RUXSAT".equals(x) ? "Telefon faylni bermadi. Kei → sozlama → Ko'rinishi sahifasida ruxsat ber" : "Ochilmadi: " + x, Toast.LENGTH_LONG).show();
                finish();
            });
        }).start();
    }
}
