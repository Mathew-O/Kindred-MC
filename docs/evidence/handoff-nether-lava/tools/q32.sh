#!/bin/bash
# n32's queue, after the first three counts: each line waits for its own directory to be free
S=/tmp/claude-0/s/972100221791/scratchpad
E=NativeEdgeFightGameTests,NativeEdgeFightAirborneGameTests,NativeEdgeFightControlGameTests,NativeEdgeStrikeGameTests
w(){ until grep -q 'DONE\|STOPPED' $S/$1.txt 2>/dev/null; do sleep 10; done; }
( w n32m; $S/wrun.sh /home/user/pn32m NativeTossLengthGameTests n32tm 20; $S/wrun.sh /home/user/pn32m $E n32em 40 ) &
( w n32t4; $S/wrun.sh /home/user/pn32b $E n32e 40 ) &
wait
