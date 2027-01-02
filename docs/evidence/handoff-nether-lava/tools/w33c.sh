S=/tmp/claude-0/s/972100221791/scratchpad
until grep -q "DONE\|STOPPED\|failed" $S/n33c.txt 2>/dev/null; do sleep 20; done; echo "n33c p=$(grep -c passed $S/n33c.txt) $(grep failed $S/n33c.txt); main p=$(grep -c passed $S/n33cm.txt) f=$(grep -c failed $S/n33cm.txt)"
