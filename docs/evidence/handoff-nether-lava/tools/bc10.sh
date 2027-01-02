S=/tmp/claude-0/s/972100221791/scratchpad
for n in $(seq 1 $3); do RUNDIR=$1 $S/runat.sh NativeBlowCarryGameTests $2$n
  grep -a "Blow carry:" $S/runs/$2$n.log | sed 's/.*Blow carry: //' | cut -c1-200 | sed "s/^/$n /" >> $S/$2.txt
  grep -a "required tests\|error:" $S/runs/$2$n.log | sed "s/.*(Minecraft) /$n /" >> $S/$2.txt
done; echo DONE >> $S/$2.txt
