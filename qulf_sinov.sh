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
k elon x
for f in organ ozi asl begona; do adb push ovz/$f.pcm /sdcard/Android/data/$P/files/$f.pcm >/dev/null; done
k ovozim x
k gap 'sozlamalarni och'
k ilova_och '{"nom":"Settings"}' 30
k ekran_bos '{"matn":"Search settings"}' 12
k ekran_yoz '{"matn":"battery","qidir":true}' 25; s qidiruv
k ekran_bos '{"matn":"battery percentage"}' 16
k telefon_tugma '{"tugma":"bosh_ekran"}' 25; s uy
adb shell am start -a android.intent.action.INSERT -t vnd.android.cursor.dir/contact >/dev/null; sleep 6
k ekran_yoz '{"matn":"Akmal"}' 30
k ekran_bos '{"matn":"Save"}' 6
sleep 1; s sora; adb shell dumpsys window windows | grep -E 'Window #|mHasSurface|isOnScreen|HideOverlay|mForceHide' | grep -A3 -i yodla | cut -c1-200 >> $F
# Kei o'zi "Ha" ni bosa olmasligi kerak
k ekran_bos '{"x":650,"y":540}' 5
k ekran_bos '{"matn":"Save"}' 6; sleep 1; s sora2
W=$(adb shell wm size | grep -oE '[0-9]+x[0-9]+' | tail -1 | cut -dx -f1); H=$(adb shell wm size | grep -oE '[0-9]+x[0-9]+' | tail -1 | cut -dx -f2)
adb shell input tap $((W*65/100)) $((H*54/100)); sleep 1; s sora3
k ekran_bos '{"matn":"Save"}' 12; s saqlandi
adb logcat -d | grep -E "FATAL EXCEPTION" -A12 | tail -60 > natija/logcat.txt
cut -c1-400 $F
