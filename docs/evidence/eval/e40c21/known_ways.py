"""F-25c6k50's mark: known_ways.py RUN OFTEN.txt      OFTEN is what f25c6k50/often.py prints for the same run
An errand: from the rule's first "takes the way" since the player last went through or died, or from the first dig down of often.py's list where its own
way is 64 or less off, whichever is first, to its step through the portal from the Overworld. One a death or the game's end cut off has no end."""
import bisect, collections, re, statistics, sys
from pathlib import Path
run, often = sys.argv[1:3]
TICK = re.compile(r"asked again at tick (\d+)|\(tick (\d+)[,)]")
digs = collections.defaultdict(list)
for l in open(often):
    m = re.search(r"(\d+) (Kindred|Sol|Echo) (\d+) at .*own way (\d+) off", l)
    if m and int(m[4]) <= 64:
        digs[m[1], m[2]].append(int(m[3]))
rows, ends, takes, dead = [], collections.Counter(), 0, []
for path in sorted(Path(run).glob("*/console.txt")):
    seed, t, ev = path.parent.name, 0, collections.defaultdict(list)
    for x in open(path, errors="replace"):
        m = TICK.search(x)
        if m:
            t = max(t, int(m[1] or m[2]))
        m = re.search(r"F-25c6k50: (\w+) at .*? takes the way", x)
        if m:
            ev[m[1]].append((t, "take")); takes += 1
        m = re.search(r"F-25c6k50: (\w+) at .*?: its own way to its portal ends, (.*?) \(tick", x)
        if m:
            ends[re.sub(r" at -?\d.*", "", re.sub(r"-?\d+, -?\d+, -?\d+", "#", m[2])).split(",")[0]] += 1
        m = re.search(r"\]: (\w+) steps through the portal from overworld", x)
        if m:
            ev[m[1]].append((t, "through"))
        m = re.search(r"\]: (\w+) died at", x)
        if m:
            ev[m[1]].append((t, "died"))
    for p in ("Kindred", "Sol", "Echo"):
        all_ = sorted(ev[p] + [(d, "dig") for d in digs[seed, p]]); start = how = None
        for u, k in all_ + [(288000, "the game's end")]:
            if k in ("take", "dig"):
                if start is None:
                    start, how = u, k
            elif start is not None:
                rows.append((seed, p, start, how, k, u - start))
                if k == "died" and u - start <= 1200:
                    dead.append((seed, p, start, u - start))
                start = None
for r in rows:
    print("  ", *r)
v = [r[5] if r[4] == "through" else 10 ** 9 for r in rows]; w = [x for x in v if x < 10 ** 9]
print(len(rows), "errands,", len(w), "through; median with those not through as never", statistics.median(v), "; of those through", statistics.median(w))
print(takes, "times a way was taken; ended:", dict(ends)); print("dead within 1,200 of setting out:", dead)
