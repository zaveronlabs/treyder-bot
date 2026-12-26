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
  echo "=== $id $1 $2" >> $F; echo "$R" | head -${3:-14} | cut -c1-520 >> $F; }
s() { adb exec-out screencap -p > natija/$1.png; }
adb shell wm size 864x1920; adb shell wm density 340; sleep 3; adb shell wm size >> $F
k yoq x; sleep 4
adb shell appops set $P PROJECT_MEDIA allow
adb shell wm size 864x1920; sleep 2; adb shell wm size >> $F; adb shell dumpsys window displays | grep -m3 -E 'init=|cur=' >> $F
adb logcat -c
adb shell am start -n $P/.SinovOyin >/dev/null; sleep 5
k barmoq x 60
t() { adb shell input tap $1 61; }                                     # panel: 74, 176, 278
k usul bosh; k usul holat; s oyin1
t 278; sleep 1; t 176; sleep 1; k usul holat                              # video va boshlash
for z in 1 2 3; do k usul kut; [ $z = 2 ] && s oyin2; [ $((z%2)) = 1 ] && t 74 || t 176; sleep 1; done
k usul holat; t 278; sleep 5; s oyin3
adb logcat -d -s KeiVideo:V MediaRecorder:V MPEG4Writer:W | tail -40 | cut -c1-260 > natija/video.txt; adb shell ls -la /sdcard/Movies/Kei/ >> $F 2>&1
adb shell content query --uri content://media/external/video/media --projection _display_name:_size:duration:relative_path >> $F
V=$(adb shell ls /sdcard/Movies/Kei/ | tail -1 | tr -d '\r'); adb pull "/sdcard/Movies/Kei/$V" natija/kei.mp4
k oyin mashq; sleep 15; k oyin holat
k oyin toxta 90
k usul unut
(sleep 2; adb shell am start -n $P/.MainActivity >/dev/null; sleep 8; s confirm; adb shell uiautomator dump /sdcard/u.xml >/dev/null; B=$(adb shell cat /sdcard/u.xml | grep -oE 'text="(Ha|HA)"[^>]*bounds="[^"]*"' | grep -oE '[0-9]+' | tail -4 | xargs); set -- $B; [ -n "$4" ] && adb shell input tap $((($1+$3)/2)) $((($2+$4)/2))) &
k confirm x; wait
adb logcat -d -s SINOVOYIN | cut -c1-160 > natija/oyin.txt; grep HISOB natija/oyin.txt | tail -1 >> $F; grep kadr natija/oyin.txt | tail -2 >> $F
adb logcat -d | grep -iE "Fatal signal|FATAL EXCEPTION|GestureDesc|MotionEventInjector|SecurityException|MediaProjection|AccessibilityManagerS|InputFilter|AccessibilityInputF" -A2 | cut -c1-200 | tail -200 > natija/logcat.txt
cat $F
