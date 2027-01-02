#!/bin/bash
until grep -q DONE /tmp/claude-0/s/972100221791/scratchpad/c214ca.txt && grep -q DONE /tmp/claude-0/s/972100221791/scratchpad/c214cb.txt && grep -q DONE /tmp/claude-0/s/972100221791/scratchpad/c214mm.txt; do sleep 10; done
/tmp/claude-0/s/972100221791/scratchpad/wrun.sh /home/user/pc214 $(cat /tmp/claude-0/s/972100221791/scratchpad/c214_cl0) c214k0 3 & /tmp/claude-0/s/972100221791/scratchpad/wrun.sh /home/user/pc214b $(cat /tmp/claude-0/s/972100221791/scratchpad/c214_cl1) c214k1 3 & wait
/tmp/claude-0/s/972100221791/scratchpad/wrun.sh /home/user/pc214 $(cat /tmp/claude-0/s/972100221791/scratchpad/c214_cl2) c214k2 3 & /tmp/claude-0/s/972100221791/scratchpad/wrun.sh /home/user/pc214b $(cat /tmp/claude-0/s/972100221791/scratchpad/c214_cl3) c214k3 3 & wait
