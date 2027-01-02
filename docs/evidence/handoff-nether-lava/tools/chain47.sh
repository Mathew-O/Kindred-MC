#!/bin/bash
S=/tmp/claude-0/s/972100221791/scratchpad; C=NativeFarmGameTests,NativeGatherGameTests,NativePortalWalkInGameTests
( until grep -qs 'DONE\|STOPPED' $S/l272w.txt; do sleep 5; done; bash $S/wrun.sh /home/user/pn46 $C kI 10 ) &
( until grep -qs 'DONE\|STOPPED' $S/l272u.txt; do sleep 5; done; cd /home/user/pn45b && git checkout -q -- companion-server-adapter/src/main/java/dev/kindred/fabric/NativeGoToSkill.java companion-server-adapter/src/gametest/java/dev/kindred/fabric/NativeLavaSideWalkGameTests.java && bash $S/wrun.sh /home/user/pn45b $C kJ 10 ) &
wait; until grep -qs DONE $S/l272a.txt; do sleep 5; done; echo ALL DONE > $S/chain47.out
