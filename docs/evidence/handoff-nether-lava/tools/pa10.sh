S=/tmp/claude-0/s/972100221791/scratchpad
for n in $(seq 1 10); do $S/run1.sh NativePortalAboveGameTests pac$n; grep -a "Portal above (" $S/runs/pac$n.log | sed 's/.*Portal above (\([A-Za-z]*\)): through \([a-z]*\) at \([0-9]*\).*/\1 \2 \3/' >> $S/pa-climb.txt; done
