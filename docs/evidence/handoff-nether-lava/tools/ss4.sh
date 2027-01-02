S=/tmp/claude-0/s/972100221791/scratchpad
until { grep -q DONE $S/ss4a.txt && grep -q DONE $S/ss4b.txt && grep -q DONE $S/ss4m.txt; } 2>/dev/null || grep -qa 'fail\|exit [1-9]' $S/ss4a.txt $S/ss4b.txt 2>/dev/null; do sleep 15; done
grep -c 'All 3' $S/ss4a.txt $S/ss4b.txt; grep -h 'fail\|exit [1-9]' $S/ss4a.txt $S/ss4b.txt
for g in 'ss4[ab]' ss4m; do echo "== $g"; grep -ah 'Soul-stand fixture' $S/runs/$g[0-9]*.log | sed 's/.*fixture: //' | awk -F'[:;]' '{print $1": "$2";"$4}' | sort | uniq -c | sort -k2 | head -70; done
