S=/tmp/claude-0/s/972100221791/scratchpad
for n in 6 7 8 9 10; do RUNDIR=/home/user/pb $S/runat.sh NativeCubeBlowGameTests cb$n; done; echo DONE > $S/cbm.done
