#!/bin/bash
until grep -q DONE /tmp/claude-0/s/972100221791/scratchpad/e3cb.txt 2>/dev/null; do sleep 5; done
/tmp/claude-0/s/972100221791/scratchpad/wrun.sh /home/user/pe3b $(cat /tmp/claude-0/s/972100221791/scratchpad/e3_cl) e3ky 1
