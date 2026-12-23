"""A hunt's strikes and how many were refused, the animal gone out of reach before the blow was ready (F-25c4ff).

usage: refused_strikes.py LOG[.gz] ...

Three refused in a row at one animal set it aside for a minute (`PortalRunCampaign.taskFinished`). In a row here: one player's
refusals with no strike of its hunts landing between them, whatever the animal, so it counts no fewer than are set aside.
"""
import collections
import gzip
import re
import sys

STRIKE = re.compile(r"\(Kindred\) (\w+) native_attack (\w+)(.*)\[(Hunt[^\]]*)\]")


def refused(lines):
    """(strikes landed, refused out of reach, {length of a row: rows})."""
    landed, out, row, rows = 0, 0, collections.Counter(), collections.Counter()
    for line in lines:
        m = STRIKE.search(line)
        if not m:
            continue
        if m[2] == "COMPLETED":
            landed += 1
            if row[m[1]]:
                rows[row.pop(m[1])] += 1
        elif "out of reach" in m[3]:
            out += 1
            row[m[1]] += 1
    for n in row.values():
        if n:
            rows[n] += 1
    return landed, out, dict(sorted(rows.items()))


if __name__ == "__main__":
    if len(sys.argv) < 2:
        sys.exit(__doc__)
    for path in sys.argv[1:]:
        with (gzip.open if path.endswith(".gz") else open)(path, "rt", errors="replace") as log:
            landed, out, rows = refused(log)
        print(f"{path.rsplit('/', 1)[-1]}: {landed} landed, {out} refused out of reach, in a row {rows}")
