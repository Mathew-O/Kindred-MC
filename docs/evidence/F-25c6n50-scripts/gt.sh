# bash tools/gt.sh WORKTREE OUT CLASS...   runs only those GameTest classes in WORKTREE; its mod json is put back after.
w=$1; o=$2; shift 2; cd $w; J=companion-server-adapter/src/gametest/resources/fabric.mod.json; cp $J ../$o.json
python3 - $J "$@" <<'P'
import json,sys
p=sys.argv[1]; d=json.load(open(p)); d['entrypoints']['fabric-gametest']=['dev.kindred.fabric.'+c for c in sys.argv[2:]]; json.dump(d,open(p,'w'),indent=2)
P
./gradlew :companion-server-adapter:runGametest > ../$o.log 2>&1; echo "exit $?"; cp ../$o.json $J
grep -a "required tests\|passed!\|Way back fixture\|Night climb fixture\|Night mobs report\|F-25c6k16\|failed\!" ../$o.log | sed -E 's/^\[[0-9:]*\] \[[^]]*\] //' | cut -c1-420
