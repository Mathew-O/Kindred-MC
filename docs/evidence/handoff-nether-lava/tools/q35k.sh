/tmp/claude-0/s/972100221791/scratchpad/wrun.sh /home/user/pn35m scene:e40c12-6927f5d-202-kindred-265419 n35Sm 20
n=$(python3 /tmp/claude-0/s/972100221791/scratchpad/r202.py /tmp/claude-0/s/972100221791/scratchpad/runs/n35Sm*.log | grep -oE 'at the fall [0-9]+' | grep -oE '[0-9]+')
[ "$n" -ge 8 ] || { echo "MAIN $n AT THE FALL, UNDER 8: STOPPED" > /tmp/claude-0/s/972100221791/scratchpad/n35stop.txt; exit 1; }
/tmp/claude-0/s/972100221791/scratchpad/wrun.sh /home/user/pn35 scene:e40c12-6927f5d-202-kindred-265419 n35S 40
/tmp/claude-0/s/972100221791/scratchpad/wrun.sh /home/user/pn35 NativeLavaSideWalkGameTests n35G 40
