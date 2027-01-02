#!/bin/bash
S=/tmp/claude-0/s/972100221791/scratchpad
until grep -qs 'DONE\|STOPPED' $S/toa.txt && grep -qs 'DONE\|STOPPED' $S/tom.txt; do sleep 5; done
[ "$(grep -c 'All 5 required tests passed :) exit 0' $S/toa.txt)" = 40 ] || { echo "COUNT NOT FULL, no classes" > $S/chain46.out; exit 1; }
( for i in 1 2 3 4 5 6; do bash $S/wrun.sh /home/user/pn46 $(cat $S/cl46_$i.txt) kG${i}_ 1; done ) &
( sleep 4; for i in 1 2 3 4 5 6; do bash $S/wrun.sh /home/user/pn45b $(cat $S/cl46_$i.txt) kH${i}_ 1; done ) &
wait; echo CLASSES DONE > $S/chain46.out
