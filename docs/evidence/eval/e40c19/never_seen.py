"""F-22c215: walks begun to gravel, obsidian, stone or logs, and those to a place never in sight: never_seen.py RUN ...      a RUN holds SEED/console.txt

The line's sums run over the game, so each player's last one counts. What it begins after its last change of goal is not in it. A find is read by hand."""
import re, sys
from pathlib import Path

LINE = re.compile(r"F-22c215: (\w+) so far: (\d+) begun to .*?, (\d+) of them to a place never in its sight; (\d+) by its own hand, (\d+) told or kept from before, (\d+) not judged \(tick (\d+)\)(.*)")
WHAT = ("begun", "never in sight", "by its own hand", "told or kept", "not judged")

if __name__ == "__main__":
    for run in sys.argv[1:]:
        total, players = [0] * 5, 0
        for path in sorted(Path(run).glob("*/console.txt")):
            last, finds = {}, {}
            for line in open(path, errors="replace"):
                m = LINE.search(line)
                if m:
                    last[m[1]] = [int(x) for x in m.group(2, 3, 4, 5, 6)]
                    if m[8].strip():
                        finds.setdefault(m[1], []).append((int(m[7]), m[8].strip(" :\n")))
            for who, sums in last.items():
                players += 1
                total = [a + b for a, b in zip(total, sums)]
                print(path.parent.name, who, dict(zip(WHAT, sums)))
            for who, found in finds.items():
                for tick, places in found:
                    print("   a find:", path.parent.name, who, tick, places)
        print(run, players, "players with the line;", dict(zip(WHAT, total)) if players else "no line: not judged")
