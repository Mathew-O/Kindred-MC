exec 9>/tmp/claude-0/s/972100221791/scratchpad/slot.lock; flock 9
while [ $(pgrep -fc "^/bin/bash /tmp/claude-0/s/972100221791/scratchpad/runat.sh ") -ge 3 ]; do sleep 2; done
RUNDIR=/home/user/pn34p /tmp/claude-0/s/972100221791/scratchpad/runat.sh adapter:GateClocksTest,KitHoldTest p34c 9>&- & sleep 1; flock -u 9; wait
grep -q "^exit 0" /tmp/claude-0/s/972100221791/scratchpad/runs/p34c.log && /tmp/claude-0/s/972100221791/scratchpad/wrun.sh /home/user/pn34p NativeLavaFirstGameTests,NativeAlightGoesOnGameTests,NativeBridgeGameTests,NativeLavaFootingGameTests,NativeFlameBetweenGameTests p34r 5
