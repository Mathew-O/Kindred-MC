"""The limits of the own lines' check, from main's own runs (F-27a20). Run it when the corpus or main has moved on.

usage: own_limits.py XML ...     (each a full run of main's, all on the same scenes, its log beside it; twelve or more)

The rule was written before any figure (docs/evidence/F-27a12.md): main against itself sends at most one gate in ten, all kinds
together, as if every death were near a line of the change's. A gate is any three of the runs. It is sent when any kind is over its
limit in any of the three, lava on their mean. Every kind begins at the most main has in one run, less one; while more than one gate
in ten is sent, the kind that sends most is raised by one, lava by a third. Every possible three is counted.
"""
import collections
import itertools
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import own_lines  # noqa: E402
import paired  # noqa: E402

SENT = 0.10       # at most this share of main against itself
RUNS = 12
ZOMBIE_MARGIN = 2.7  # paired.py's ZOMBIES_READ over main's own mean, as it was set (41.0 over 38.3)


def deaths(outcomes):
    return collections.Counter(own_lines.bar(o) for o in outcomes.values() if o not in ("pass", "stuck"))


def sends(runs, over, lava):
    """(share of all threes sent, how many each kind sends)."""
    high = [{k for k in over if r[k] > over[k]} for r in runs]
    sent, by, n = 0, collections.Counter(), 0
    for three in itertools.combinations(range(len(runs)), 3):
        n += 1
        kinds = set().union(*(high[i] for i in three))
        if sum(runs[i]["lava"] for i in three) / 3 > lava + 1e-9:
            kinds.add("lava")
        sent += bool(kinds)
        by.update(kinds)
    return sent / n, by


def limits(runs, kinds):
    over = {k: max(0, max(r[k] for r in runs) - 1) for k in kinds}
    lava = float(max(r["lava"] for r in runs) - 1)
    while True:
        share, by = sends(runs, over, lava)
        if share <= SENT:
            return over, lava, share
        top = max(by, key=lambda k: (by[k], k))
        if top == "lava":
            lava += 1 / 3
        else:
            over[top] += 1


def main():
    outcomes = [paired.outcomes(Path(a)) for a in sys.argv[1:]]
    if len(outcomes) < RUNS:
        sys.exit(f"{len(outcomes)} runs: {RUNS} or more are asked")
    if len({frozenset(o) for o in outcomes}) > 1:
        sys.exit("the runs are not all on the same scenes")
    runs = [deaths(o) for o in outcomes]
    before = sends(runs, own_lines.OVER, own_lines.LAVA_OVER)[0]
    over, lava, share = limits(runs, list(own_lines.OVER))
    print(f"{len(runs)} runs of {len(outcomes[0])} scenes. Main against itself sent: {before:.1%} by the limits in the code, {share:.1%} by these.")
    print(f"OVER = {over}\nLAVA_OVER = {lava:.2f}")
    zombies = sum(r["zombie"] for r in runs) / len(runs)
    print(f"ZOMBIES_READ = {zombies + ZOMBIE_MARGIN:.1f}   (main's mean {zombies:.1f})")


if __name__ == "__main__":
    main()
