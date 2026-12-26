# v.sh klip t0 t1 qadam chiqish
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS; S=/tmp/claude-0/-home-claude/e478fcb6-2786-57b6-963b-75f95f04ce00/scratchpad/spike
s=$(python3 -c "print(max(0,$2-1.5))"); ffmpeg -v error -ss $s -i $S/v$1.mp4 -vf fps=30,scale=1280:576:flags=area -f rawvideo -pix_fmt rgb24 - 2>/dev/null | java -cp /tmp/oy/o uz.zaveron.yodla.V $1 $2 $3 $4 $5
