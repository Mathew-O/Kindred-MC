#!/bin/bash
# oldserver.sh <worktree> <from> <to> <out> <old|new>: plays NativeNewGroundLookGameTests, once a server; "old" lets the server pass tick 12,500 first.
# Needs a worktree with nothing uncommitted in fabric.mod.json; stops at the first red if STOP is set.
here=$(cd "$(dirname "$0")" && pwd); wt=$1; out=$4; cd "$wt" || exit 1
json=companion-server-adapter/src/gametest/resources/fabric.mod.json; dir=companion-server-adapter/src/gametest/java/dev/kindred/fabric
for i in $(seq "$2" "$3"); do
  [ "$5" = old ] && cp "$here/NativeAgedServerGameTests.java" $dir/
  python3 - $json "$5" <<'P'
import json, sys
j = json.load(open(sys.argv[1])); p = 'dev.kindred.fabric.'
j['entrypoints']['fabric-gametest'] = [p + 'NativeNewGroundLookGameTests'] + ([p + 'NativeAgedServerGameTests'] if sys.argv[2] == 'old' else [])
open(sys.argv[1], 'w').write(json.dumps(j, indent=2) + '\n')
P
  t0=$(date +%s); timeout 1800 ./gradlew -q :companion-server-adapter:runGametest </dev/null > "$out.$i.log" 2>&1; x=$?
  echo "RUN $i $5 exit $x $(( $(date +%s)-t0 )) s; $(grep -a -o 'Old server: tick [0-9]*' "$out.$i.log"); $(grep -a -h -o -E 'New ground look \([^)]*\): [A-Z][A-Za-z ]* after' "$out.$i.log" | sed 's/New ground look (//; s/)://; s/ after//' | tr '\n' ',')" >> "$out.summary"
  git checkout -q -- $json; rm -f $dir/NativeAgedServerGameTests.java
  [ -n "$STOP" ] && [ $x != 0 ] && break
done
