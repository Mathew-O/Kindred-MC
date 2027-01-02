S=/tmp/claude-0/s/972100221791/scratchpad
C=NativeSealedPortalGameTests,NativeStrongholdGameTests,NativePortalCampaignGameTests,NativeFortressWalkGameTests,NativeCoopPaceGameTests,NativeNetherLavaExploreGameTests,NativeBlazeReachGameTests,NativeFollowUpGameTests
for n in 1 2 3; do $S/run1.sh $C r1b$n; echo "branch $n: $(grep -a -E 'required tests' $S/runs/r1b$n.log | cut -c30-120) markers $(grep -a -c '(F-25c6r1)' $S/runs/r1b$n.log)"; done
for n in 1 2 3; do RUNDIR=/home/user/pm $S/runat.sh $C r1m$n; echo "main $n: $(grep -a -E 'required tests' $S/runs/r1m$n.log | cut -c30-120)"; done
