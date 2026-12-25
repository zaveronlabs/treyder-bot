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
k yoq x; sleep 5
for f in organ ozi asl begona; do adb push ovz/$f.pcm /sdcard/Android/data/$P/files/$f.pcm | tail -1 >> $F; done
adb shell ls -la /sdcard/Android/data/$P/files/ >> $F; adb shell pidof $P >> $F
adb logcat -c
k ovozim x 30; adb shell pidof $P >> $F
for i in $(seq 25); do adb shell cat /sdcard/Android/data/$P/files/02.txt 2>/dev/null | grep -q TAMOM && break; sleep 2; done
adb shell cat /sdcard/Android/data/$P/files/02.txt >> $F 2>&1; adb shell pidof $P >> $F; adb shell "cat /proc/cpuinfo | grep -c processor; uptime" >> $F
adb logcat -d | grep -iE "Fatal signal|FATAL EXCEPTION|DEBUG   :|onnx|$P|lowmem|OutOfMemory" | tail -70 | cut -c1-220 > natija/logcat.txt
cat $F
