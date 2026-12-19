package uz.zaveron.yodla;

import android.app.admin.DeviceAdminReceiver;
import android.content.Context;
import android.content.Intent;

// Qurilma administratori: yoqilgan bo'lsa, Yodla'ni avval shu ruxsatni olib tashlamasdan o'chirib (uninstall) bo'lmaydi.
// Qulf paytida Sozlamalar yopiq, shuning uchun dars vaqtida Yodla'dan qutulib bo'lmaydi.
public class Himoya extends DeviceAdminReceiver {
    @Override
    public CharSequence onDisableRequested(Context c, Intent i) {
        return "Himoyani o'chirsang, Yodla'ni o'chirib tashlash oson bo'lib qoladi. Koreya orzusi shu darslarga bog'liq. Rostdan ham o'chirasanmi?";
    }
}
