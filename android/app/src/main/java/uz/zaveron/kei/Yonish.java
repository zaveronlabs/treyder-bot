package uz.zaveron.kei;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

// Telefon yonganda yoki ilova yangilanganda Kei o'zi qaytadi, eslatmalar qayta qo'yiladi
public class Yonish extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        if ("uz.zaveron.kei.YODLA".equals(i.getAction())) {         // Yodla ochildi yoki yopildi (dars paytida Kei chetga chiqadi)
            Hamroh.yodlaOldinda = i.getBooleanExtra("on", false);
            Hamroh h = Hamroh.men;
            if (h != null) h.yodlaYangila();
            return;
        }
        try { Asbob.rejala(c); } catch (Exception e) { }
        try { Hamroh.kerakBolsa(c); } catch (Exception e) { }
    }
}
