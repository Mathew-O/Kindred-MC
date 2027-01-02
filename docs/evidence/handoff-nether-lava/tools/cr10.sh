S=/tmp/claude-0/s/972100221791/scratchpad
for n in $(seq 1 $3); do RUNDIR=$1 $S/runat.sh NativeCubeRimGameTests $2$n
  grep -a "Cube rim (" $S/runs/$2$n.log | sed 's/.*Cube rim (//' | cut -c1-700 | sed "s/^/$n /" >> $S/$2.txt
  grep -a "required tests\|error:\|FAILED" $S/runs/$2$n.log | head -3 | sed "s/.*(Minecraft) /$n /" >> $S/$2.txt
done; echo DONE >> $S/$2.txt
