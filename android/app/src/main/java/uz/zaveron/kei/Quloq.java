package uz.zaveron.kei;

import android.content.ComponentName;
import android.content.Context;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.service.notification.NotificationListenerService;

import java.util.List;

// "Quloq": hozir qaysi musiqa yoki video o'ynayotganini biladi. Bildirishnoma matnlari o'qilmaydi va saqlanmaydi.
public class Quloq extends NotificationListenerService {
    static final long QADAM = 5000;
    static volatile String hozir = "";       // hozir o'ynayotgan narsa
    private final Handler h = new Handler(Looper.getMainLooper());
    private MediaSessionManager msm;
    private boolean yuryapti = false;
    private final MediaSessionManager.OnActiveSessionsChangedListener ozgardi = l -> uygot();

    static boolean ruxsatBor(Context c) {
        String s = Settings.Secure.getString(c.getContentResolver(), "enabled_notification_listeners");
        return s != null && s.contains(c.getPackageName() + "/");
    }

    @Override
    public void onListenerConnected() {
        msm = (MediaSessionManager) getSystemService(MEDIA_SESSION_SERVICE);
        try { msm.addOnActiveSessionsChangedListener(ozgardi, new ComponentName(this, Quloq.class), h); } catch (Exception e) { }
        uygot();
    }

    @Override
    public void onListenerDisconnected() {
        try { msm.removeOnActiveSessionsChangedListener(ozgardi); } catch (Exception e) { }
        h.removeCallbacks(tik);
        yuryapti = false;
        hozir = "";
    }

    @Override public void onNotificationPosted(android.service.notification.StatusBarNotification sbn) { uygot(); }

    private void uygot() { if (!yuryapti) { yuryapti = true; h.postDelayed(tik, QADAM); } }

    private final Runnable tik = new Runnable() {
        @Override public void run() {
            String nom = "";
            try {
                List<MediaController> l = msm.getActiveSessions(new ComponentName(Quloq.this, Quloq.class));
                for (MediaController mc : l) {
                    PlaybackState ps = mc.getPlaybackState();
                    MediaMetadata md = mc.getMetadata();
                    if (ps == null || ps.getState() != PlaybackState.STATE_PLAYING || md == null) continue;
                    String t = matn(md, MediaMetadata.METADATA_KEY_TITLE), a = matn(md, MediaMetadata.METADATA_KEY_ARTIST);
                    if (a.isEmpty()) a = matn(md, MediaMetadata.METADATA_KEY_ALBUM_ARTIST);
                    if (t.isEmpty()) continue;
                    nom = a.isEmpty() ? t : t + " — " + a;
                    break;
                }
            } catch (Exception e) { }
            hozir = nom;
            if (!nom.isEmpty()) h.postDelayed(this, QADAM); else yuryapti = false;
        }
    };

    private static String matn(MediaMetadata md, String k) { CharSequence s = md.getText(k); return s == null ? "" : s.toString().trim(); }
}
