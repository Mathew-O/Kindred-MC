S=/tmp/claude-0/s/972100221791/scratchpad
while pgrep -f "climbfinal.sh|q1runs.sh" >/dev/null; do sleep 30; done
pa() { grep -a "Portal above (" $S/runs/$1.log | sed 's/.*Portal above (\([A-Za-z]*\)): through \([a-z]*\) at \([0-9]*\).*/\1 \2 \3/'; }
: > $S/f-mainx.txt
for n in $(seq 1 10); do RUNDIR=/home/user/pm $S/runat.sh NativePortalAboveGameTests fx$n; pa fx$n >> $S/f-mainx.txt; done
echo DONE >> $S/f-mainx.txt
