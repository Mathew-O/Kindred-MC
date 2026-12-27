"""F-25c6n24's mark: stuck minutes in the Nether with no pickaxe and the makings of one in the pack. makings.py RUN      a RUN holds SEED/console.txt and SEED/replays

CENSUS 2's rule and script, as it gave main-t73's 171.9 (2026-12-27), kept word for word in what it counts:
- A stay is one of stuck_by_change.stays(), its stage then "End: Fortress", "End: Blaze" or "End: Return".
- Its bag: those kept in the same life within 1,200 ticks of the stay; with none there, within 12,000.
- "none, makes one" (the mark): any of these bags holds no pickaxe, and one such makes one. The stay's whole length counts.
A stay with no bag kept near it is in no other line: each is named."""
import collections
import sys
from pathlib import Path

run = Path(sys.argv[1])
sys.argv = ["x"]
sys.dont_write_bytecode = True
sys.path.insert(0, str(Path(__file__).resolve().parents[4] / "tools" / "eval"))
import stuck_by_change as B

total, n, named = collections.Counter(), collections.Counter(), []
for seed in sorted(x for x in run.iterdir() if x.is_dir()):
    players = B.players(seed)
    for stay in B.stays(seed):
        p = players[stay["who"]]
        q = B.C.Piece(p, stay["start"], stay["end"])
        if not q.stage or not q.stage.startswith(("End: Fortress", "End: Blaze", "End: Return")):
            continue
        a, b = stay["start"], stay["end"]
        same = lambda t: not any(min(t, b) < d <= max(t, a) for d in p.deaths)
        kept = [(t, c) for t, c in B.bags(seed, stay["who"]) if same(t)]
        bags = [c for t, c in kept if a - 1200 <= t <= b + 1200] or [c for t, c in kept if a - 12000 <= t <= b + 12000]
        bare = [c for c in bags if not any("pickaxe" in k for k in c)]
        kind = "no bag kept" if not bags else "pickaxe" if not bare else "none, makes one" if any(B.makes_pickaxe(c) for c in bare) else "none, cannot"
        total[kind] += stay["min"]
        n[kind] += 1
        if kind in ("no bag kept", "none, makes one"):
            named.append((kind, seed.name, stay["who"], round(a), round(b), round(stay["min"], 1)))
print({k: (n[k], round(v, 1)) for k, v in total.items()}, "stays", sum(n.values()), "minutes", round(sum(total.values()), 1))
for x in named:
    print("  ", *x)
