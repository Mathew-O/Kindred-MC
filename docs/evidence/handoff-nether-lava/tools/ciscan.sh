#!/bin/bash
S=/tmp/claude-0/s/972100221791/scratchpad; mkdir -p $S/ci; R=repos/Mathew-O/Kindred-MC
W=$(gh api $R/actions/runs/52292040571 -q .workflow_id)
gh api "$R/actions/workflows/$W/runs?status=completed&per_page=30" -q '.workflow_runs[].id' > $S/ci/runs
for r in $(cat $S/ci/runs); do
  gh api "$R/actions/runs/$r/jobs?per_page=50&filter=all" -q '.jobs[]|select(.name|startswith("gametests"))|"\(.id) \(.conclusion) \(.name)"' | while read id c n; do
    [ "$c" = success -o "$c" = failure ] || continue
    gh api $R/actions/jobs/$id/logs > $S/ci/j$id.log 2>/dev/null || continue
    python3 - $S/ci/j$id.log $r "$n" "$c" >> $S/ci/found <<'P'
import sys; sys.path.insert(0,'/tmp/claude-0/s/972100221791/scratchpad')
from twice import plays,C
import re
f=sys.argv[1]; t=open(f,errors='replace').read(); red=set(re.findall(r'- (native\w+gametests\.\w+)',t))
for p in plays(f): print('P',C[p['n']],p['n'],p['rej'],p['near'],p['died'],sys.argv[2],sys.argv[3].replace(' ',''),sep='\t')
for x in red:
    if re.search('armsreach|edgestrike|fighthop|nearfoe|offthedrop|tosslength|lavafooting',x): print('RED',x,sys.argv[2],sep='\t')
P
    rm -f $S/ci/j$id.log
  done
  echo $r >> $S/ci/done
done; echo END >> $S/ci/done
