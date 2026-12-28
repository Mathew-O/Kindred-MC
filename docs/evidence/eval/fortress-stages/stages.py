"""The trips that came to a fortress: how far each got, and what ended it. stages.py RUN ... [-v|--csv OUT]   RUN holds SEED/console.txt

A stage is reached at the first line that shows it (SIGN below). Trips, places and deaths are read by nether-company/company.py."""
import collections, csv, os, re, sys
sys.dont_write_bytecode = True
H = os.path.dirname(os.path.abspath(__file__))
sys.path[:0] = [H + "/../nether-company", H + "/../deaths-reached/scripts"]
from company import *
SIGN = [("seen", re.compile(r" goal at .*End: Blaze rods")),
        ("on it", re.compile(r" came along the fortress to the brick|native_goto COMPLETED \[Walk along the fortress| keeps to the fortress's level|Back up to the fortress")),
        ("blaze seen", re.compile(r"A blaze in sight: its rod|(?:sees|mobs within 8) \{[^}]*\bblaze=|fight starts with blaze|[Tt]ake cover from blaze|Rest behind cover from blaze|out of the blaze's sight|the blaze [\d.]+ off|by blaze")),
        ("blaze fought", re.compile(r" fight starts with blaze")),
        ("blaze hit", None), ("blaze down", None),
        ("rod lying", re.compile(r"Pick up blaze rod")), ("rod in the bag", re.compile(r" picked up \d+ minecraft:blaze_rod"))]
NAMES = [n for n, _ in SIGN]


def look(g, t):
    w = t["player"]; q = [(u, x) for u, x, _ in g.own[w] if t["began"] <= u <= t["end"]]; at = {}
    foe = None; blazehits = 0
    for u, x in q:
        for n, s in SIGN:
            if s and n not in at and s.search(x): at[n] = u
        m = re.search(r" fight starts with (\w+)", x)
        if m: foe = m[1]
        m = re.search(r" fight: (\d+) hits.* - (.*)", x)
        if m and foe == "blaze":
            if int(m[1]): at.setdefault("blaze hit", u); blazehits += int(m[1])
            if int(m[1]) and "defeated" in m[2]: at.setdefault("blaze down", u)
    if "rod in the bag" in at: at.setdefault("blaze down", at["rod in the bag"])
    goals = [(u, m[1]) for u, x in q for m in [re.match(r" goal at \S+ \S+ \S+ (.*)", x)] if m]
    return q, at, goals


def far(at):
    return max((NAMES.index(n) for n in at), default=0)


def kit(g, t, u):
    """What a line of the crossing says it had; and the last health and food at a tick."""
    w = t["player"]; line = next((x for v, x, _ in g.own[w] if v == t["began"] and "steps through the portal from overworld" in x), "")
    hp = [(v, float(m[1]), int(m[2])) for v, x, _ in g.own[w] if t["began"] <= v <= u for m in [re.search(r"health ([\d.]+), food (\d+)", x)] if m]
    return re.sub(r".*overworld: | \(\S+\)|, saturation [\d.]+", "", line), hp[-1] if hp else None


def all_of(runs):
    out = []
    for g in games(runs):
        for t in g.trips:
            q, at, goals = look(g, t)
            if "seen" in at: out.append((g, t, q, at, goals))
    return out


if __name__ == "__main__":
    A = all_of([a for a in sys.argv[1:] if not a.startswith("-")]); mn = lambda v: round(v/1200, 1)
    print(len(A), "trips came to a fortress, in", len({g.path for g, *_ in A}), "games"); C = collections.Counter(NAMES[far(at)] for *_, at, _ in A)
    print("the furthest stage:", [(n, C[n]) for n in NAMES]); print("reached at all:", [(n, sum(n in at for *_, at, _ in A)) for n in NAMES])
    if "-v" in sys.argv:
        for g, t, q, at, goals in A:
            d = next((x for u, x in q if x.startswith(" died at")), ""); k, h = kit(g, t, at["seen"])
            print("\n## %s %s %s %d: %s after %s min" % (g.path.split("/")[-3], g.seed, t["player"], t["began"], t["ended"], mn(t["ticks"])))
            print("   in with:", k); print("   stages:", ", ".join("%s %s" % (n, mn(at[n]-t["began"])) for n in NAMES if n in at), "| at the fortress seen:", h and h[1:])
            if d: print("   DEATH:", d[:330])
            seen = []
            for u, x in goals:
                z = re.sub(r"-?\d+(\.\d+)?", "N", re.sub(r"\(tried.*", "", x)).replace("End: ", "")
                if not seen or seen[-1][1] != z: seen.append((u, z))
            print("   last goals:", " | ".join("%s %s" % (mn(u-t["began"]), z[:90]) for u, z in seen[-7:]))
