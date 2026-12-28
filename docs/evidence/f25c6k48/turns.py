#!/usr/bin/env python3
"""F-25c6k48: the stuck stays in which a climb and the player's own way back turn each other round.

    python3 docs/evidence/f25c6k48/turns.py <run dir>

<run dir> holds one folder a seed, each with console.txt and eval-result.json. The stays and their minutes are tools/eval/stuck_by_change.py's.
A TURN: "its own way back from A to daylight at B" given within 200 ticks of another step of a climb of the same player (a line "goal at …" or
"… COMPLETED" with a climb in it that is not the way back), B no more than one higher than A. A STAY OF THIS ROW: 20 turns or more.
"""
import json
import re
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[3] / "tools" / "eval"))
import stuck_by_change as S  # noqa: E402

NEAR, HIGHER, TURNS = 200, 1, 20
OWN = re.compile(r"(\w+) its own way back from (-?\d+), (-?\d+), (-?\d+) to daylight at (-?\d+), (-?\d+), (-?\d+): ")
CLIMB = re.compile(r"(\w+) (?:goal at|native_\w+ COMPLETED).*[Cc]limb ")


def turns(seed_dir, ticks_run):
    """Each player's turns in ticks."""
    raw = list(S.C.M.lines(seed_dir))
    at = S.C.M.clock(raw, ticks_run)
    out, climbed = {}, {}
    for stamp, line in raw:
        m = OWN.search(line)
        if m:
            t = at(stamp)
            if t - climbed.pop(m[1], -10 ** 9) <= NEAR and int(m[6]) - int(m[3]) <= HIGHER:
                out.setdefault(m[1], []).append(t)
            continue
        m = CLIMB.search(line)
        if m and "its own way back" not in line:
            climbed[m[1]] = at(stamp)
    return out


def main(run):
    total = count = 0
    games = set()
    for d in sorted(p for p in Path(run).iterdir() if (p / "eval-result.json").exists()):
        found = turns(d, json.loads((d / "eval-result.json").read_text())["ticksRun"])
        for s in S.stays(d):
            n = sum(s["start"] <= t <= s["end"] for t in found.get(s["who"], ()))
            if n >= TURNS:
                print(f"{d.name} {s['who']} {s['start']}-{s['end']}: {s['min']:.1f} min, {n} turns")
                total, count = total + s["min"], count + 1
                games.add(d.name)
    print(f"{count} stays, {total:.1f} minutes, {len(games)} games")


if __name__ == "__main__":
    main(sys.argv[1])
