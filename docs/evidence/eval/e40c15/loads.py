"""F-25c6k7b's live measure: iron loaded into a furnace after a death, and how often it was taken out again.

usage: loads.py CONSOLE ...      (one console.txt a seed; its name may be anything)

A life runs from a respawn to the player's next respawn. Counted from the End trip's Prepare in it, till its kit is given up as a whole.
A load is a finished "Load raw iron and fuel", a take a finished "Take smelted iron"; a take may hold more than one load's iron, or part of it.

Two counts, since they answer different things:
- as published: only lives that gave up on the iron chestplate. e40c13 4 of 31, e40c14 6 of 40 (F-25c6k7b.md). To compare with those.
- every life: also those that never gave it up. A player this change helps may leave the first count, so read both.
"""
import re
import sys

PLAYERS = ("Kindred", "Echo", "Sol")


def lives(path):
    """Each life after a death that reached Prepare: (gave the chestplate up, loads, takes, shields made, F-25c6k7b's own lines)."""
    with open(path, encoding="utf-8", errors="replace") as text:
        log = text.read().splitlines()
    for who in PLAYERS:
        cuts = [i for i, line in enumerate(log) if who + " respawned at" in line] + [len(log) - 1]
        for a, b in zip(cuts, cuts[1:]):
            start = next((i for i in range(a, b) if re.search(who + r" goal at .*: End: Prepare", log[i])), None)
            if start is None:
                continue
            gave = any(who in log[i] and "F-25c6k7)" in log[i] and "chestplate" in log[i] for i in range(start, b))
            end = next((i for i in range(start, b) if who + ": its kit and food not had" in log[i]), b)
            part = log[start:end]
            done = lambda what: sum(who + " " + what in line for line in part)
            yield (gave, done("native_smelt COMPLETED [Load raw iron"), done("native_smelt COMPLETED [Take smelted iron"),
                   done("native_craft COMPLETED [Craft shield]"), sum(who + ": the " in line and "(F-25c6k7b)" in line for line in part))


def main():
    if len(sys.argv) < 2:
        sys.exit(__doc__)
    rows = [life for path in sys.argv[1:] for life in lives(path)]
    for name, some in (("as published, lives that gave the chestplate up", [r for r in rows if r[0]]), ("every life", rows)):
        loaded = [r for r in some if r[1]]
        print("iron loaded after a death (F-25c6k7b), %s: %d takes of %d loads, in %d lives that loaded of %d; %d of the %d made a shield; its own line %d times"
              % (name, sum(r[2] for r in loaded), sum(r[1] for r in loaded), len(loaded), len(some), sum(r[3] > 0 for r in loaded), len(loaded),
                 sum(r[4] for r in some)))


if __name__ == "__main__":
    main()
