# to'liq javac tekshiruvi: bash /tmp/stub/c.sh [qo'shimcha java...]
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
J=/home/claude/treyder-bot/android/app/src/main/java/uz/zaveron/yodla
CP=/tmp/jar/android-all-14-robolectric-10818077.jar:/tmp/jar/ort.jar:/tmp/jar/okhttp-4.12.0.jar:/tmp/jar/okio.jar:/tmp/jar/ks.jar:/tmp/jar/kc.jar
javac -nowarn -d /tmp/stubo -cp $CP $(find /tmp/stub -name '*.java') $J/*.java "$@" 2>&1 | grep -v "^Note\|^warning\|warning:" | head -40; echo tekshirildi
