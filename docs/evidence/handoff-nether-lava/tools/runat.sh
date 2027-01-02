#!/bin/bash
# usage: runat.sh CLASS[,CLASS] OUTTAG  -- those gametest classes alone (entrypoints narrowed, restored after)
#        runat.sh scene:NAME OUTTAG     -- one corpus scene alone, as the gate's confirm job does
S=/tmp/claude-0/s/972100221791/scratchpad
cd ${RUNDIR:-/home/user/Kindred-MC}
if [[ $1 == compile ]]; then # in a slot, so that nothing compiles beside three servers
  ./gradlew --max-workers=2 :companion-server-adapter:compileGametestJava :companion-core:testClasses > $S/runs/$2.log 2>&1; echo "exit $?" >> $S/runs/$2.log; exit
fi
if [[ $1 == unit:* ]]; then # unit:CLASS[,CLASS] in companion-core, and the adapter compiled
  timeout 1500 ./gradlew --max-workers=2 :companion-server-adapter:compileGametestJava :companion-core:test $(echo ${1#unit:} | tr ',' '\n' | sed 's/^/--tests *./' | tr '\n' ' ') > $S/runs/$2.log 2>&1; echo "exit $?" >> $S/runs/$2.log; exit
fi
if [[ $1 == adapter:* ]]; then # adapter:CLASS[,CLASS] unit tests in the adapter, and companion-core's planner tests
  timeout 1500 ./gradlew --max-workers=2 :companion-server-adapter:compileGametestJava :companion-core:test --tests '*StrongholdRunPlanner*' :companion-server-adapter:test $(echo ${1#adapter:} | tr ',' '\n' | sed 's/^/--tests *./' | tr '\n' ' ') > $S/runs/$2.log 2>&1; echo "exit $?" >> $S/runs/$2.log; exit
fi
if [[ $1 == scene:* ]]; then
  rm -f companion-server-adapter/build/corpus-results.xml
  KINDRED_CORPUS_ONLY=${1#scene:} timeout 1500 ./gradlew --max-workers=2 :companion-server-adapter:runCorpus > $S/runs/$2.log 2>&1
  echo "exit $?" >> $S/runs/$2.log
  cp companion-server-adapter/build/corpus-results.xml $S/runs/$2.xml
  exit
fi
J=companion-server-adapter/src/gametest/resources/fabric.mod.json
cp $J /tmp/claude-0/s/972100221791/scratchpad/fabric.mod.json.bak.$(basename ${RUNDIR:-main})
python3 - "$J" "$1" <<'PY'
import json,sys
p,c=sys.argv[1],sys.argv[2]
d=json.load(open(p)); d["entrypoints"]["fabric-gametest"]=["dev.kindred.fabric."+x for x in c.split(",")]
json.dump(d,open(p,"w"),indent=2)
PY
timeout 1500 ./gradlew --max-workers=2 :companion-server-adapter:runGametest > /tmp/claude-0/s/972100221791/scratchpad/runs/$2.log 2>&1
echo "exit $?" >> /tmp/claude-0/s/972100221791/scratchpad/runs/$2.log
cp /tmp/claude-0/s/972100221791/scratchpad/fabric.mod.json.bak.$(basename ${RUNDIR:-main}) $J
