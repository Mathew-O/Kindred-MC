S=/tmp/claude-0/s/972100221791/scratchpad
ok(){ for t in n32sp n32sm n32kc n32km; do grep -q 'DONE\|STOPPED' $S/$t.txt 2>/dev/null || return 1; done; }
until ok; do sleep 30; done
for t in n32sp n32sm n32kc n32km; do echo "$t $(grep -c passed $S/$t.txt) $(grep failed $S/$t.txt|tr '\n' ';')"; done
