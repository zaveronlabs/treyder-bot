package uz.zaveron.yodla;

import android.app.Activity;
import android.content.Intent;
import android.media.projection.MediaProjectionConfig;
import android.media.projection.MediaProjectionManager;
import android.os.Build;
import android.os.Bundle;

/** Ekranni tez ko'rish uchun Android'ning ruxsat oynasi. Faqat Gojo bosadi. */
public class OyinRuxsat extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (b != null) return;
        MediaProjectionManager m = (MediaProjectionManager) getSystemService(MEDIA_PROJECTION_SERVICE);
        try {
            startActivityForResult(Build.VERSION.SDK_INT >= 34 ? m.createScreenCaptureIntent(MediaProjectionConfig.createConfigForDefaultDisplay()) : m.createScreenCaptureIntent(), 1);
        } catch (Exception e) { finish(); }
    }

    @Override protected void onActivityResult(int kod, int natija, Intent d) {
        super.onActivityResult(kod, natija, d);
        if (natija == RESULT_OK && d != null) {
            Intent i = new Intent(this, Oyinchi.class).putExtra("kod", natija).putExtra("d", d);
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(i); else startService(i);
            Intent o = Oyinchi.oyinNiyat(this);
            if (o != null && !Oyinchi.oyindami(this)) try { startActivity(o.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); } catch (Exception e) { }
        }
        finish();
    }
}
