#!/bin/bash
S=/tmp/claude-0/s/972100221791/scratchpad
w(){ until grep -q 'DONE\|STOPPED' $S/$1.txt 2>/dev/null; do sleep 10; done; }
( w n32cc; $S/wrun.sh /home/user/pn32 NativeMagmaCubeGameTests n32sp 100 ) &
( w n32tM; $S/wrun.sh /home/user/pn32m NativeMagmaCubeGameTests n32sm 100 ) &
wait
