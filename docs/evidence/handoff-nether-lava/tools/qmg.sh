until [ $(pgrep -fc "^/bin/bash /tmp/claude-0/s/972100221791/scratchpad/runat.sh ") -le 2 ]; do sleep 5; done
RUNDIR=/home/user/pn34d /tmp/claude-0/s/972100221791/scratchpad/runat.sh compile mgc
