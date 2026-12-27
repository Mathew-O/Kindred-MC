#!/usr/bin/env python3
"""Minutes a player stands with no step in its plan, in whole games (F-25c4fp's mark).

usage: python3 live.py CONSOLE_FOLDER...    each holds <seed>/console.txt; run from docs/evidence/f25c4fp

As standing.py counts a stand: from a "goal at" line with "waiting for a feasible step" to that player's next that says anything
else, its death, or the game's end. Stands of 200 ticks and more. The tick of a line is facts.py's reading of the console.
"""
import pathlib
import re
import statistics
import sys

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent.parent / "eval/deaths-reached/scripts"))
sys.dont_write_bytecode = True
from facts import read  # noqa: E402

GOAL = re.compile(r"^(\w+) goal at (-?\d+ -?\d+ -?\d+): (.*)")
DIED = re.compile(r"^(\w+) died at ")
LEAST = 200
games = []
print("| Game | Minutes stood | Stands | The longest, minutes, whose |\n|---|---|---|---|")
for folder in map(pathlib.Path, sys.argv[1:]):
    for console in sorted(folder.glob("*/console.txt"), key=lambda p: int(p.parent.name)):
        lines, tick = read(str(console))
        since, stands = {}, []

        def end(who, now):
            began = since.pop(who, None)
            if began is not None and now - began >= LEAST:
                stands.append((now - began, who))

        for i, line in enumerate(lines):
            goal, died = GOAL.match(line), DIED.match(line)
            if goal and "waiting for a feasible step" in goal[3]:
                since.setdefault(goal[1], tick(i))
            elif goal or died:
                end((goal or died)[1], tick(i))
        for who in list(since):
            end(who, tick(len(lines) - 1))
        minutes = sum(t for t, _ in stands) / 1200
        games.append(minutes)
        most = max(stands, default=None)
        print(f"| {folder.name} {console.parent.name} | {minutes:.1f} | {len(stands)} | {f'{most[0] / 1200:.1f}, {most[1]}' if most else '-'} |")
print(f"\n{len(games)} games: {sum(games):.1f} minutes, {statistics.mean(games):.1f} a game, median {statistics.median(games):.1f}")
