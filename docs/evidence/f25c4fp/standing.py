#!/usr/bin/env python3
"""How long the player of one corpus scene stands with no step in its plan (F-25c4fp).

usage: python3 -I standing.py LABEL=LOG_OR_DIR...     a .log or .log.gz, or a folder of them; one table a label

The clock: the test server says how its tests stand ("[_+]") every 20 ticks, so each such line is 20 ticks.
Standing: from a line "<player> goal at ...: ... waiting for a feasible step" to its next "goal at" line that says anything else.
A "goal at" line is written whenever those words change. So a stand is right to 20 ticks at each end, and one shorter
than 20 may count as none or as 20.
The spell: from "Replay 1 of <player>: made in" to that replay's verdict, whatever the verdict is. Its last stand ends there.
"""
import gzip
import pathlib
import re
import statistics
import sys

MADE = re.compile(r"Replay 1 of (\S+): made in")
TICKS = re.compile(r"\(Minecraft\) \[[_+xX ]*\]\s*$")
WAITS = "waiting for a feasible step"


def play(path):
    opened = gzip.open if path.suffix == ".gz" else open
    who, clock, start, since, stands, moves, verdict, where = None, 0, 0, None, [], [], None, []
    died = False
    with opened(path, "rt", errors="replace") as lines:
        for line in lines:
            if TICKS.search(line):
                clock += 20
                continue
            if who is None:
                made = MADE.search(line)
                if made:
                    who, start = made[1], clock
                continue
            if f"Replay 1 of {who}: " in line and ("stuck spell" in line or "died" in line.lower()):
                verdict = line.split(f"Replay 1 of {who}: ", 1)[1].strip()
                break
            if f"{who} died at" in line:
                died = True
            if f"F-25c4fp: {who} has had no step" in line:
                moves.append(clock - start)
            said = re.search(rf"{re.escape(who)} goal at (\S+ \S+ \S+): (.*)", line)
            if not said:
                continue
            if WAITS in said[2]:
                if since is None:
                    since = clock
                    where.append(said[1])
            elif since is not None:
                stands.append(clock - since)
                since = None
    if since is not None:
        stands.append(clock - since)
    return dict(file=path.name, length=clock - start, stood=sum(stands), stands=[s for s in stands if s], moves=moves, died=died,
                verdict=verdict or "no verdict", passed=bool(verdict) and verdict.startswith("out of"), where=where)


for argument in sys.argv[1:]:
    label, place = argument.split("=", 1)
    place = pathlib.Path(place)
    files = sorted((f for f in place.iterdir() if re.search(r"\.log(\.gz)?$", f.name)), key=lambda f: [int(n) for n in re.findall(r"\d+", f.name)]) if place.is_dir() else [place]
    plays = [play(f) for f in files]
    print(f"\n## {label}: {len(plays)} plays\n\n| Play | Ticks played | Ticks with no step | Its stands | Early moves at | Died | Verdict |\n|---|---|---|---|---|---|---|")
    for i, p in enumerate(plays, 1):
        print(f"| {i} | {p['length']} | {p['stood']} | {', '.join(map(str, p['stands'])) or '-'} | {', '.join(map(str, p['moves'])) or '-'} | {'yes' if p['died'] else 'no'} | {p['verdict'][:150]} |")
    if not plays:
        continue
    for name, some in (("all", plays), ("those that pass", [p for p in plays if p["passed"]]), ("those that fail", [p for p in plays if not p["passed"]])):
        if some:
            stood = sorted(p["stood"] for p in some)
            print(f"\n{name}: {len(some)} plays, median {statistics.median(stood):g} ticks with no step, {stood[0]} to {stood[-1]}; {sum(p['died'] for p in some)} died")
