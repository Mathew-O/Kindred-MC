#!/bin/bash
until grep -q DONE /tmp/claude-0/s/972100221791/scratchpad/e3ca.txt 2>/dev/null; do sleep 10; done
/tmp/claude-0/s/972100221791/scratchpad/wrun.sh /home/user/pe3 $(cat /tmp/claude-0/s/972100221791/scratchpad/e3_cl) e3k 3
