#!/bin/bash
# classes x3 on the merged head (main 4e1099641, train 76, in), in /home/user/pea
for i in 5 0 1 2 3 4; do /tmp/claude-0/s/972100221791/scratchpad/wrun.sh /home/user/pea $(cat /tmp/claude-0/s/972100221791/scratchpad/ea1_fsw$i) ea1g$i 3; done; echo DONE > /tmp/claude-0/s/972100221791/scratchpad/ea1_final2.done
