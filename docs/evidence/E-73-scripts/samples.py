#!/usr/bin/env python3
"""E-73: what open_play.py does not print, from one finished one-player run. Read-only; standard library only.

Usage: python3 -I samples.py SEED_FOLDER VIEW_FOLDER   (JSON on stdout)

A sample is one recorded moment (each 20 ticks with --view events). Counts are of samples, so anything shorter than
the gap between two of them can be missed. "still" is a living sample with no skill whose next sample is within 0.1 block.
"""
import gzip
import json
import math
import re
import sys
from pathlib import Path


def main(seed, view):
    frames = []
    for path in sorted(Path(view).glob("*.json.gz"), key=lambda p: int(p.name.split(".")[0])):
        with gzip.open(path, "rt", encoding="utf-8") as f:
            frames += [(x["tick"], x["players"][0]) for x in json.load(f)["frames"]]
    alive = [p for _, p in frames if p["health"] > 0]
    quiet = still = 0
    for (_, a), (_, b) in zip(frames, frames[1:]):
        if a["health"] > 0 and a["intent"]["skill"] == "idle":
            quiet += 1
            still += math.dist((a["x"], a["y"], a["z"]), (b["x"], b["y"], b["z"])) < 0.1
    held = {}
    for tick, p in frames:
        totals = {}
        for slot in p["inventory"]:
            totals[slot["type"]] = totals.get(slot["type"], 0) + slot["count"]
        for item, count in totals.items():
            first, most = held.get(item, (tick, 0))
            held[item] = (first, max(most, count))
    result = json.loads((Path(seed) / "eval-result.json").read_text(encoding="utf-8"))
    deaths = next(iter(result["players"].values()))["deaths"]
    console = (Path(seed) / "console.txt").read_text(encoding="utf-8", errors="replace")
    spawn = re.search(r"spawn \w+ at (-?\d+), (-?\d+), (-?\d+)", console)
    away = sorted(math.hypot(d["x"] - int(spawn[1]), d["z"] - int(spawn[3])) for d in deaths)
    print(json.dumps({
        "samples": len(frames), "alive": len(alive), "noSkill": quiet, "noSkillStill": still,
        "lowestFood": min(p["food"] for _, p in frames),
        "hurtAtFood17": sum(p["health"] < 20 and p["food"] == 17 for p in alive),
        "heldFirstTickAndMost": held, "deaths": len(deaths),
        "deathsWithin600TicksOfTheLast": sum(b["tick"] - a["tick"] <= 600 for a, b in zip(deaths, deaths[1:])),
        "medianDeathDistanceFromSpawn": round(away[len(away) // 2]) if away else None,
    }, indent=1))


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])
