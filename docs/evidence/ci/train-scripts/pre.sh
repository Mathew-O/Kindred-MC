# pre.sh: every check before a train's push, run in its worktree
S=/tmp/claude-0/s/969527828572/scratchpad
for c in tracker manifest entrypoints reach-check; do python3 tools/support-batch-01/support.py $c >/dev/null 2>$S/pre.err; echo -n "$c $? "; [ -s $S/pre.err ] && head -2 $S/pre.err; done
git diff --name-only --diff-filter=AM origin/main HEAD -- '*.md' | xargs python3 tools/support-batch-01/support.py links >/dev/null; echo "links $?"
for d in tools/support-batch-01 tools/corpus tools/eval tools/stuck; do [ -d $d ] && echo "$d $(python3 -m unittest discover -s $d 2>&1 | tail -1)"; done
echo rowreg; python3 $S/rowreg.py origin/main HEAD | tail -5
echo "models: $(git diff origin/main HEAD | grep '^+' | grep -inE "${MODEL_NAMES:?}" | head -5)"; echo "models in messages: $(git log origin/main..HEAD --format=%B | grep -inE "${MODEL_NAMES:?}" | sort -u | head -5)"
echo "markers: $(git grep -nE '^(<<<<<<<|>>>>>>>)' | head -3)"; echo "logs: $(git diff --name-only origin/main HEAD | grep -E '\.log$')"
echo shrunk; git diff --numstat origin/main HEAD -- docs/evidence | awk '$2>$1'
bash $S/idscan.sh $(pwd) 2>&1 | tail -30
python3 -c "
import json;d=json.load(open('companion-server-adapter/src/gametest/resources/fabric.mod.json'))['entrypoints']['fabric-gametest'];print(len(d),'gametest classes',len(set(d)),'distinct')"
nice ./gradlew -q --offline --no-daemon --max-workers=1 compileJava compileTestJava :companion-server-adapter:compileGametestJava > $S/pre-c.txt 2>&1; echo compile $?; grep 'error:' $S/pre-c.txt | head -3
