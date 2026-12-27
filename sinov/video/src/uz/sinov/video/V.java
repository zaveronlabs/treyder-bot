package uz.sinov.video;
import android.app.*; import android.content.*; import android.os.Bundle; import android.util.Log; import android.widget.*;
// soxta "Instagram": Share > Copy link va javob yozsa bo'ladigan bildirishnoma
public class V extends Activity {
    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout l = new LinearLayout(this); l.setOrientation(1); l.setPadding(30, 500, 30, 30);
        TextView t = new TextView(this); t.setText("Reel: mushuk raqsga tushyapti"); l.addView(t);
        Button u = new Button(this); u.setText("↗"); u.setContentDescription("Share"); l.addView(u);
        u.setOnClickListener(v -> {
            Dialog d = new Dialog(this); LinearLayout k = new LinearLayout(this); k.setOrientation(1);
            for (String s : new String[]{"Add to story", "Copy link"}) { Button x = new Button(this); x.setText(s); x.setAllCaps(false); k.addView(x);
                x.setOnClickListener(w -> { Log.i("VIDEO", "bosildi " + s); if (s.startsWith("Copy")) { ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("link", "https://www.instagram.com/reel/SINOV123/?igsh=1")); d.dismiss(); } }); }
            d.setContentView(k); d.show(); });
        setContentView(l);
        NotificationManager m = getSystemService(NotificationManager.class); m.createNotificationChannel(new NotificationChannel("a", "a", 3));
        PendingIntent p = PendingIntent.getBroadcast(this, 1, new Intent(this, J.class), PendingIntent.FLAG_MUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification.Action a = new Notification.Action.Builder(null, "Reply", p).addRemoteInput(new RemoteInput.Builder("javob").setLabel("Reply").build()).build();
        m.notify(7, new Notification.Builder(this, "a").setSmallIcon(android.R.drawable.ic_dialog_email).setContentTitle("Ali").setContentText("Bugun kelasanmi").addAction(a).build());
    }
    @Override public void onPause() { super.onPause(); Log.i("VIDEO", "PAUZA"); }
    @Override public void onResume() { super.onResume(); Log.i("VIDEO", "DAVOM"); }
}

