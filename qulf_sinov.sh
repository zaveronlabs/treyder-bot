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
k yoq x
k ekran_oqi '{}'
k gap 'sozlamalarni och'
k ekran_oqi '{}'
k ilova_och '{"nom":"Settings"}' 30
k ekran_sur '{"yon":"past"}' 30; s sozlama
k ekran_bos '{"matn":"Accessibility"}'
k telefon_tugma '{"tugma":"orqaga"}' 6
k ekran_sur '{"yon":"tepa"}' 12
k ekran_bos '{"matn":"Search settings"}' 12
k ekran_yoz '{"matn":"battery","qidir":true}' 20; s qidiruv
k telefon_tugma '{"tugma":"bosh_ekran"}' 25
k ilova_och '{"nom":"Contacts"}' 20; s kontakt
adb shell am start -a android.intent.action.INSERT -t vnd.android.cursor.dir/contact >/dev/null; sleep 5
k ekran_oqi '{}' 30
k ekran_yoz '{"matn":"Akmal","raqam":0}' 30; s ism
k ekran_bos '{"matn":"Save"}' 6
k ekran_bos '{"matn":"Save"}' 6
sleep 2; k gap "yo'q kerak emas"
k ekran_bos '{"matn":"Save"}' 6
k ekran_bos '{"matn":"Save"}' 6
sleep 2; k gap "ha"
k ekran_bos '{"matn":"Save"}' 12; s saqlandi
adb shell am start -a android.intent.action.SENDTO -d sms:123 >/dev/null; sleep 6
k ekran_oqi '{}'
adb shell am start -n $P/.MainActivity >/dev/null; sleep 3
k ekran_bos '{"x":500,"y":500}'
k telefon_tugma '{"tugma":"bosh_ekran"}' 5
adb shell am start -a android.settings.SETTINGS >/dev/null; sleep 3
k ekran_bos '{"x":500,"y":500}' 16
k yangi x
k ekran_oqi '{}'
k telefon_sozla '{"nima":"ovoz","qiymat":"40"}'
k gap 'musiqa'
k musiqa_qoy '{"qidiruv":"lofi hip hop"}'; s musiqa1
k ekran_oqi '{}' 25
k musiqa_qoy '{"qidiruv":"lofi hip hop","ilova":"youtube music"}'; s musiqa2
adb logcat -d | grep -E "FATAL|AndroidRuntime" -A12 | tail -60 > natija/logcat.txt
cat $F
