#!/usr/bin/env python3
"""What held a stuck player, read from the line it writes at each stuck spell (F-22c281). Python 3 standard library only.

    python3 tools/eval/stuck_options.py [--started N] <run dir or console.txt> ...

Each spell falls in the first class that fits. The rule was written 2027-01-02, before any game with the line was read:
  waiting    something it was refused changes by itself: night, a piglin, a descent held back, or a step set aside for a while
  refused    every step it names was refused for a reason of the place: no route, may not dig, refused three times from there
  under way  a step was given and had not failed in this spell
  not told   anything else: a step that gave nothing with no reason, one never asked, other words, or no step at all
A step set aside because it had just failed for want of a route counts as that failure, not as waiting. A step given that had already
failed in the spell counts as that failure too.

The line never says that nothing else was on offer ("complete" is always false), so "refused" is not "no way out".
Minutes run from where the stuck clock began to the spell's end. They are not the official stuck minutes: that clock stops in a fight or a
rest. A spell with no end line counts to its own line only, and is told apart as "end unknown".
The split is shown only when at most a quarter of the minutes are "not told"; the count is always printed.
"""
import collections
import json
import re
import sys
from pathlib import Path

import ended

PREFIX, MINUTE, MOST_UNTOLD = "stuck options: ", 1200, 0.25
WAITS, PLACE = {"night", "held_piglin", "held_descent"}, {"no_route", "may_not_dig", "refused_here"}
CLASSES = ("waiting", "refused", "under way", "not told")


def bare(words):
    """A step's words without the place, as StuckOptions.bare: the same step to another place is the same step."""
    return re.sub(r"-?\d+", "#", words or "").strip()


def classify(line):
    failed = {bare(t["step"]): t["refused"] for t in line["tried"]}
    codes = []
    for option in line["options"]:
        code = option["refused"]
        if code is None:
            code = failed.get(bare(line["running"].rsplit(" - ", 1)[-1]))
            if code is None:
                return "under way"
        elif code == "set_aside":
            code = failed.get(bare(option.get("detail")), "set_aside")
        codes.append(code)
    if any(c in WAITS or c == "set_aside" for c in codes):
        return "waiting"
    return "refused" if codes and all(c in PLACE for c in codes) else "not told"


def spells(lines):
    """[(spell line, end line or None)] of one game, and how many lines couldn't be read."""
    found, last, bad = [], {}, 0  # The count of spells starts again when a player is made again, so an end belongs to the last of its name.
    for text in lines:
        if PREFIX not in text:
            continue
        try:
            row = json.loads(text.split(PREFIX, 1)[1])
            key = row["player"], row["spell"]
            if row["v"] != 1:
                raise ValueError("version")
        except (ValueError, KeyError, TypeError):
            bad += 1
            continue
        if not row.get("end"):
            last[key] = len(found)
            found.append([row, None])
        elif key in last:
            found[last[key]][1] = row
        else:
            bad += 1
    return found, bad


def read(games):
    """The count over several games, each an iterable of lines."""
    minutes, count, by, unknown, bad = collections.Counter(), collections.Counter(), collections.Counter(), 0, 0
    for lines in games:
        found, wrong = spells(lines)
        bad += wrong
        for row, end in found:
            kind = classify(row)
            count[kind] += 1
            minutes[kind] += ((end or row)["tick"] - row["since"]) / MINUTE
            by[end["by"] if end else "end unknown"] += 1
            unknown += end is None
    total = sum(minutes.values())
    return {"spells": sum(count.values()), "minutes": total, "count": count, "by": by, "perClass": minutes, "endUnknown": unknown, "unread": bad,
            "told": bool(total) and minutes["not told"] <= MOST_UNTOLD * total}


def report(result):
    out = ["%d spells, %.1f minutes from the clock's start to the end; %d with no end line, counted to their own line; %d lines not read"
           % (result["spells"], result["minutes"], result["endUnknown"], result["unread"])]
    if not result["spells"]:
        return out + ["No such line: an older build, or nobody was stuck. That is unknown, not zero."]
    share = result["perClass"]["not told"] / result["minutes"] if result["minutes"] else 1
    if result["told"]:
        out += ["%-10s %5d spells %8.1f min %4.0f%%" % (c, result["count"][c], result["perClass"][c], 100 * result["perClass"][c] / result["minutes"]) for c in CLASSES]
    else:
        out.append("No split: %.0f%% of the minutes are not told, more than a quarter." % (100 * share))
    return out + ["How they ended: " + ", ".join("%s %d" % e for e in result["by"].most_common())]


def main(argv):
    paths, number = ended.started(argv)
    files = [f for p in map(Path, paths) for f in ([p] if p.is_file() else sorted(p.rglob("console.txt")))]
    if not files:
        raise SystemExit("no console.txt there")
    games = {str(f): f.read_text(encoding="utf-8", errors="replace").splitlines() for f in files}
    print("\n".join(ended.told({name: ended.why_not(lines) for name, lines in games.items()}, number) + report(read(games.values()))))


if __name__ == "__main__":
    main(sys.argv[1:])
