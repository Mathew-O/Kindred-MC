S=/tmp/claude-0/s/972100221791/scratchpad; X=/home/user/pfw/companion-server-adapter/build/gametest-results.xml
for i in $(seq 1 10); do rm -f /home/user/pfw/companion-server-adapter/build/gametest-results.xml
$S/wrun.sh /home/user/pfw NativeBlazeSeekSeenGameTests f190d_${i}_ 1; cp $X $S/runs/f190d_$i.xml; done; echo DONE > $S/f190d.done
