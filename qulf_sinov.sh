#!/bin/bash
OVOZ=1
mkdir -p natija; rm -f natija/*
Y=uz.zaveron.yodla; K=uz.zaveron.kei; F=natija/natija.txt; n=0
adb shell settings put system screen_off_timeout 1800000; adb shell svc power stayon true
adb shell wm size 720x1560; adb shell wm density 290; sleep 3; adb shell wm size >> $F
ha() { adb shell input tap 497 832; sleep 2; }      # Ha / Yo'q oynasidagi "Ha"
j() { k $K js "$1; 1" 1; sleep ${2:-2}; }
k() { n=$((n+1)); local P=$1 id=$(printf "%02d" $n) b=$(printf '%s' "$3" | base64 -w0)
  adb shell am broadcast -n $P/.SinovR --es nom "$2" --es a "$b" --es id "$id" --include-stopped-packages >/dev/null
  for i in $(seq ${N:-40}); do R=$(adb shell cat /sdcard/Android/data/$P/files/$id.txt 2>/dev/null); case "$R" in *TAMOM*) break;; esac; sleep 0.7; done
  echo "=== $id ${P##*.} $2 $3" >> $F; echo "$R" | head -${4:-14} | cut -c1-2500 >> $F; }
s() { adb exec-out screencap -p > natija/$1.png; }
b() { for z in 1 2 3; do adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; X=$(adb shell cat /sdcard/u.xml | python3 -c "
import sys,re
for m in re.finditer(r'<node[^>]*>',sys.stdin.read()):
    t=m.group(0); v=[__import__('html').unescape(x) for x in re.findall(r'(?:text|content-desc)=\"([^\"]*)\"',t)]
    if any(x.lower().startswith(sys.argv[1].lower()) for x in v if x):
        q=list(map(int,re.findall(r'\d+',re.search(r'bounds=\"([^\"]*)\"',t).group(1)))); print((q[0]+q[2])//2,(q[1]+q[3])//2); break
" "$1"); [ -n "$X" ] && break; sleep 1.5; done; echo "bos '$1' -> $X" >> $F; [ -n "$X" ] && adb shell input tap $X; sleep ${2:-2}; }
adb install -r yodla.apk; echo "YODLA=$?" >> $F
adb shell pm grant $Y android.permission.RECORD_AUDIO; adb shell pm grant $Y android.permission.POST_NOTIFICATIONS; adb shell appops set $Y SYSTEM_ALERT_WINDOW allow
adb shell am start -n $Y/.MainActivity >/dev/null; sleep 10; k $Y ek x; k $Y js 'typeof rexSync+" "+(rexSync(),1)'
adb shell content call --uri content://uz.zaveron.yodla.kei --method ol 2>&1 | head -3 | cut -c1-300 >> $F
adb install -r kei.apk; echo "KEI=$?" >> $F; adb logcat -c
adb shell am start -n $K/.MainActivity >/dev/null; sleep 14; s 01birinchi
k $K oqi x; k $Y oqi x
adb shell pm grant $K android.permission.RECORD_AUDIO; adb shell pm grant $K android.permission.POST_NOTIFICATIONS; adb shell appops set $K SYSTEM_ALERT_WINDOW allow; j "Kei.tanishdi()"
sleep 25; adb shell am force-stop $K; sleep 1; adb shell am start -n $K/.MainActivity >/dev/null; sleep 20; adb shell am start -n $K/.MainActivity >/dev/null; sleep 12; s 02zulmat; sleep 6; s 03qora
j 'hodisa({tur:"holat",holat:3}),keiga("kei.holat(\"gapir\")")' 1; s 04gapir; j 'hodisa({tur:"holat",holat:0}),keiga("kei.holat(\"tinch\")")'
adb shell input tap 360 780; sleep 3; s 05bosildi; sleep 8; s 06xato
j 'och("menyu"),och("korinish")'; s 07sozlama; j 'orqaga(),orqaga()'
adb shell input keyevent 3; sleep 6; s 08kichik; adb shell input tap 655 340; sleep 3; s 09kichikbos; sleep 5
k $K ozingni_sozla '{"nima":"korinish","qiymat":"kei"}'; sleep 9; s 10kei_kichik; adb shell am start -n $K/.MainActivity >/dev/null; sleep 9; s 11kei
k $K ozingni_sozla '{"nima":"korinish","qiymat":"zulmat"}'; sleep 5; s 12zulmat; k $K js 'document.getElementById("kei").src+" "+document.body.dataset.v'; k $K js 'document.getElementById("kei").contentWindow.kei.tur()+" "+document.getElementById("kei").contentWindow.innerWidth'; k $K js 'document.getElementById("kei").contentWindow.kei.holat("gapir");1'; sleep 2; s 12gapir
# yozma miya (telefonni boshqarish bilan)
adb shell settings put secure enabled_accessibility_services $K/$K.Xizmat; adb shell settings put secure accessibility_enabled 1; sleep 4
adb shell am start -n $K/.MainActivity >/dev/null; sleep 5; N=300 k $K qol x 120; s 14qol; adb shell am start -n $K/.MainActivity >/dev/null; sleep 4
adb shell cmd notification allow_listener $K/$K.Quloq; sleep 2; adb shell "cmd notification post -S messaging --conversation 'Ali' --message 'Ali:Salom, ertaga kelasanmi' sinov1 matn" >> $F 2>&1; sleep 2
adb install -r video.apk >> $F 2>&1; adb install -r tg.apk >> $F 2>&1; adb shell pm grant uz.sinov.video android.permission.POST_NOTIFICATIONS
adb shell am start -n uz.sinov.video/.V >/dev/null; sleep 4; N=80 k $K saq 1 40; adb shell am force-stop uz.sinov.video; adb shell am start -n uz.sinov.video/.V >/dev/null; sleep 4; adb logcat -d -s VIDEO | tail -4 >> $F; echo "--- endi" >> $F; N=80 k $K saq 2 40; s 22video; adb logcat -d -s VIDEO | tail -8 >> $F
adb shell am start -n $K/.MainActivity >/dev/null; sleep 4; j 'och("saqlangan")'; s 23saqlangan; j 'orqaga()'
adb shell am start -n uz.sinov.video/.V >/dev/null; sleep 4; N=80 k $K tez 1 80; s 24tez; adb logcat -d -s VIDEO | grep YUBORILDI >> $F
adb shell am start -n $K/.MainActivity >/dev/null; sleep 4; N=120 k $K tez 2 80; adb logcat -d -s VIDEO | grep YUBORILDI >> $F; s 25tez; adb shell am start -n $K/.MainActivity >/dev/null; sleep 4
adb shell am start -n $K/.MainActivity >/dev/null; sleep 3; N=150 k $K yod x 60; adb logcat -d -s VIDEO | grep YUBORILDI | tail -3 >> $F
# zaxira yo'l va ruxsatsiz burchak: "ustida ko'rinish" o'chirilgan, faqat xizmat bor
adb shell am start -n uz.sinov.video/.V >/dev/null; sleep 3; adb shell am start -n $K/.MainActivity >/dev/null; sleep 4; N=120 k $K zax x 60; adb logcat -d -s VIDEO | grep YUBORILDI | tail -2 >> $F; s 26zax
adb shell am start -n $K/.MainActivity >/dev/null; sleep 3; adb shell appops set $K SYSTEM_ALERT_WINDOW deny; adb shell am startservice -n $K/.Hamroh -a pufak >> $F 2>&1; sleep 2; adb shell am force-stop $K; sleep 2; adb shell settings put secure enabled_accessibility_services x/y; sleep 1; adb shell settings put secure enabled_accessibility_services $K/$K.Xizmat; adb shell am start -n $K/.MainActivity >/dev/null; sleep 9; adb shell input keyevent 3; sleep 5; s 27ruxsatsiz; adb shell dumpsys window windows | grep -E "Window #|ty=" | grep -A1 "zaveron.kei" | head -8 | cut -c1-200 >> $F
adb shell input tap 655 340; sleep 3; s 28ruxsatsizbos; sleep 6; adb shell am start -n uz.sinov.video/.V >/dev/null; sleep 4; s 29videoustida; adb shell appops set $K SYSTEM_ALERT_WINDOW allow; adb shell am start -n $K/.MainActivity >/dev/null; sleep 4
N=80 k $K pard 1 40; s 16qaytdi; k $K pard 2 30; s 17parda; sleep 9; s 18ozi; k $K pard 2 30; adb shell input tap 360 900; sleep 4; s 19bosildi
k $K pard 3 30; s 20parda; sleep 10; s 21ozi
adb shell input keyevent 3; sleep 2; adb shell am start -a android.intent.action.MANAGE_APP_PERMISSIONS --es android.intent.extra.PACKAGE_NAME $Y >> $F 2>&1; sleep 6; s 15rux; k $K rux x 60; adb shell am start -n $K/.MainActivity >/dev/null; sleep 4
# desc
[ -n "$OVOZ" ] && { adb push sinov/s.mp3 /sdcard/Android/data/$K/files/s.mp3 >> $F 2>&1; N=900 k $K zul x 400; adb shell cat /sdcard/Android/data/$K/files/zulyol.txt > natija/zulyol.txt; for g in 0 1 2; do adb pull /sdcard/Android/data/$K/files/uz$g.pcm natija/ >> $F 2>&1; done ; }
adb shell input keyevent 3; sleep 6; s 13kichik; adb shell pidof $K >> $F
adb logcat -b events -d | grep -E "am_proc_died|am_kill|am_crash|wm_finish|am_proc_start" | grep -iE "zaveron|gms" | cut -c1-260 >> $F
adb logcat -d | grep -iE "fonts.provider|emoji" | cut -c1-200 | tail -15 >> $F
adb logcat -d | grep -iE "Fatal signal|FATAL EXCEPTION|SecurityException|KEI ERR|KEI GL|chromium.*(Error|XATO)" -A4 | grep -iE "zaveron|FATAL|chromium|KEI|Exception" | cut -c1-260 | tail -80 > natija/logcat.txt
cat $F
# 6394796
# f78dc14
