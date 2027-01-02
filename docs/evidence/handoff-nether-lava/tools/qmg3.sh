exec 9>/tmp/claude-0/s/972100221791/scratchpad/slot.lock; flock 9
while [ $(pgrep -fc "^/bin/bash /tmp/claude-0/s/972100221791/scratchpad/runat.sh ") -ge 3 ]; do sleep 2; done
RUNDIR=/home/user/pn34d /tmp/claude-0/s/972100221791/scratchpad/runat.sh compile mgc2 9>&- & sleep 1; flock -u 9; wait
grep -q "^exit 0" /tmp/claude-0/s/972100221791/scratchpad/runs/mgc2.log && /tmp/claude-0/s/972100221791/scratchpad/wrun.sh /home/user/pn34d NativeLavaFirstGameTests,NativeAlightGoesOnGameTests,NativeBridgeGameTests n34mh 3
