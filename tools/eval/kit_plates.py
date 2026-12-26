#!/usr/bin/env python3
"""F-25c6k7c's live mark: iron chestplates made at Prepare after a death, and what is read beside them.

    python3 tools/eval/kit_plates.py <run dir>       (one folder a seed: console.txt, eval-result.json)

- THE MARK: plates made after a death at Prepare, the player's last goal that names a chestplate being End: Prepare's kit.
- Beside it, not judged: plates after a death at the Iron stage, which has no such clock; crossings from the Overworld with armour 0
  by the E-40u line, how many of them died within 6,000 ticks, how many held no food, and the median minutes since the death;
  F-25c6k7c's own line; and the plates given up by their own clock.
"""
import json
import re
import statistics
import sys
from pathlib import Path

import missed_stuck as M

PLATE = "native_craft COMPLETED [Craft iron chestplate"
CROSS = re.compile(r"steps through the portal from overworld: .*food held (.*?) \(F-25c6j\).*armour \d+ piece\(s\) (\d+) point")


def read(seed_dir):
    """What one seed's console says: (player, tick, kind, detail) rows, by tick."""
    result = json.loads((seed_dir / "eval-result.json").read_text(encoding="utf-8"))
    raw = list(M.lines(seed_dir))
    at = M.clock(raw, result["ticksRun"])
    return rows([(at(a), x) for a, x in raw], result["players"])


def rows(lines, players):
    out = []
    for who in players:
        died, goal, open_trip = None, "", None
        for tick, x in lines:
            if not re.search(rf"\b{who}\b", x):
                continue
            if x.startswith(who + " goal at") and "chestplate" in x:
                goal = x
            if x.startswith(who + " died at "):
                if open_trip is not None and tick - open_trip[1] <= 6000:
                    open_trip[3]["dead"] = True
                died, open_trip = tick, None
            elif x.startswith(who + " " + PLATE):
                kind = "first" if died is None else "prepare" if "End: Prepare" in goal else "iron"
                out.append((who, tick, "plate", {"at": kind}))
            elif x.startswith("F-25c6k7c: " + who + " "):
                out.append((who, tick, "kept", {}))
            elif x.startswith(who + ": its iron chestplate's iron has stalled"):
                out.append((who, tick, "given up", {}))
            else:
                m = CROSS.search(x) if x.startswith(who + " steps through the portal") else None
                if x.startswith(who + " steps through the portal"):
                    open_trip = None
                if m and int(m[2]) == 0:
                    open_trip = (who, tick, "bare", {"food": m[1] != "none", "dead": False, "since": None if died is None else (tick - died) / 1200})
                    out.append(open_trip)
    return out


def summary(all_rows):
    of = lambda kind: [r for r in all_rows if r[2] == kind]
    plates = [r[3]["at"] for r in of("plate")]
    bare = [r[3] for r in of("bare")]
    since = [b["since"] for b in bare if b["since"] is not None]
    return {
        "plates at Prepare after a death": plates.count("prepare"),
        "plates at the Iron stage after a death": plates.count("iron"),
        "plates in a first life": plates.count("first"),
        "bare crossings": len(bare),
        "of them dead within five minutes": sum(b["dead"] for b in bare),
        "of them with no food held": sum(not b["food"] for b in bare),
        "median minutes from the death": round(statistics.median(since), 1) if since else None,
        "kept on where it was given up before": len(of("kept")),
        "given up by its own clock": len(of("given up")),
    }


def main(argv):
    if len(argv) != 1:
        sys.exit(__doc__)
    found = []
    for d in sorted(p for p in Path(argv[0]).iterdir() if (p / "eval-result.json").exists()):
        seed = read(d)
        found += seed
        for r in seed:
            if r[2] == "plate" and r[3]["at"] == "prepare":
                print(f"{d.name} {r[0]}, tick {r[1]:.0f}: a plate made at Prepare after a death")
    for k, v in summary(found).items():
        print(f"{k}: {v}")


if __name__ == "__main__":
    main(sys.argv[1:])
