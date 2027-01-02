#!/bin/bash
S=/tmp/claude-0/s/972100221791/scratchpad; L=(x a b c d e f g h i j)
for n in $(seq 1 10); do KINDRED_PLAY=$n bash $S/wrun.sh /home/user/pk3m NativeCubeFirstSightAgainGameTests $1${L[$n]} 1; done; echo DONE > $S/$1_done.txt
