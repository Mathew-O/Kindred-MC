#!/usr/bin/env python3
"""Minutes a night on "Wait for daylight", and nights with six turns or more between the night's dig and another errand (F-25c6k36).

    python3 -I waits.py CONSOLE [CONSOLE ...]      # console.txt files, plain or .gz, one a game

A player night is any night (ticks 12500 to 23400 of its day, whatever dimension) in which a player has a goal line or a finished wait. A
wait is 80 ticks; one cut short is not counted. A turn is the goal going from the night's dig to an errand or back; fights are neither.
Ticks between two known ones are reckoned by lines, so compare batches only by this script.
"""
import bisect, gzip, re, sys

NAMES = ("Kindred", "Sol", "Echo")


def night(t):
    return 12500 <= t % 24000 <= 23400


def read(path):
    with (gzip.open if path.endswith(".gz") else open)(path, "rt", errors="replace") as f:
        log = [re.sub(r"^\[[\d:]+\] \[[^\]]*\]:? ?(\(\w+\) )?", "", line.rstrip("\n")) for line in f]
    at, ticks = [], []
    for i, line in enumerate(log):
        m = re.search(r"asked again at tick (\d+)", line) or re.search(r" died at .*\(tick (\d+)", line)
        if m and (not ticks or int(m[1]) >= ticks[-1]):
            at.append(i)
            ticks.append(int(m[1]))

    def tick(i):
        k = bisect.bisect(at, i)
        if k == 0:
            return ticks[0]
        if k == len(at):
            return ticks[-1]
        return int(ticks[k - 1] + (ticks[k] - ticks[k - 1]) * (i - at[k - 1]) / max(1, at[k] - at[k - 1]))
    return log, tick, bool(ticks)


def game(path):
    log, tick, known = read(path)
    if not known:
        sys.exit("no tick known in " + path)
    nights = {}
    before = dict.fromkeys(NAMES)
    for i, line in enumerate(log):
        name = line.split(" ", 1)[0]
        if name not in NAMES:
            continue
        waited = "native_wait COMPLETED [Wait for daylight]" in line
        goal = re.search(r"goal at -?\d+ -?\d+ -?\d+: (.*)", line)
        if not waited and not goal:
            continue
        t = tick(i)
        if not night(t):
            before[name] = None
            continue
        n = nights.setdefault((name, t // 24000), dict(waits=0, digs=0, turns=0))
        n["waits"] += waited
        if goal:
            kind = "dig" if "shelter for the night" in goal[1] else "fight" if re.search("fight back|outmatched", goal[1]) else "errand"
            n["digs"] += kind == "dig"
            n["turns"] += {before[name], kind} == {"dig", "errand"}
            before[name] = kind
    return list(nights.values())


if __name__ == "__main__":
    if len(sys.argv) < 2:
        sys.exit(__doc__)
    every = [n for path in sys.argv[1:] for n in game(path)]
    waits, dug = sum(n["waits"] for n in every), [n for n in every if n["digs"]]
    print("%d games, %d player nights: %d waits for daylight, %.2f minutes a night" % (len(sys.argv) - 1, len(every), waits, waits * 80 / 1200 / max(1, len(every))))
    print("%d nights with a dig for the night, %d of them with six turns or more" % (len(dug), sum(n["turns"] >= 6 for n in dug)))
