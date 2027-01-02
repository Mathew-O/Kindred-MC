#!/usr/bin/env python3
"""F-25c4ik: a no-goal batch's worlds against the prediction: later deaths within 600 ticks of the last, and the share of samples
walking. Read-only; standard library. Usage: python3 -I worlds.py NAME=CONSOLE=VIEW_FOLDER ...

The view samples the player each 20 ticks and names the skill, not who proposed it, so the share is of every native_goto, an upper
bound on the walks off; the console's ended steps give their part by source."""
import collections
import gzip
import json
import re
import sys
from pathlib import Path

DIED = re.compile(r"INFO\]: (\w+) died at [^:]*: (.*?) \(tick (\d+),.*?hunger (\d+)")
STEP = re.compile(r"INFO\]: \w+ (native_\w+) (COMPLETED|BLOCKED|CANCELLED).*?\[from (?:lambda\$)?(\w+)")

all_skills, short, later, deaths = collections.Counter(), 0, 0, 0
for arg in sys.argv[1:]:
    name, console, view = arg.split("=")
    died, steps = [], collections.Counter()
    with open(console, encoding="utf-8", errors="replace") as f:
        for line in f:
            if m := DIED.search(line):
                died.append((int(m[3]), m[2], int(m[4])))
            elif m := STEP.search(line):
                steps[m[1], m[3]] += 1
    skills, food, seen, last = collections.Counter(), [], set(), 0
    for path in Path(view).glob("*.json.gz"):
        with gzip.open(path, "rt", encoding="utf-8") as f:
            part = json.load(f)
        for frame in part.get("frames", []):
            if frame["tick"] in seen or not frame.get("players"):
                continue
            seen.add(frame["tick"])
            player = frame["players"][0]
            skills[player["intent"]["skill"]] += 1
            food.append((frame["tick"], player["food"]))
    near = sum(b[0] - a[0] <= 600 for a, b in zip(died, died[1:]))
    total = sum(skills.values())
    food.sort()
    print(f"{name}: {len(died)} deaths, {near} of {max(0, len(died) - 1)} later ones within 600 ticks; {total} samples to tick {food[-1][0] if food else 0}")
    print("  share of samples:", ", ".join(f"{k} {100 * v / total:.1f}%" for k, v in skills.most_common(8)))
    print("  ended steps by source:", dict(steps.most_common(8)))
    print(f"  food: first at 6 or less at tick {next((t for t, v in food if v <= 6), None)}, at 0 in {100 * sum(v == 0 for _, v in food) / max(1, total):.0f}% of samples; at each death {[d[2] for d in died]}")
    all_skills.update(skills)
    short, later, deaths = short + near, later + max(0, len(died) - 1), deaths + len(died)
total = sum(all_skills.values())
print(f"ALL: {deaths} deaths, {short} of {later} within 600 ticks; native_goto {100 * all_skills['native_goto'] / max(1, total):.1f}% of {total} samples, idle {100 * all_skills['idle'] / max(1, total):.1f}%")
