# usage: hc.sh RUNDIR TAG N
S=/tmp/claude-0/s/972100221791/scratchpad
: > $S/hc-$2.txt
for n in $(seq 1 $3); do RUNDIR=$1 $S/runat.sh NativeHungryCrossingGameTests $2$n; echo "$n: $(grep -a -E 'required tests' $S/runs/$2$n.log | cut -c30-120) $(grep -a -A5 'required tests failed' $S/runs/$2$n.log | grep -a '   - ' | cut -c50-170 | tr '\n' ' ') floor-acts $(grep -a 'Forager food floor' $S/runs/$2$n.log | grep -a -v 'not offered' | wc -l)" >> $S/hc-$2.txt; done
echo DONE >> $S/hc-$2.txt
