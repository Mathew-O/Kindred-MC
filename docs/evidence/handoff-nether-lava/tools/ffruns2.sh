S=/tmp/claude-0/s/972100221791/scratchpad
C=NativeFoodFloorGameTests,NativePortalCampaignGameTests,NativeStrongholdGameTests,NativeSealedPortalGameTests,NativeCoopPaceGameTests,NativeFollowUpGameTests,NativeBranchMineGameTests,NativeFortressWalkGameTests,NativePortalAboveGameTests
v() { grep -a "Food floor (" $S/runs/$1.log | sed 's/.*Food floor (\([A-Za-z]*\)): /\1 /' ; }
: > $S/fy-fix.txt; : > $S/fy-classes.txt
for n in $(seq 1 20); do $S/run1.sh NativeFoodFloorGameTests yf$n; v yf$n >> $S/fy-fix.txt; done
for n in 1 2 3; do $S/run1.sh $C ycb$n; echo "branch $n: $(grep -a -E 'required tests' $S/runs/ycb$n.log | cut -c30-140) $(grep -a -A4 'required tests failed' $S/runs/ycb$n.log | grep -a '   - ' | cut -c50-160 | tr '\n' ' ') markers $(grep -a -c '(F-25c4ea)' $S/runs/ycb$n.log)" >> $S/fy-classes.txt; done
cd /home/user/Kindred-MC && timeout 1800 ./gradlew --max-workers=2 -q :companion-core:test > $S/runs/coretest2.log 2>&1; echo "core exit $?" >> $S/fy-classes.txt
echo DONE >> $S/fy-classes.txt
