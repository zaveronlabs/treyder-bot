package uz.sinov.video;
import android.app.Activity; import android.content.Intent; import android.os.Bundle; import android.util.*;
// soxta Telegram: "Start" bosilganini bildiradi
public class T extends Activity {
    @Override public void onCreate(Bundle b) {
        super.onCreate(b); Log.i("VIDEO", "TG " + getIntent().getData().getQueryParameter("domain"));
        String k = getIntent().getData().getQueryParameter("start");
        sendBroadcast(new Intent().setClassName("uz.zaveron.kei", "uz.zaveron.kei.SinovR").putExtra("nom", "kod").putExtra("id", "kod").putExtra("a", Base64.encodeToString(String.valueOf(k).getBytes(), 0)));
        finish();
    }
}
