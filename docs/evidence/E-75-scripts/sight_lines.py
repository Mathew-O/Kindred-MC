#!/usr/bin/env python3
"""E-75a: counts a game's sight lines by player. Usage: python3 -I sight_lines.py LOG..."""
import collections
import re
import sys

PATTERNS = {
    "used out of sight (control)": re.compile(r"E-75a control: (\S+) used out of sight: (.+?) at "),
    "used in sight (control)": re.compile(r"E-75a control: (\S+) used in sight: (.+?) at "),
    "walked to see it": re.compile(r"E-75a: (\S+) walks to see "),
    "given up for sight": re.compile(r"E-75a: (\S+) gives up .* for sight: (.+)$"),
}


def count(lines):
    counts = collections.Counter()
    for line in lines:
        for what, pattern in PATTERNS.items():
            found = pattern.search(line.rstrip("\n"))
            if found:
                detail = found.group(2) if pattern.groups > 1 else ""
                counts[(found.group(1), what, detail)] += 1
    return counts


if __name__ == "__main__":
    for path in sys.argv[1:]:
        with open(path, errors="replace") as log:
            counts = count(log)
        print(path, "-", "no sight lines" if not counts else f"{sum(counts.values())} sight lines")
        for (player, what, detail), n in sorted(counts.items()):
            print(f"  {player}: {what}{f' ({detail})' if detail else ''}: {n}")
