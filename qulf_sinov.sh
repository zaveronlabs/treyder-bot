#!/bin/bash
mkdir -p natija; rm -f natija/*
Y=uz.zaveron.yodla; K=uz.zaveron.kei; F=natija/natija.txt; n=0
adb shell settings put system screen_off_timeout 1800000; adb shell svc power stayon true
adb shell wm size 720x1560; adb shell wm density 290; sleep 3; adb shell wm size >> $F
ha() { adb shell input tap 497 832; sleep 2; }      # Ha / Yo'q oynasidagi "Ha"
j() { k $K js "$1; 1" 1; sleep ${2:-2}; }
k() { n=$((n+1)); local P=$1 id=$(printf "%02d" $n) b=$(printf '%s' "$3" | base64 -w0)
  adb shell am broadcast -n $P/.SinovR --es nom "$2" --es a "$b" --es id "$id" --include-stopped-packages >/dev/null
  for i in $(seq 40); do R=$(adb shell cat /sdcard/Android/data/$P/files/$id.txt 2>/dev/null); case "$R" in *TAMOM*) break;; esac; sleep 0.7; done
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
b "Ruxsat berish" 3; s 02mikrofon; b "While using" 3; s 03bildirish; b "Ruxsat berish" 3; adb shell pm grant $K android.permission.POST_NOTIFICATIONS; adb shell input keyevent 4; sleep 2; s 04ustga
adb shell appops set $K SYSTEM_ALERT_WINDOW allow; adb shell am start -n $K/.MainActivity >/dev/null; sleep 2; s 05quloq; DG='(()=>{const w=document.getElementById("kei").contentWindow,c=w.document.getElementById("c"),g=c.getContext("webgl2")||c.getContext("webgl");w.kei.uygot();const p=new Uint8Array(4*c.width*20);g.readPixels(0,c.height>>1,c.width,20,g.RGBA,g.UNSIGNED_BYTE,p);let n=0;for(let i=3;i<p.length;i+=4)n+=p[i]>0;return [g.isContextLost(),c.width,c.height,w.innerWidth,w.innerHeight,n,document.getElementById("sahna").className].join(" ")})()'; k $K js "$DG"; sleep 5; s 05quloq2
b "Keyinroq" 2; s 06batareya; b "Keyinroq" 3; sleep 6; s 07uy
k $K js 'document.body.dataset.h+" "+document.getElementById("kei").contentWindow.KEI_OK+" "+innerWidth+"x"+innerHeight+" tanish="+document.getElementById("tanish").hidden'
KADR='(()=>{const w=document.getElementById("kei").contentWindow; if(!w.SN){w.SN=1;const f=()=>{w.SN++;w.requestAnimationFrame(f)};f()} return "kadr "+w.SN})()'
k $K js "$KADR"; sleep 3; k $K js "$KADR"; b "Sozlama" 2; s 08menyu; b "Imkoniyatlari" 2; s 09imkon; j 'orqaga()'; j 'och("xotira")'; s 10xotira
b "Suhbatlarni" 3; s 11confirm; b "Ha" 2; k $K oqi x 3; j 'orqaga(),orqaga()'; j 'och("suhbat")'; s 12suhbat; j 'orqaga()'
b "Yozib gaplashish" 3; s 13klaviatura; adb shell input text "salom"; adb shell input keyevent 66; sleep 6; s 14javob; adb shell input keyevent 4; sleep 1; j 'orqaga()'
adb shell input keyevent 3; sleep 4; adb shell am start -n $K/.MainActivity >/dev/null; sleep 5; k $K js "$KADR"; sleep 3; k $K js "$KADR"; s 14qaytib
j 'hodisa({tur:"holat",holat:3}),hodisa({tur:"javob",holat:3,m:JSON.stringify({sen:"Yangi uying yoqdimi?",u:"Voy, juda! Endi stolingda joy talashmayman. Qani, bugun ishda nimalar bo\u02bcldi, gapirib ber."})})'; s 14gap; j 'hodisa({tur:"holat",holat:0})' 0
adb shell settings put secure enabled_accessibility_services $K/$K.Xizmat:$Y/$Y.Qulf; adb shell settings put secure accessibility_enabled 1; sleep 4
adb shell input keyevent 3; sleep 5; s 15kichik; k $K gap "ekranimni ko'r"
k $K ozingni_sozla '{"nima":"ekran","qiymat":"yoq"}'; sleep 2; s 16hayoq; ha; k $K ekranol x
k $K ozingni_sozla '{"nima":"boshqarish","qiymat":"yoq"}'; sleep 2; ha; k $K ozingni_sozla '{"nima":"faqat_ovozim","qiymat":"yoq"}'; k $K ozingni_sozla '{"nima":"fel","qiymat":"shox"}'; k $K ozingni_sozla '{"nima":"ekran","qiymat":"yoq"}'
k $K ilova_och '{"nom":"Settings"}'; sleep 4; k $K ekran_oqi '{}'; k $K ekran_bos '{"matn":"Display"}'; sleep 2; s 17settings
k $K oqi x 3
adb shell am start -n $Y/.MainActivity >/dev/null; sleep 6; k $Y js 'ustozIntro(),document.getElementById("ugo").click(),uOn()'; sleep 2; adb shell input keyevent 3; sleep 3; k $K dars_och '{"bolim":"oyin"}'; sleep 9; s 18dars; k $Y oqi x 4; k $Y js 'document.body.className+" | "+document.body.innerText.slice(0,200)'; k $Y js 'kdYoq(false),document.body.className'; sleep 5; k $Y oqi x 4; s 18darsda; k $Y js 'kdOchir()'; sleep 9; k $Y oqi x 4; s 19darsdan; k $Y js 'home(),document.getElementById("rexo")&&document.getElementById("rexo").innerText'; sleep 1; s 20yodla
k $Y js 'document.getElementById("rexo").click()'; sleep 4; s 21qaytdi; adb shell dumpsys activity activities | grep -m1 topResumed >> $F
adb shell am force-stop $K; adb shell am start -n $K/.MainActivity >/dev/null; sleep 9; s 22qayta
adb shell reboot; adb wait-for-device; sleep 75; adb shell dumpsys activity services $K | grep -m3 ServiceRecord >> $F; s 23yongach
adb logcat -d | grep -iE "Fatal signal|FATAL EXCEPTION|SecurityException|KEI ERR|KEI GL|chromium.*(Error|XATO)" -A4 | grep -iE "zaveron|FATAL|chromium|KEI|Exception" | cut -c1-260 | tail -80 > natija/logcat.txt
cat $F
