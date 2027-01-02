S=/tmp/claude-0/s/972100221791/scratchpad
C=NativeFoodFloorGameTests,NativePortalCampaignGameTests,NativeStrongholdGameTests,NativeSealedPortalGameTests,NativeCoopPaceGameTests,NativeFollowUpGameTests,NativeBranchMineGameTests,NativeFortressWalkGameTests,NativePortalAboveGameTests
v() { grep -a "Food floor (" $S/runs/$1.log | sed 's/.*Food floor (\([A-Za-z]*\)): /\1 /' ; }
: > $S/fx-main.txt; : > $S/fx-fix.txt; : > $S/fx-classes.txt
for n in $(seq 1 10); do RUNDIR=/home/user/pm $S/runat.sh NativeFoodFloorGameTests xm$n; v xm$n >> $S/fx-main.txt; done
for n in $(seq 1 20); do $S/run1.sh NativeFoodFloorGameTests xf$n; v xf$n >> $S/fx-fix.txt; done
for n in 1 2 3; do RUNDIR=/home/user/pm $S/runat.sh $C xcm$n; echo "main $n: $(grep -a -E 'required tests' $S/runs/xcm$n.log | cut -c30-140)" >> $S/fx-classes.txt; done
for n in 1 2 3; do $S/run1.sh $C xcb$n; echo "branch $n: $(grep -a -E 'required tests' $S/runs/xcb$n.log | cut -c30-140) markers $(grep -a -c '(F-25c4ea)' $S/runs/xcb$n.log)" >> $S/fx-classes.txt; done
echo DONE >> $S/fx-classes.txt
