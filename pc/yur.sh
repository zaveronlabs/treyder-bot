unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
J=/home/claude/treyder-bot/android/app/src/main/java/uz/zaveron/yodla
[ -n "$1" ] && { mkdir -p /tmp/oy/o; javac -nowarn -d /tmp/oy/o $J/Oyin{Koz,Top,Naqsh,Miya,Taqlid,Kirish,Kishi,Jamoa,Tajriba}.java $(ls $J/Oyin{Yoq}.java 2>/dev/null) /tmp/oy/*.java 2>&1 | grep -v '^Note' ; }
true
