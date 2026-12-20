#!/bin/bash
mkdir -p natija; rm -f natija/*
P=uz.zaveron.yodla
adb shell settings put system screen_off_timeout 1800000
adb shell svc power stayon true
adb install -r new.apk; echo "ORNATISH=$?"
adb shell pm grant $P android.permission.RECORD_AUDIO
adb shell pm grant $P android.permission.POST_NOTIFICATIONS
adb shell appops set $P SYSTEM_ALERT_WINDOW allow
adb logcat -c
adb shell am start -n $P/.MainActivity --ez rexSinov true
sleep 30
adb exec-out screencap -p > natija/1_rex_sinov.png
echo "--- Edge ovoz sinovi (bayt):" | tee natija/rex.txt
adb shell cat /sdcard/Android/data/$P/files/rex_sinov.txt | tee -a natija/rex.txt
echo "--- xizmat:" | tee -a natija/rex.txt
adb shell dumpsys activity services $P/.Hamroh | grep -iE "ServiceRecord|isForeground|foregroundServiceType|types=" | head -5 | tee -a natija/rex.txt
adb shell input keyevent KEYCODE_HOME
sleep 8
adb exec-out screencap -p > natija/2_bosh_ekran_pufak.png
sleep 2
adb exec-out screencap -p > natija/2b_bosh_ekran.png
adb shell dumpsys window windows | grep -iE "Window\{.*$P" | head -5 | tee -a natija/rex.txt
# Kei'ni bosish (o'ng yuqori burchak)
W=$(adb shell wm size | grep -oE '[0-9]+x[0-9]+' | tail -1 | cut -dx -f1); H=$(adb shell wm size | grep -oE '[0-9]+x[0-9]+' | tail -1 | cut -dx -f2)
D=$(adb shell wm density | grep -oE '[0-9]+' | tail -1)
X=$(( W - 65*D/160 )); Y=$(( 75*D/160 ))
echo "bosish $X $Y" | tee -a natija/rex.txt
adb shell input tap $X $Y
sleep 2
adb exec-out screencap -p > natija/3_bosildi.png
sleep 10
adb exec-out screencap -p > natija/4_keyin.png
adb shell am start -n $P/.MainActivity --es sahifa rex
sleep 5
adb exec-out screencap -p > natija/5_rex_sahifa.png
adb logcat -d | grep -iE "FATAL|AndroidRuntime|Hamroh|EdgeOvoz|chromium|Console|KEI|WebView" | tail -40 > natija/logcat.txt
cat natija/logcat.txt
