# hamma.sh KLASS chiqish_prefiksi [arg]
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS; cd /tmp/oy; S=/tmp/claude-0/-home-claude/e478fcb6-2786-57b6-963b-75f95f04ce00/scratchpad/spike
for v in 1 2 3 4; do (ffmpeg -v error -i $S/v$v.mp4 -vf fps=30,scale=1280:576:flags=area -f rawvideo -pix_fmt rgb24 - 2>/dev/null | java -cp o uz.zaveron.yodla.$1 $v $3 > $2$v.txt 2>&1) & done; wait
