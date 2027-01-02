S=/tmp/claude-0/s/972100221791/scratchpad
C=NativeSealedPortalGameTests,NativeStrongholdGameTests,NativePortalCampaignGameTests,NativeFortressWalkGameTests,NativeCoopPaceGameTests,NativePortalAboveGameTests,NativeRelocateColumnGameTests,NativeRelocateUpGameTests,NativeWayUpDepthGameTests,NativeTripDownGameTests,NativeCoverClimbGameTests
pa() { grep -a "Portal above (" $S/runs/$1.log | sed 's/.*Portal above (\([A-Za-z]*\)): through \([a-z]*\) at \([0-9]*\).*/\1 \2 \3/'; }
: > $S/g-fix.txt; : > $S/g-main.txt; : > $S/g-q1.txt; : > $S/g-classes.txt
for n in $(seq 1 10); do $S/run1.sh NativePortalAboveGameTests gf$n; pa gf$n >> $S/g-fix.txt; done
for n in $(seq 1 10); do RUNDIR=/home/user/pm $S/runat.sh NativePortalAboveGameTests gm$n; pa gm$n >> $S/g-main.txt; done
for n in $(seq 1 10); do RUNDIR=/home/user/pq $S/runat.sh NativePortalAboveGameTests gq$n; pa gq$n >> $S/g-q1.txt; done
for n in 1 2 3; do $S/run1.sh $C gcb$n; echo "branch $n: $(grep -a -E 'required tests' $S/runs/gcb$n.log | cut -c30-140) markers $(grep -a -c '(F-25c6r)' $S/runs/gcb$n.log)" >> $S/g-classes.txt; done
echo DONE >> $S/g-classes.txt
