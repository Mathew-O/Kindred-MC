"""Minutes by a lit portal it knows and not through (F-25c6k45's mark): by_its_portal.py RUN ... [-v]      a RUN holds SEED/console.txt

A player on the step into the Nether ("End: Nether") stands within four blocks of a lit portal it knows and isn't through, whatever the step.
Left out: holds for food, night and bed, gold, and mobs or wounds, by the goal line's own words.
A place is told by goal lines only, so a goal's time counts where that goal began. A portal is known from the first line that names it for
that player, from the chat that tells all three, and from the place where it went through; the lines don't say that it is still lit."""
import collections, math, re, sys
from pathlib import Path

NEAR = 4
XYZ = r"(-?\d+), (-?\d+), (-?\d+)"
OUT = re.compile(r"food|animal|fish|hunt|\beat|cook|meal|chicken|shelter|daylight|sleep|\bbed\b|night|gold|fight|back off|cover|outmatched|hole up|heal|\brest\b|run from|blaze", re.I)
WHO = ("Kindred", "Sol", "Echo")


def read(path):
    known = {p: set() for p in WHO}; cur = {}; at = {}; t = 0; spent = collections.Counter(); steps = collections.Counter(); told = collections.Counter()

    def close(p, now):
        if p not in cur:
            return
        then, pos, goal = cur.pop(p)
        if goal.startswith("End: Nether:") and not OUT.search(goal) and any(math.dist(pos, k) <= NEAR for k in known[p]):
            spent[p] += now - then
            steps[p, re.sub(r"-?\d+", "N", re.sub(r"\(tried.*?\)", "", goal[13:])).strip()[:70]] += now - then

    for line in open(path, errors="replace"):
        m = re.search(r"asked again at tick (\d+)", line)
        if m:
            t = max(t, int(m[1]))
        m = re.search(r"<(\w+)> i built and lit a nether portal! \(near %s\)" % XYZ, line)
        if m:
            for p in WHO:
                known[p].add(tuple(map(int, m.group(2, 3, 4))))
        m = re.search(r"\]: (?:F-\w+: )?(Kindred|Sol|Echo) (.*)", line)
        if not m:
            continue
        p, rest = m[1], m[2]
        g = re.match(r"goal at (-?\d+) (-?\d+) (-?\d+): (.*)", rest)
        if g:
            close(p, t)
            at[p] = tuple(map(int, g.group(1, 2, 3)))
            cur[p] = (t, at[p], g[4])
            continue
        if rest.startswith("steps through the portal from") or rest.startswith("died at"):
            close(p, t)
            if "from overworld" in rest and p in at:
                known[p].add(at[p])
            continue
        for n in re.finditer(r"portal (?:\w+ (?:told it of|lit) )?at %s" % XYZ, rest):
            known[p].add(tuple(map(int, n.groups())))
        if "by its open side" in rest and "walks into its portal" in rest:
            told[p] += 1
    for p in list(cur):
        close(p, t)
    return spent, steps, told


if __name__ == "__main__":
    for run in [a for a in sys.argv[1:] if a != "-v"]:
        total = 0
        for path in sorted(Path(run).glob("*/console.txt")):
            spent, steps, told = read(path)
            total += sum(spent.values())
            print(path.parent.name, {p: round(v / 1200, 1) for p, v in spent.items()}, "by its open side", dict(told))
            if "-v" in sys.argv:
                for (p, g), v in steps.most_common(6):
                    print("    %5.1f %s %s" % (v / 1200, p, g))
        print(run, "minutes in all %.1f" % (total / 1200))
