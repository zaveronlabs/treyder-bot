package org.telegram.messenger;
import android.app.*; import android.content.*; import android.os.Bundle; import android.util.Log; import android.view.View; import android.widget.*;
// soxta Telegram: suhbatlar ro'yxati, suhbat oynasi va "ulashish" (haqiqiysidek: oldin tanlanadi, keyin Send bosiladi)
public class R extends Activity {
    boolean chatda = false;
    @Override public void onCreate(Bundle b) { super.onCreate(b); qara(getIntent()); }
    @Override public void onNewIntent(Intent i) { super.onNewIntent(i); if (Intent.ACTION_SEND.equals(i.getAction())) getWindow().getDecorView().postDelayed(() -> qara(i), 250); }
    @Override public void onBackPressed() { if (chatda) royxat(null); else super.onBackPressed(); }
    void qara(Intent i) { royxat(Intent.ACTION_SEND.equals(i.getAction()) ? i.getStringExtra(Intent.EXTRA_TEXT) : null); }
    void royxat(String ulash) {
        chatda = false;
        LinearLayout l = new LinearLayout(this); l.setOrientation(1); l.setPadding(20, 90, 20, 20);
        TextView t = new TextView(this); t.setText(ulash == null ? "Telegram" : "Share with"); l.addView(t);
        for (String s : new String[]{ulash == null ? "Yangiliklar kanali" : "Saved Messages", "Ali", "Vali", "Ish guruhi"}) { Button x = new Button(this); x.setAllCaps(false); x.setText(s); x.setOnClickListener(v -> v.postDelayed(() -> chat(s, ulash), 200)); l.addView(x); }
        setContentView(l);
    }
    void chat(String kim, String matn) {
        chatda = true;
        LinearLayout l = new LinearLayout(this); l.setOrientation(1); l.setPadding(20, 90, 20, 20);
        TextView t = new TextView(this); t.setText(kim); l.addView(t);
        for (String s : new String[]{"Salom, ishlar qalay o'zi", "Bugun soat yettida uchrashamizmi"}) { TextView x = new TextView(this); x.setText(s); l.addView(x); }
        EditText e = new EditText(this); e.setHint("Message"); if (matn != null) e.setText(matn); l.addView(e);
        ImageButton y = new ImageButton(this); y.setContentDescription("Send"); y.setImageResource(android.R.drawable.ic_menu_send); l.addView(y);
        y.setOnClickListener(v -> { Log.i("VIDEO", "YUBORILDI " + kim + ": " + e.getText()); TextView x = new TextView(this); x.setText(e.getText()); l.addView(x, 3); e.setText(""); });
        setContentView(l);
    }
}
