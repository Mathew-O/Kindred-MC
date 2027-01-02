S=/tmp/claude-0/s/972100221791/scratchpad
TAG=$1; N=$2
for n in $(seq 1 $N); do RUNDIR=/home/user/pl $S/runat.sh NativeLavaHoldGameTests $TAG$n
  grep -a "Cornered: died\|Pooled: died\|Sideway: died" $S/runs/$TAG$n.log | sed 's/.*(Kindred) //' | cut -c1-90 | sed "s/^/$n /" >> $S/$TAG.txt
  grep -a "required tests failed\|All .* required tests passed" $S/runs/$TAG$n.log | sed "s/.*\]/$n /" >> $S/$TAG.txt
done; echo DONE >> $S/$TAG.txt
