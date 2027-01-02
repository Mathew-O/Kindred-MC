S=/tmp/claude-0/s/972100221791/scratchpad
for n in 1 2 3 4 5; do
 RUNDIR=$1 $S/runat.sh NativeObsidianSiteSeenGameTests $2$n
 echo "$n $(grep -a 'required tests' $S/runs/$2$n.log | sed 's/.*(Minecraft) //') $(grep -a 'exit' $S/runs/$2$n.log)" >> $S/$2.txt
done; echo DONE >> $S/$2.txt
