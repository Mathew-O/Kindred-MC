S=/tmp/claude-0/s/972100221791/scratchpad
: > $S/sealm.txt
for n in 4 5 6 7 8 9; do RUNDIR=/home/user/pm $S/runat.sh NativeSealedPortalGameTests sm$n; echo "main $n: $(grep -a -E 'required tests' $S/runs/sm$n.log | cut -c30-140) $(grep -a -A3 'required tests failed' $S/runs/sm$n.log | grep -a '   - ' | cut -c50-160 | tr '\n' ' ')" >> $S/sealm.txt; done
echo DONE >> $S/sealm.txt
