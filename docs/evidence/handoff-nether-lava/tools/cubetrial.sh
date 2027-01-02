#!/bin/bash
# cubetrial.sh RUNDIR TAG FROM TO : play n of the trial on a server of its own, log TAG_n1
S=/tmp/claude-0/s/972100221791/scratchpad; L=(x a b c d e f g h)
for n in $(seq $3 $4); do KINDRED_PLAY=$n bash $S/wrun.sh $1 NativeCubeKeepAwayTrialGameTests $2${L[$n]} 1; done; echo DONE >> $S/$2_done_$3.txt
