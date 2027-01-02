S=/tmp/claude-0/s/972100221791/scratchpad; I=scene:$(cat $S/zids.txt)
$S/wrun.sh /home/user/pn35m "$I" zgm 5 &
$S/wrun.sh /home/user/pn34p "$I" zgc 5 &
wait
