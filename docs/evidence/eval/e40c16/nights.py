"""F-25c4gg's marks 1 and 2 over whole games: nights.py RUN ...      a RUN holds SEED/console.txt

A night: one player, one night, from its first line "passes its ... over till day" (F-25c4gg). Counted to tick 3,000 of the next day, any death, anywhere, as the base was.
A night the game's end cuts off is left out unless the player died. Mark 2: at dawn, alive, no pickaxe of stone, iron or better:
by the last recording of its bag from the line on where there is one, or one it made since; where neither says, it is counted as not told and read by hand."""
import collections
import math
import re
import sys
from pathlib import Path

sys.dont_write_bytecode = True
sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "deaths-reached" / "scripts"))
from facts import NAMES, json, read

GOOD = re.compile(r"(stone|iron|diamond|netherite)_pickaxe")


def days(log, tick):
    """Each night (dusk, morning, slept): COMMS' reckoning (F-25c4ge-scripts/nights.py). A tick is no time of day: a sleep sets the clock on, to nought some 90 ticks after."""
    tries, end = [], tick(len(log) - 1)
    for i, x in enumerate(log):
        m = re.match(r"(%s) native_sleep COMPLETED" % "|".join(NAMES), x)
        if m:
            tries.append([tick(i), m[1], 0])
        m = re.match(r"(%s) .*COMPLETED \[Asleep in" % "|".join(NAMES), x)
        if m:
            last = next((t for t in reversed(tries) if t[1] == m[1] and tick(i) - t[0] <= 160), None)
            if last:
                last[2] += 1
    slept, zero, out = sorted(t for t, _, n in tries if n >= 4), 0, []
    while zero + 12542 <= end:
        dusk, dawn = zero + 12542, zero + 23460
        s = next((t for t in slept if dusk - 600 <= t <= dawn + 50), None)
        out.append((dusk, s + 90 if s else zero + 24000, s is not None))
        zero = out[-1][1]
    return out


def nights(run):
    for f in sorted(Path(run).glob("*/console.txt")):
        log, tick = read(str(f))
        end, clock = tick(len(log) - 1), days(log, tick)
        for p in NAMES:
            own = [(tick(i), x) for i, x in enumerate(log) if re.search(r"\b%s\b" % p, x[:70])]
            deaths = [int(m[1]) for _, x in own for m in [re.match(p + r" died at .*\(tick (\d+),", x)] if m]
            seen = {}
            for t, x in own:
                m = re.search(r"F-25c4gg: %s at .* passes its (.*?) over till day" % p, x)
                n = m and next((n for n, (dusk, dawn, _) in enumerate(clock) if dusk - 600 <= t <= dawn), None)
                if m:
                    seen.setdefault(n, (t, m[1]))
            for n, (t, what) in seen.items():
                if n is None:
                    print("by day, not counted:", f.parent.name, p, t)
                    continue
                dawn, till = clock[n][1], clock[n][1] + 3000
                died = next((d for d in deaths if t < d <= till), None)
                pick, there = None, not (died and died <= dawn) and end >= dawn
                if there:
                    for r in sorted(f.parent.glob("replays/world/%s-*/replay.json" % p), key=lambda r: int(r.parent.name.rsplit("-", 1)[1])):
                        j = json.loads(r.read_text())
                        if t <= j["tick"] <= dawn and j["kind"] != "respawn":
                            bag = json.loads(j["inventory"]) if isinstance(j["inventory"], str) else j["inventory"]
                            pick = any(GOOD.search(e["stack"]["id"]) for e in bag)
                    if pick is None and any(t <= u <= dawn and re.search(r"COMPLETED \[Craft (stone|iron) pickaxe", x) for u, x in own):
                        pick = True
                yield dict(seed=f.parent.name, player=p, night=n + 1, tick=t, over=what, slept=clock[n][2], died=died, cut=till > end and not died, pick=pick, dawn=there)


def check(run):
    """The clock against the time of day each recording holds."""
    off = []
    for f in sorted(Path(run).glob("*/console.txt")):
        log, tick = read(str(f))
        zeros = [0] + [d[1] for d in days(log, tick)]
        for r in f.parent.glob("replays/world/*/replay.json"):
            j = json.loads(r.read_text())
            d = (j["tick"] - max(z for z in zeros if z <= j["tick"]) - j["timeOfDay"] % 24000) % 24000
            off.append(min(d, 24000 - d))
    off.sort()
    print("the clock against %d recordings: half within %d ticks, nine of ten within %d, over 600 off %d" % (len(off), off[len(off) // 2], off[len(off) * 9 // 10], sum(o > 600 for o in off)))


def main():
    for run in sys.argv[1:]:
        check(run)
    rows = [n for run in sys.argv[1:] for n in nights(run)]
    for r in rows:
        print(r)
    some = [r for r in rows if not r["cut"]]
    n, k = len(some), sum(bool(r["died"]) for r in some)
    p = sum(math.comb(n, i) * .05 ** i * .95 ** (n - i) for i in range(k, n + 1))
    print("nights with the line %d, cut off %d; dead by tick 3,000 of the next day %d of %d, p %.3f against 4 of 80" % (len(rows), len(rows) - n, k, n, p))
    at = [r for r in rows if r["dawn"]]
    print("alive at dawn %d; no pickaxe that mines iron %d; not told %d" % (len(at), sum(r["pick"] is False for r in at), sum(r["pick"] is None for r in at)), collections.Counter(r["over"] for r in rows))


if __name__ == "__main__":
    main()
