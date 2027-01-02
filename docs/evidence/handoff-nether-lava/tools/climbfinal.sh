S=/tmp/claude-0/s/972100221791/scratchpad
C=NativeSealedPortalGameTests,NativeStrongholdGameTests,NativePortalCampaignGameTests,NativeFortressWalkGameTests,NativeCoopPaceGameTests,NativePortalAboveGameTests,NativeRelocateColumnGameTests,NativeRelocateUpGameTests,NativeWayUpDepthGameTests,NativeTripDownGameTests,NativeCoverClimbGameTests
pa() { grep -a "Portal above (" $S/runs/$1.log | sed 's/.*Portal above (\([A-Za-z]*\)): through \([a-z]*\) at \([0-9]*\).*/\1 \2 \3/'; }
: > $S/f-main.txt; : > $S/f-fix.txt
for n in $(seq 1 10); do RUNDIR=/home/user/pm $S/runat.sh NativePortalAboveGameTests fm$n; pa fm$n >> $S/f-main.txt; done
for n in 1 2 3; do RUNDIR=/home/user/pm $S/runat.sh $C fcm$n; echo "main $n: $(grep -a -E 'required tests' $S/runs/fcm$n.log | cut -c30-140)" >> $S/f-classes.txt; done
for n in $(seq 1 10); do $S/run1.sh NativePortalAboveGameTests ff$n; pa ff$n >> $S/f-fix.txt; done
for n in 1 2 3; do $S/run1.sh $C fcb$n; echo "branch $n: $(grep -a -E 'required tests' $S/runs/fcb$n.log | cut -c30-140) markers $(grep -a -c '(F-25c6r)' $S/runs/fcb$n.log)" >> $S/f-classes.txt; done
echo DONE >> $S/f-classes.txt
