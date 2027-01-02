S=/tmp/claude-0/s/972100221791/scratchpad
v() { grep -a "Lava sea heading ([A-Za-z]*): [a-z]" $S/runs/$1.log | grep -v "scene built" | sed 's/.*Lava sea heading (\([A-Za-z]*\)): /\1 /' | cut -c1-140; }
: > $S/sea-four.txt
for n in $(seq 1 20); do $S/run1.sh NativeLavaSeaHeadingGameTests sty$n; v sty$n >> $S/sea-four.txt; echo "markers $(grep -a -c '(F-25c6n5b)' $S/runs/sty$n.log)" >> $S/sea-four.txt; done
echo DONE >> $S/sea-four.txt
