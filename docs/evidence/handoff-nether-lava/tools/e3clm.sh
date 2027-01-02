#!/bin/bash
until grep -q DONE /tmp/claude-0/s/972100221791/scratchpad/e3m.txt 2>/dev/null; do sleep 10; done
/tmp/claude-0/s/972100221791/scratchpad/wrun.sh /home/user/pmx $(cat /tmp/claude-0/s/972100221791/scratchpad/e3_cl) e3km 3
