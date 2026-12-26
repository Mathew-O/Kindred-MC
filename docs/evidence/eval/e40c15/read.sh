#!/usr/bin/env bash
# Every mark and reported count of e40c15's card from one batch, in one go. read.sh RUN OUT
# RUN: a folder with one folder a seed: console.txt, eval-result.json, run.json, replays/. OUT: a new folder for the tables. Run from a checkout of main.
# Read nothing before all ten seeds are in RUN: it stops if one is missing or was cut short.
set -eu
run=$(cd "$1" && pwd) out=$2 here=$(cd "$(dirname "$0")" && pwd) seeds=101,202,20261030,303,31102026,404,505,606,707,8675309
root=$(git -C "$here" rev-parse --show-toplevel)
[ -e "$out" ] && { echo "$out is there already"; exit 1; }
for s in ${seeds//,/ }; do
  python3 -I -c "import json,sys; r=json.load(open(sys.argv[1])); sys.exit(not (r['complete'] and r['ticksRun'] == 288000))" "$run/$s/eval-result.json" || { echo "seed $s is missing or not whole: nothing read"; exit 1; }
done
mkdir -p "$out/con" "$out/gz"
out=$(cd "$out" && pwd)
for s in ${seeds//,/ }; do
  ln -s "$run/$s/console.txt" "$out/con/batch-$s-console.txt"
  gzip -c "$run/$s/console.txt" > "$out/gz/batch-$s-console.txt.gz"
done
python3 "$here/causes.py" "$run" "$seeds" -v > "$out/causes.txt" &                                        # stuck by cause
python3 "$here/counts.py" "$run" "$seeds" > "$out/counts.txt" &                                          # the two rules, the exit table and all other rows
python3 "$root/tools/eval/water_minutes.py" "$out/gz" > "$out/water.txt" &                                # STRONGHOLD's: the stays are read by hand
python3 -I "$root/tools/corpus/food_share.py" --floor "$out"/gz/*.gz > "$out/food-share.txt" &              # with --floor, as every mark was set
python3 "$here/lookcut.py" "$run" "$seeds" > "$out/looks-cut.txt" &
python3 "$root/docs/evidence/eval/e40c13-2fc0e75/prepare_recent.py" "$seeds" "$run" > "$out/prepare-recent.txt" &
# The four columns the 24 minutes a game are judged on (the lead): official, missed, circles (F-25c4fm), and held in one place with the stuck clock not running (#1020);
# and COMMS's two night figures. Both need their scripts: on main, or by KINDRED_EVAL_TOOLS and KINDRED_WAITS (after-train/page.py says how).
python3 "$here/../after-train/page.py" "$run" e40c15 > "$out/page.txt" &
# LOOPS's, from #993: only where the checkout has it. It says itself whether the lead's mark is met.
low="$root/tools/eval/low_nether.py"
[ -e "$low" ] && { python3 "$low" "$run"/* > "$out/low-nether.txt" & }
(cd "$root/docs/evidence/eval/e40c14-7e487ea/visits-and-deaths" && python3 - "$out" > "$out/food-trips.txt" <<'P'
import glob, sys
from ey import errands
rows = [o for f in sorted(glob.glob(sys.argv[1] + '/con/*')) for o in errands(f)]
rows = [o for o in rows if not (o['since'] is not None and o['since'] <= 60) and o['t1'] - o['t0'] > 20]
dead = sum(o['end'] == 'died' for o in rows)
print('deaths on "hurt and out of food", per errand (CENSUS 2, ey.py): %d of %d, %.1f%%' % (dead, len(rows), 100 * dead / max(1, len(rows))))
P
) &
fail=0
for job in $(jobs -p); do wait "$job" || fail=1; done
rm -r "$out/con" "$out/gz"
head -17 "$out/page.txt"
! grep -q "fourth column is missing\|not read" "$out/page.txt" || { echo "the fourth column or the night figures are missing: the bar can not be judged"; fail=1; }
head -16 "$out/causes.txt"
grep -A1 '^## ' "$out/counts.txt" | grep -v '^--' | cut -c1-300
tail -n 1 "$out/food-share.txt"; tail -n 1 "$out/looks-cut.txt"; grep 'an hour' "$out/prepare-recent.txt"; cat "$out/food-trips.txt"; head -3 "$out/water.txt"
[ -e "$out/low-nether.txt" ] && cat "$out/low-nether.txt" || echo "low_nether.py is not in this checkout (#993): that row is not read"
[ $fail = 0 ] || { echo "a script failed: a table above is missing or cut"; exit 1; }
