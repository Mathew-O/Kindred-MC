exec 9>/tmp/claude-0/s/972100221791/scratchpad/slot.lock; flock 9
while [ $(pgrep -fc "^/bin/bash /tmp/claude-0/s/972100221791/scratchpad/runat.sh ") -ge 3 ]; do sleep 2; done
RUNDIR=/home/user/pw202 /tmp/claude-0/s/972100221791/scratchpad/runat.sh scene:e40c12-6927f5d-202-kindred-265419 w202a 9>&- &
sleep 1; flock -u 9; wait
