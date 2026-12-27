#!/usr/bin/env python3
"""Shelters a player opens again, and deaths soon after, in whole games (F-25c4ft's mark).

usage: python3 openings.py CONSOLE_FOLDER... [-v]    each holds <seed>/console.txt

A shelter: the blocks one player puts up with "Seal the shelter at x, y, z" (a night's) or "Hole up: seal x, y, z" (from a mob).
Opened the usual way: the first of them that the same player breaks itself, under whatever label, by the place that label names.
More of them broken within 1,200 ticks and 8 blocks of that are the same opening. A block broken by a mob, a blast or another player
is none, nor is a break whose label names no place, nor one made digging in for the night: that goes further in, not out.
Its health: the last the console gave for that player before; 20 after a death, till it gives another. "Of the change": a line "F-25c4ft: <player> opens its own wall at"; what that player then digs is not counted
again as the usual way. Followed by a death: that player's next death, 1,200 ticks after the opening or less.
"""
import pathlib
import re
import sys

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent.parent / "eval/deaths-reached/scripts"))
sys.dont_write_bytecode = True
from facts import hp, read  # noqa: E402

AT = r"(-?\d+), (-?\d+), (-?\d+)"
PLACED = re.compile(r"^(\w+) native_place COMPLETED \[(?:.*?)(Seal the shelter at|Hole up: seal) " + AT)
BROKE = re.compile(r"^(\w+) native_break COMPLETED \[(.*?)" + AT)
OWN = re.compile(r"F-25c4ft: (\w+) opens its own wall at " + AT)
DIED = re.compile(r"^(\w+) died at (.*)")
SOON, ABOUT = 1200, 8
kinds = {"night": "a night's shelter", "mob": "a wall put up from a mob", "change": "of the change's own lines"}
found = {k: [] for k in kinds}
games = 0
for folder in [a for a in sys.argv[1:] if a != "-v"]:
    for console in sorted(pathlib.Path(folder).glob("*/console.txt"), key=lambda p: int(p.parent.name)):
        games += 1
        lines, tick = read(str(console))
        seals, last, waiting, health = {}, {}, [], {}
        for i, line in enumerate(lines):
            placed, broke, own, died = PLACED.match(line), BROKE.match(line), OWN.search(line), DIED.match(line)
            name = re.match(r"(?:F-[\w-]+: )?(\w+)", line)
            if name and hp(line):  # Not the 0 it died with.
                health[name[1]] = hp(line)
            if placed:
                seals[placed[1], tuple(map(int, placed.groups()[2:5]))] = "night" if placed[2].startswith("Seal") else "mob"
            elif broke or own:
                who, at = (broke[1], tuple(map(int, broke.groups()[2:5]))) if broke else (own[1], tuple(map(int, own.groups()[1:4])))
                kind = "change" if own else seals.pop((who, at), None)
                if kind is None or broke and broke[2].startswith("Dig in for the night"):
                    continue
                now, before = tick(i), last.get(who)
                if before and now - before[0] <= SOON and max(abs(a - b) for a, b in zip(at, before[1])) <= ABOUT:
                    continue
                last[who] = (now, at)
                case = dict(game=f"{pathlib.Path(folder).name} {console.parent.name}", who=who, tick=now, at=at, label=(broke[2] if broke else "its own wall").strip(), died=None, health=health.get(who))
                found[kind].append(case)
                waiting.append(case)
            elif died:
                health[died[1]] = 20.0  # It comes back whole.
                for case in waiting:
                    if case["who"] == died[1] and case["died"] is None and "gone" not in case:
                        after = tick(i) - case["tick"]
                        case["gone"] = True
                        if after <= SOON:
                            case["died"] = (after, died[2])
print(f"{games} games\n\n| Opened | Openings | Dead within {SOON} ticks | Share |\n|---|---|---|---|")
usual = [c for k in ("night", "mob") for c in found[k]]
hurt = [c for c in usual if c["health"] is not None and c["health"] < 18]
for name, some in [("the usual way, all", usual), ("of these, by a player under 18 health", hurt)] + [(kinds[k], v) for k, v in found.items()]:
    dead = [c for c in some if c["died"]]
    print(f"| {name} | {len(some)} | {len(dead)} | {f'{len(dead) / len(some):.1%}' if some else '-'} |")
for k, v in found.items():
    for c in v:
        if c["died"]:
            print(f"- {k}: {c['game']} {c['who']}, tick {c['tick']}, health {c['health']}, by \"{c['label']}\", dead {c['died'][0]} later: {c['died'][1][:150]}")
if "-v" in sys.argv:
    import collections
    print(collections.Counter(re.sub(r"[\d-]+", "#", c["label"])[-60:] for c in usual).most_common(20))
