cd /tmp/claude-0/s/532408999086/scratchpad
for w in nw g4m; do bash tools/gt.sh $PWD/$w n50t3$w RepTmpGameTests > n50t3$w.sum 2>&1; done
