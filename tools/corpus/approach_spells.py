"""Hunts that stand beside their animal (F-25c4ff): "Approach ..." walks ending again and again on one block.

usage: approach_spells.py CONSOLE.txt[.gz] ...

A spell is FOUR or more `native_goto COMPLETED [Approach ...]` lines in a row for one player, the same words each time, with no
other of its tasks ended between them and its last logged block ("goal at X Y Z") the same. Its length is the console's clock from
its first line to its last. The block is the goal lines', so a small move between two of those does not show: read the count
against another run's made the same way, not as a measure of its own. e40c14 (build 7e487ea): 138 spells, 138 s.
"""
import collections
import gzip
import re
import sys

FOUR = 4
# A live game's console ("[time] [thread]: Echo ...") or a gametest's log ("[time] [thread] (Kindred) R1_1 ...").
LINE = re.compile(r"\[(\d\d):(\d\d):(\d\d)\] \[[^\]]*\]:? (?:\(\w+\) )?(\w+) (.*)")
GOAL = re.compile(r"goal at (-?\d+ -?\d+ -?\d+): ")
DONE = re.compile(r"native_(\w+) (\w+)[^\[]*\[(.*)\]")


def spells(lines):
    """Yields (walks, seconds, player, words, block) for each spell in a console's lines."""
    now, block = {}, {}

    def end(who):
        s = now.pop(who, None)
        if s and s["n"] >= FOUR:
            yield s["n"], s["last"] - s["first"], who, s["words"], s["block"]

    for line in lines:
        m = LINE.match(line)
        if not m:
            continue
        t, who, said = int(m[1]) * 3600 + int(m[2]) * 60 + int(m[3]), m[4], m[5]
        goal = GOAL.match(said)
        if goal:
            block[who] = goal[1]
            if who in now and now[who]["block"] != goal[1]:
                yield from end(who)
            continue
        done = DONE.match(said)
        if not done:
            continue
        if done[1] == "goto" and done[2] == "COMPLETED" and done[3].startswith("Approach "):
            if who in now and now[who]["words"] == done[3]:
                now[who]["n"] += 1
                now[who]["last"] = t
            else:
                yield from end(who)
                now[who] = {"words": done[3], "block": block.get(who), "n": 1, "first": t, "last": t}
        else:
            yield from end(who)
    for who in list(now):
        yield from end(who)


def main(paths):
    total, seconds, words = 0, 0, collections.Counter()
    for path in paths:
        with (gzip.open if path.endswith(".gz") else open)(path, "rt", errors="replace") as console:
            found = list(spells(console))
        total += len(found)
        seconds += sum(s[1] for s in found)
        words.update(s[3] for s in found)
        print(f"{path.rsplit('/', 1)[-1]}: {len(found)} spells, {sum(s[1] for s in found)} s, longest {max((s[0] for s in found), default=0)} walks")
    print(f"all: {total} spells, {seconds} s; " + ", ".join(f"{w} {n}" for w, n in words.most_common()))


if __name__ == "__main__":
    if len(sys.argv) < 2:
        sys.exit(__doc__)
    main(sys.argv[1:])
