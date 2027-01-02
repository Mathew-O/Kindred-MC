S=/tmp/claude-0/s/972100221791/scratchpad
# mc10.sh RUNDIR TAG N
for n in $(seq 1 $3); do RUNDIR=$1 $S/runat.sh NativeMagmaCubeGameTests $2$n
  grep -a "Magma cube (" $S/runs/$2$n.log | sed 's/.*Magma cube (\([A-Za-z]*\)): /\1 /' | cut -c1-260 | sed "s/^/$n /" >> $S/$2.txt
  grep -a "required tests\|error:" $S/runs/$2$n.log | sed "s/.*(Minecraft) /$n /" >> $S/$2.txt
done; echo DONE >> $S/$2.txt
