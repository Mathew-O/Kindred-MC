#!/usr/bin/env python3
"""Joins step 1's places to the compiler's answer. Usage: share.py sites.tsv members.tsv [use]"""
import sys
from collections import Counter, defaultdict

# Server members for which a client has a plain stand-in of its own.
STANDIN = {"getServerWorld": "its own world", "getTicks": "a tick count of its own"}

sites = [l.split("\t") for l in open(sys.argv[1]).read().splitlines()[1:]]
members = defaultdict(list)
for l in open(sys.argv[2]).read().splitlines():
    f, n, name, side, declared = l.split("\t")
    members[f, n, name].append((side, declared))
use = sys.argv[3] if len(sys.argv) > 3 else "decision"
kind, cross, names, missing = Counter(), Counter(), Counter(), Counter()
rows = [s for s in sites if s[6] == use]
for f, n, _method, name, _recv, cls, _use, _why in rows:
    got = members.get((f, n, name))
    if not got: k = "no game member"; missing[name] += 1
    elif all(side == "shared" for side, _ in got): k = "shared"
    elif name in STANDIN: k = "server, plain stand-in"
    else: k = "server only"; names[name] += 1
    kind[k] += 1
    cross[k, cls] += 1
print(len(rows), "places")
classes = ["sent", "derived", "server-only", "unknown", "action", "server-write"]
print("by compiler".ljust(24), *(c.rjust(12) for c in classes), "all".rjust(7))
for k in ["shared", "server, plain stand-in", "server only", "no game member"]:
    print(k.ljust(24), *(str(cross[k, c]).rjust(12) for c in classes), str(kind[k]).rjust(7))
print("server only, by name:", names.most_common(25))
print("no game member, by name:", missing.most_common(25))
