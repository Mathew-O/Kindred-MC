S=/tmp/claude-0/s/972100221791/scratchpad
ok(){ for t in n32e n32em n32tM n32kc n32sp; do grep -q 'DONE\|STOPPED' $S/$t.txt 2>/dev/null || return 1; done; }
until ok || grep -q failed $S/n32e.txt $S/n32sp.txt 2>/dev/null; do sleep 30; done
for t in n32e n32em n32tM n32kc n32sp n32sm; do echo "$t $(grep -c passed $S/$t.txt) $(grep failed $S/$t.txt)"; done
