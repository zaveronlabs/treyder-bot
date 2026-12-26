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
adb shell pm grant $K android.permission.RECORD_AUDIO; adb shell pm grant $K android.permission.POST_NOTIFICATIONS; adb shell appops set $K SYSTEM_ALERT_WINDOW allow; j "Kei.tanishdi()"
DG='(()=>{const w=document.getElementById("kei").contentWindow,c=w.document.getElementById("c"),g=c.getContext("webgl2")||c.getContext("webgl");const p=new Uint8Array(4*c.width*20);g.readPixels(0,c.height>>1,c.width,20,g.RGBA,g.UNSIGNED_BYTE,p);let n=0;for(let i=3;i<p.length;i+=4)n+=p[i]>0;return [g.isContextLost(),c.width,c.height,w.innerWidth,w.innerHeight,n,document.getElementById("sahna").className].join(" ")})()'; 
for q in 1 2 3 4; do adb shell am force-stop $K; adb shell am start -n $K/.MainActivity >/dev/null; for z in 7 7 7; do sleep $z; s "q$q$((++zz))"; done; k $K js "$DG"; done
s x0; P0=$(adb shell pidof $K); adb root; sleep 3; adb wait-for-device; adb shell ps -A | grep -i sandboxed >> $F
adb shell "ps -A | grep -i sandboxed | awk '{print \$2}' | xargs kill -9"; sleep 3; s x1; sleep 14; s x2; echo "PID $P0 -> $(adb shell pidof $K)" >> $F; k $K js "$DG"
adb shell input keyevent 3; sleep 5; s x3
adb logcat -b events -d | grep -E "am_proc_died|am_kill|am_crash|wm_finish" | grep -iE "zaveron|webview" | cut -c1-200 >> $F
adb logcat -d | grep -iE "lowmemorykiller|WebViewUpdate|webview.*updat" | cut -c1-200 | tail -20 >> $F
adb logcat -d | grep -iE "Fatal signal|FATAL EXCEPTION|SecurityException|KEI ERR|KEI GL|chromium.*(Error|XATO)" -A4 | grep -iE "zaveron|FATAL|chromium|KEI|Exception" | cut -c1-260 | tail -80 > natija/logcat.txt
cat $F
