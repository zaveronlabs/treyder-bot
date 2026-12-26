# asos: 4 klipdan namunalar; taj{v}.txt dan LOO va umumiy
cd /tmp/oy; for v in 1 2 3 4; do cat $(ls taj?.txt | grep -v taj$v.txt) > loo$v.txt; done; cat taj1.txt taj2.txt taj3.txt taj4.txt > asos.txt
