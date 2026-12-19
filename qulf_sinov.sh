#!/bin/bash
mkdir -p natija; rm -f natija/*
P=uz.zaveron.yodla
adb shell settings put system screen_off_timeout 1800000
adb shell svc power stayon true
adb install -r new.apk; echo "ORNATISH=$?"
adb shell am start -n $P/.MainActivity
sleep 12
adb exec-out screencap -p > natija/0_yodla.png
adb shell dpm set-active-admin $P/.Himoya 2>&1 | tee natija/admin.txt
adb shell dumpsys device_policy | grep -i -A2 "himoya" | head -5 | tee -a natija/admin.txt
echo "--- uninstall (muvaffaqiyatsiz bo'lishi kerak):" | tee -a natija/admin.txt
adb uninstall $P 2>&1 | tee -a natija/admin.txt
adb shell pm list packages | grep -c $P | tee -a natija/admin.txt
adb logcat -d | grep -iE "FATAL|AndroidRuntime.*yodla" | tail -20 > natija/logcat.txt
cat natija/logcat.txt
