#!/bin/bash
# lrun.sh RUNDIR PREFIX SCENE... ; each scene alone three times, through wrun.sh's slots
S=/tmp/claude-0/s/972100221791/scratchpad; d=$1 p=$2; shift 2; k=a
for s in "$@"; do $S/wrun.sh $d scene:$s ${p}_${k}_ 3; echo "$k $s" >> $S/$p.map; k=$(echo $k | tr a-y b-z); done; echo DONE >> $S/$p.map
