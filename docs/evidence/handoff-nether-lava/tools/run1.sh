#!/bin/bash
# usage: run1.sh CLASS OUTTAG  -- runs one gametest class alone (entrypoints narrowed, restored after)
cd /home/user/Kindred-MC
J=companion-server-adapter/src/gametest/resources/fabric.mod.json
cp $J /tmp/claude-0/s/972100221791/scratchpad/fabric.mod.json.bak
python3 - "$J" "$1" <<'PY'
import json,sys
p,c=sys.argv[1],sys.argv[2]
d=json.load(open(p)); d["entrypoints"]["fabric-gametest"]=["dev.kindred.fabric."+x for x in c.split(",")]
json.dump(d,open(p,"w"),indent=2)
PY
timeout 1500 ./gradlew --max-workers=2 :companion-server-adapter:runGametest > /tmp/claude-0/s/972100221791/scratchpad/runs/$2.log 2>&1
echo "exit $?" >> /tmp/claude-0/s/972100221791/scratchpad/runs/$2.log
cp /tmp/claude-0/s/972100221791/scratchpad/fabric.mod.json.bak $J
