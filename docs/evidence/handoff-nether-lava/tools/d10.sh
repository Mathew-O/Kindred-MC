S=/tmp/claude-0/s/972100221791/scratchpad
: > $S/d-main.txt
for n in $(seq 3 11); do $S/run1.sh NativeNetherLavaExploreGameTests d$n; grep -a "Nether lava explore (Lavadelta): [0-9]* ticks" $S/runs/d$n.log | sed 's/.*Lavadelta): //' | cut -c1-120 >> $S/d-main.txt; echo "hazard $(grep -a -c 'Lavadelta hazard spell' $S/runs/d$n.log) inlava-lines $(grep -a -c 'Lavadelta.*floor lava' $S/runs/d$n.log)" >> $S/d-main.txt; done
echo DONE >> $S/d-main.txt
