S=/tmp/claude-0/s/972100221791/scratchpad
# a2x.sh RUNDIR TAG N
for n in $(seq 1 $3); do RUNDIR=$1 $S/runat.sh NativeCubeRimGameTests,NativeMagmaCubeGameTests $2$n
  grep -a "Cube rim (\|Magma cube (" $S/runs/$2$n.log | sed 's/.*(Kindred) //' | cut -c1-260 | sed "s/^/$n /" >> $S/$2.txt
  grep -a "required tests\|error:" $S/runs/$2$n.log | head -2 | sed "s/.*(Minecraft) /$n /" >> $S/$2.txt
done; echo DONE >> $S/$2.txt
