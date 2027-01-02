#!/bin/bash
until grep -q DONE /tmp/claude-0/s/972100221791/scratchpad/n27xb.txt 2>/dev/null; do sleep 10; done
/tmp/claude-0/s/972100221791/scratchpad/wrun.sh /home/user/p27 $(cat /tmp/claude-0/s/972100221791/scratchpad/n27_a) n27xar 1
