package uz.sinov.video;
import android.content.*; import android.os.Bundle; import android.util.Log;
public class J extends BroadcastReceiver { @Override public void onReceive(Context c, Intent i) { Bundle b = android.app.RemoteInput.getResultsFromIntent(i); Log.i("VIDEO", "JAVOB KELDI: " + (b == null ? null : b.getCharSequence("javob"))); } }
