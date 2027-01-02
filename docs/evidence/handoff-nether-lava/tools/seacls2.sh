S=/tmp/claude-0/s/972100221791/scratchpad
C=NativeLavaSeaHeadingGameTests,NativeFortressWalkGameTests,NativeNetherLavaExploreGameTests,NativeBlazeReachGameTests,NativeBlazeSeekSeenGameTests,NativeSealedPortalGameTests,NativeStrongholdGameTests,NativeKnockbackLavaGameTests,NativeBlazeLavaRimGameTests,NativePiglinGoldFirstGameTests
$S/sea20.sh
for n in 1 2 3; do $S/run1.sh $C scc$n; echo "branch f06a6002 $n: $(grep -a -E 'required tests' $S/runs/scc$n.log | cut -c30-140) $(grep -a -A6 'required tests failed' $S/runs/scc$n.log | grep -a '   - ' | cut -c50-170 | tr '\n' ' ') markers $(grep -a -c '(F-25c6n5b)' $S/runs/scc$n.log)" >> $S/sea-cls.txt; done
echo DONE2 >> $S/sea-cls.txt
