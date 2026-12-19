#!/bin/bash
mkdir -p natija; rm -f natija/*
P=uz.zaveron.yodla
adb shell settings put system screen_off_timeout 1800000
adb shell svc power stayon true
adb install -r new.apk; echo "ORNATISH=$?"
adb shell dumpsys package $P | grep -m2 -E "versionCode|versionName"
adb shell settings put secure enabled_accessibility_services $P/$P.Qulf
adb shell settings put secure accessibility_enabled 1
sleep 6
adb logcat -c
# 1) qulf sinovi (1 daqiqa), Yodla ochiq
adb shell am start -n $P/.MainActivity --ez qulfSinov true
sleep 10
adb exec-out screencap -p > natija/0_yodla.png
echo "--- Recents ro'yxatida Yodla bormi (qulf paytida):"
adb shell dumpsys activity recents | grep -iE "yodla|excludeFromRecents|Recent #" | head -20 > natija/recents_qulf.txt; cat natija/recents_qulf.txt
# 2) Recents tugmasi: qulf darhol bosh ekranga qaytarishi kerak
adb shell input keyevent KEYCODE_APP_SWITCH
sleep 0.5
adb exec-out screencap -p > natija/1_recents_0_5s.png
sleep 2.5
adb exec-out screencap -p > natija/2_recents_3s.png
adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; adb shell cat /sdcard/u.xml | grep -oE 'resource-id="[^"]*(clear_all|overview|snapshot|task)[^"]*"' | sort -u > natija/recents_elementlar.txt
echo "--- 3 s dan keyin Recents elementlari (bo'sh bo'lishi kerak):"; cat natija/recents_elementlar.txt
# 3) bosh ekran ochiq qolishi kerak (qulf chiqmasligi)
adb shell input keyevent KEYCODE_HOME
sleep 4
adb exec-out screencap -p > natija/3_bosh_ekran.png
adb shell dumpsys window | grep -E "mCurrentFocus" > natija/fokus_bosh.txt; cat natija/fokus_bosh.txt
# 4) majburan to'xtatish: maxsus imkoniyat o'chadimi
adb shell am force-stop $P
sleep 4
echo "--- force-stop dan keyin:"; adb shell settings get secure enabled_accessibility_services | tee natija/forcestop.txt
# 5) WRITE_SECURE_SETTINGS berilgan, qulf yoqiq bo'lmasa (sinov rejimi) qayta yoqmaydi - faqat ruxsat berilishini tekshiramiz
adb shell pm grant $P android.permission.WRITE_SECURE_SETTINGS; echo "GRANT=$?" | tee -a natija/forcestop.txt
sleep 60
adb logcat -d | grep -iE "FATAL|AndroidRuntime|yodla|Qulf" | tail -60 > natija/logcat.txt
cat natija/logcat.txt
