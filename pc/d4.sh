unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS; cd /tmp/oy
for x in ".06 .033 200 1" ".06 .033 200 .85" ".06 .033 200 1.12" ".12 .04 200 1"; do timeout 110 java -cp o uz.zaveron.yodla.D $x & done; wait
