"""F-22c130's gate marker: instant ": advance" completions in one corpus run's log.

A hit is one player, one wall-clock second, one label (numbers normalised) with 8 or more
`native_goto COMPLETED [... : advance]` lines: eight walks in a second cannot each take a step.
Prints the total completions in hits, the hit-seconds, and the top labels.
"""
import re, sys, collections

line = re.compile(r"^\[(\d\d:\d\d:\d\d)\].*?\b(\S+) native_goto COMPLETED \[(.*: advance)\]\s*$")
per = collections.Counter()
for raw in open(sys.argv[1], encoding="utf-8", errors="replace"):
    m = line.match(raw.rstrip("\n"))
    if m:
        per[(m.group(1), m.group(2), re.sub(r"-?\d+", "N", m.group(3)))] += 1
hits = {k: n for k, n in per.items() if n >= 8}
labels = collections.Counter()
for (sec, who, label), n in hits.items():
    labels[label] += n
print(f"instant advances {sum(hits.values())} in {len(hits)} player-seconds; all advances {sum(per.values())}")
for label, n in labels.most_common(6):
    print(f"  {n:5d}  {label}")
