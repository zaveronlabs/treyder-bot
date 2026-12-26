#!/bin/bash
mkdir -p natija; rm -f natija/*
P=uz.zaveron.yodla; F=natija/natija.txt; n=0
adb shell settings put system screen_off_timeout 1800000; adb shell svc power stayon true
adb install -r new.apk; echo "ORNATISH=$?" | tee $F
adb shell pm grant $P android.permission.RECORD_AUDIO; adb shell pm grant $P android.permission.POST_NOTIFICATIONS
adb shell appops set $P SYSTEM_ALERT_WINDOW allow
adb shell pm list packages | grep -iE "youtube|music|contacts|messag|chrome|vending|calcul" | tee -a $F
adb shell am start -n $P/.MainActivity >/dev/null; sleep 12
adb shell settings put secure enabled_accessibility_services $P/$P.Qulf; adb shell settings put secure accessibility_enabled 1
adb shell cmd notification allow_listener $P/$P.Quloq; sleep 4
k() { n=$((n+1)); local id=$(printf "%02d" $n); local b=$(printf '%s' "$2" | base64 -w0)
  adb shell am broadcast -n $P/.SinovR --es nom "$1" --es a "$b" --es id "$id" --include-stopped-packages >/dev/null
  for i in $(seq 40); do R=$(adb shell cat /sdcard/Android/data/$P/files/$id.txt 2>/dev/null); case "$R" in *TAMOM*) break;; esac; sleep 0.7; done
  echo "=== $id $1 $2" >> $F; echo "$R" | head -${3:-14} | cut -c1-200 >> $F; }
s() { adb exec-out screencap -p > natija/$1.png; }
adb shell wm size 864x1920; adb shell wm density 340; sleep 3; adb shell wm size >> $F
k yoq x; sleep 4
adb shell appops set $P PROJECT_MEDIA allow
adb shell wm size 864x1920; sleep 2; adb shell wm size >> $F; adb shell dumpsys window displays | grep -m3 -E 'init=|cur=' >> $F
adb logcat -c
adb shell am start -n $P/.SinovOyin >/dev/null; sleep 5
k barmoq x 60
k oyin kuzat; sleep 40; s oyin1
adb shell am broadcast -n $P/.SinovR --es nom oyin --es a $(printf holat | base64) --es id avtosiz >/dev/null; sleep 2; k oyin holat   # avto o'chadi
adb shell input tap 80 78; sleep 50; s oyin2; k oyin holat          # 👁 -> 🏐
# Gojo tegsa kuzatishga o'tishi kerak
adb shell input tap 1200 300; sleep 1; adb shell input tap 1200 300; sleep 3; k oyin holat; s oyin3
adb shell input tap 80 78; sleep 14; k oyin holat; s oyin4
k oyin toxta 90
k oyin holat; adb shell am start -n $P/.MainActivity >/dev/null; sleep 5
adb logcat -d -s SINOVOYIN | cut -c1-160 > natija/oyin.txt; grep HISOB natija/oyin.txt | tail -1 >> $F; grep kadr natija/oyin.txt | tail -2 >> $F
adb logcat -d | grep -iE "Fatal signal|FATAL EXCEPTION|GestureDesc|MotionEventInjector|SecurityException|MediaProjection|AccessibilityManagerS|InputFilter|AccessibilityInputF" -A2 | cut -c1-200 | tail -200 > natija/logcat.txt
cat $F
