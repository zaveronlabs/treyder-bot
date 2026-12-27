package uz.zaveron.kei;

import android.accessibilityservice.AccessibilityService;
import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;
import android.provider.Settings;
import android.view.accessibility.AccessibilityEvent;

import java.util.Locale;

// Kei'ning "ko'zi va qo'li": qaysi ilova ochiqligini biladi, Gojo yoqqan bo'lsa ekranni ko'radi va o'rniga bosadi.
public class Xizmat extends AccessibilityService {
    static volatile Xizmat men;
    static volatile String joriyIlova = "";
    static volatile String oldingi = "";        // Kei ilovasini ochishdan oldin turgan ilova ("videoni saqla" deganda o'shanga qaytadi)

    @Override protected void onServiceConnected() {
        men = this;
        Hamroh h = Hamroh.men;
        if (h != null) h.pufakXizmat();
    }
    @Override public void onDestroy() { men = null; Hamroh h = Hamroh.men; if (h != null) h.pufakXizmat(); super.onDestroy(); }
    @Override public void onInterrupt() { }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent e) {
        if (e == null || e.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED || e.getPackageName() == null || e.getClassName() == null) return;
        String pk = e.getPackageName().toString(), cl = e.getClassName().toString();
        if (!faoliyat(pk, cl) || pk.equals(joriyIlova)) return;
        boolean y = Kochish.YODLA.equals(pk) || Kochish.YODLA.equals(joriyIlova);
        if (!joriyIlova.isEmpty() && !joriyIlova.equals(getPackageName()) && getPackageManager().getLaunchIntentForPackage(joriyIlova) != null) oldingi = joriyIlova;
        joriyIlova = pk;
        Hamroh h = Hamroh.men;
        if (y && h != null) h.yodlaYangila();
    }

    // haqiqiy ilova sahifasimi (klaviatura va mayda oynalar emas)
    private boolean faoliyat(String pk, String cl) {
        if (cl.startsWith("android.inputmethodservice.") || klaviatura(pk)) return false;
        try { return getPackageManager().getActivityInfo(new ComponentName(pk, cl), 0) != null; }
        catch (Exception x) { return false; }
    }

    private boolean klaviatura(String pk) {
        try {
            String d = Settings.Secure.getString(getContentResolver(), Settings.Secure.DEFAULT_INPUT_METHOD);
            if (d != null && d.startsWith(pk + "/")) return true;
            android.view.inputmethod.InputMethodManager im = (android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            for (android.view.inputmethod.InputMethodInfo i : im.getEnabledInputMethodList()) if (pk.equals(i.getPackageName())) return true;
        } catch (Exception x) { }
        return false;
    }

    static boolean yoqilgan(Context c) {
        String s = Settings.Secure.getString(c.getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        return s != null && s.contains(c.getPackageName() + "/");
    }

    // ---------- Kei hech qachon ko'rmaydigan ilovalar ----------
    static final String[] BANK_NOM = {"ipak yuli mobile", "ipak yuli", "zoomrad", "kapitalbank", "uzum bank", "anorbank",
            "tbc uz", "tbc bank", "click", "click superapp", "payme", "paynet"};
    static final String[] BANK_PAKET = {"uz.dida.payme", "air.com.ssdsoftwaresolutions.clickuz"};
    private final java.util.Map<String, Boolean> bankKesh = new java.util.concurrent.ConcurrentHashMap<>();

    boolean bank(String pk) {
        Boolean b = bankKesh.get(pk);
        if (b != null) return b;
        boolean ha = false;
        for (String x : BANK_PAKET) if (x.equals(pk)) ha = true;
        if (!ha) try {
            PackageManager pm = getPackageManager();
            String nom = pm.getApplicationLabel(pm.getApplicationInfo(pk, 0)).toString().trim().toLowerCase(Locale.ROOT);
            for (String x : BANK_NOM) if (x.equals(nom)) { ha = true; break; }
        } catch (Exception e) { }
        bankKesh.put(pk, ha);
        return ha;
    }

    // SMS: bank tasdiqlash kodlari uchun
    boolean sms(String pk) {
        switch (pk) {
            case "com.google.android.apps.messaging": case "com.android.mms": case "com.samsung.android.messaging":
            case "com.android.messaging":
                return true;
        }
        try { return pk.equals(android.provider.Telephony.Sms.getDefaultSmsPackage(this)); } catch (Exception e) { return false; }
    }
}
