S=/tmp/claude-0/s/972100221791/scratchpad
v() { grep -a "Lava sea heading ([A-Za-z]*): [a-z]" $S/runs/$1.log | grep -v "scene built" | sed 's/.*Lava sea heading (\([A-Za-z]*\)): /\1 /' | cut -c1-120; }
: > $S/sea-main.txt; : > $S/sea-one.txt
for n in $(seq 1 10); do RUNDIR=/home/user/pm $S/runat.sh NativeLavaSeaHeadingGameTests sem$n; v sem$n >> $S/sea-main.txt; done
for n in $(seq 1 10); do $S/run1.sh NativeLavaSeaHeadingGameTests seo$n; v seo$n >> $S/sea-one.txt; done
echo DONE >> $S/sea-one.txt
