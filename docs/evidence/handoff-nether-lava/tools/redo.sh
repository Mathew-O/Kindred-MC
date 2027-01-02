#!/bin/bash
until grep -q DONE /tmp/claude-0/s/972100221791/scratchpad/ea1g3r.txt 2>/dev/null; do sleep 10; done
/tmp/claude-0/s/972100221791/scratchpad/wrun.sh /home/user/pt $(cat /tmp/claude-0/s/972100221791/scratchpad/ea1_fsw1) ea1g1r 1; /tmp/claude-0/s/972100221791/scratchpad/wrun.sh /home/user/pt $(cat /tmp/claude-0/s/972100221791/scratchpad/ea1_fsw4) ea1g4r 1
