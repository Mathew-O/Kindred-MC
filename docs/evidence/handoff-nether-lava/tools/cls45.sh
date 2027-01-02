S=/tmp/claude-0/s/972100221791/scratchpad
for i in 1 2 3 4; do bash $S/wrun.sh $1 $(cat $S/cl45_$i.txt) $2$i 1; done
