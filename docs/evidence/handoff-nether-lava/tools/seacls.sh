S=/tmp/claude-0/s/972100221791/scratchpad
C=NativeLavaSeaHeadingGameTests,NativeFortressWalkGameTests,NativeNetherLavaExploreGameTests,NativeBlazeReachGameTests,NativeBlazeSeekSeenGameTests,NativeSealedPortalGameTests,NativeStrongholdGameTests,NativeKnockbackLavaGameTests,NativeBlazeLavaRimGameTests,NativePiglinGoldFirstGameTests
: > $S/sea-cls.txt
for n in 1 2 3; do RUNDIR=/home/user/pm $S/runat.sh $C scm$n; echo "main $n: $(grep -a -E 'required tests' $S/runs/scm$n.log | cut -c30-140) $(grep -a -A6 'required tests failed' $S/runs/scm$n.log | grep -a '   - ' | cut -c50-170 | tr '\n' ' ')" >> $S/sea-cls.txt; done
for n in 1 2 3; do $S/run1.sh $C scb$n; echo "branch $n: $(grep -a -E 'required tests' $S/runs/scb$n.log | cut -c30-140) $(grep -a -A6 'required tests failed' $S/runs/scb$n.log | grep -a '   - ' | cut -c50-170 | tr '\n' ' ') markers $(grep -a -c '(F-25c6n5b)' $S/runs/scb$n.log)" >> $S/sea-cls.txt; done
echo DONE >> $S/sea-cls.txt
