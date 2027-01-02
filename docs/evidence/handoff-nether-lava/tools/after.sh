S=/tmp/claude-0/s/972100221791/scratchpad
while pgrep -f gen4.py >/dev/null; do sleep 5; done; cat $S/gen/gen4.log; cd $S/gf; python3 toes2.py
