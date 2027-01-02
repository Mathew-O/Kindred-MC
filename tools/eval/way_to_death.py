#!/usr/bin/env python3
"""After a death, did the player still know its way in? Read from the line it writes as it wakes (F-25c4iq). Standard library only.

    python3 tools/eval/way_to_death.py [--started N] <run dir or console.txt> ...

Each waking falls in one class:
  other world   it died in another dimension; the line says no more
  open sky      it died under the open sky or a step from it: no way in is needed
  way known     it remembered its own steps from daylight to within two blocks of where it died
  way short     it remembered a way in that ends farther off than that
  no way        it remembered none
The rule was written 2027-01-02, before any game with the line was read. "Far" is 80 blocks or more on the level, as in
docs/evidence/kit-after-death.md.

What it can't say: whether that way is still open, whether the kit still lies there, or whether a walk would have paid. A waking with no
line is unknown, and so is a whole game from an older build: neither is a player that knew no way.
"""
import collections
import re
import sys
from pathlib import Path

import ended

FAR = 80
CLASSES = ("open sky", "way known", "way short", "no way", "other world")
WOKE = re.compile(r"\]: (\w+) respawned at -?\d+, -?\d+, -?\d+")
LINE = re.compile(r"F-25c4iq: (\w+) woke at .*?, (\d+) ticks after it died at -?\d+, (-?\d+), -?\d+ (.*) \(tick (\d+)\)")
HERE = re.compile(r"(\d+) off on the level and (\d+) (down|up), by (day|night): (.*)")


def waking(text):
    """One line's waking as a dict, None for any other line; ValueError for such a line in words this doesn't know."""
    if "F-25c4iq: " not in text:
        return None
    m = LINE.search(text)
    if not m:
        raise ValueError("not understood: " + text.strip()[:200])
    row = {"player": m[1], "tick": int(m[5]), "y": int(m[3])}
    if m[4].startswith("in another dimension"):
        return {**row, "class": "other world"}
    here = HERE.fullmatch(m[4])
    if not here:
        raise ValueError("not understood: " + text.strip()[:200])
    way, steps = here[5], re.match(r"its own way in there (\d+) steps", here[5])
    kind = ("way short" if "short of it" in way else "way known") if steps else "no way" if way.startswith("no way of its own") else "open sky" if way.startswith("it died under the open sky") else None
    if not kind:
        raise ValueError("not understood: " + text.strip()[:200])
    return {**row, "class": kind, "off": int(here[1]), "night": here[4] == "night", "steps": int(steps[1]) if steps else None}


def read(lines):
    """(the wakings told, how many wakings the console has, how many lines weren't understood) of one game."""
    rows, woke, bad = [], 0, 0
    for text in lines:
        woke += bool(WOKE.search(text))
        try:
            row = waking(text)
        except ValueError:
            bad += 1
            continue
        if row:
            rows.append(row)
    return rows, woke, bad


def report(games):
    rows = [r for told, _, _ in games for r in told]
    woke, bad = sum(g[1] for g in games), sum(g[2] for g in games)
    out = ["%d games, %d wakings, %d with the line; %d lines not understood" % (len(games), woke, len(rows), bad)]
    if not rows:
        return out + ["No such line: an older build, or nobody died. What the players knew is unknown."]
    far = [r for r in rows if r.get("off", 0) >= FAR]
    for name, group in (("All", rows), ("Died %d blocks or more off" % FAR, far)):
        count = collections.Counter(r["class"] for r in group)
        out.append("%s: %d. %s" % (name, len(group), ", ".join("%s %d" % (c, count[c]) for c in CLASSES if count[c]) or "none"))
    under = [r for r in far if r["class"] in ("way known", "way short", "no way")]
    if under:
        known = [r for r in under if r["class"] == "way known"]
        out.append("Of those far off and not under the open sky: %d of %d knew their way in, %d of them woke by day; its steps: %s"
                   % (len(known), len(under), sum(not r["night"] for r in known), ", ".join(map(str, sorted(r["steps"] for r in known))) or "none"))
    return out


def main(argv):
    paths, number = ended.started(argv)
    files = [f for p in map(Path, paths) for f in ([p] if p.is_file() else sorted(p.rglob("console.txt")))]
    if not files:
        raise SystemExit("no console.txt there")
    games = {str(f): f.read_text(encoding="utf-8", errors="replace").splitlines() for f in files}
    print("\n".join(ended.told({name: ended.why_not(lines) for name, lines in games.items()}, number) + report([read(lines) for lines in games.values()])))


if __name__ == "__main__":
    main(sys.argv[1:])
