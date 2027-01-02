S=/tmp/claude-0/s/972100221791/scratchpad
for n in $(seq 1 $3); do RUNDIR=$1 $S/runat.sh NativeMagmaCubeGameTests $2$n
  grep -a "Magma cube (" $S/runs/$2$n.log | sed 's/.*(Kindred) //' | cut -c1-120 | sed "s/^/$n /" >> $S/$2.txt
done; echo DONE >> $S/$2.txt
