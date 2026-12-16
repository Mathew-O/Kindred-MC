"""The fleet's gate death counter (F-25c4do2; the one counter for every gate's death bar).

Input: one corpus run's JUnit XML (the gate's results-N.xml, or a main run's main-N.xml).
Counts one death per testcase whose failure message reads `died again, as it did (<death message>)`,
i.e. a scene whose recorded death came back. It does not count every `died at` line in a server
log (a scene can die more than once, and logs are not always shared). "no progress for ... ticks"
in the parentheses is not a death and is excluded. The kind comes from the vanilla death message,
lava first, so "tried to swim in lava to escape Zombie" is lava.

Usage: python3 -I death_count.py RUN.xml [RUN.xml ...]   (prints one line per file, then a table)
Bar (as LEAD set it): lava mean <= main's mean; every other kind's mean <= main's worst run.
"""
import re, sys, collections, xml.etree.ElementTree as ET

KINDS = [("creeper", ["creeper"]), ("skeleton", ["skeleton", "stray"]), ("zombie", ["zombie"]),
         ("spider", ["spider"]), ("drowned", ["drowned"]), ("fall", ["fell", "hit the ground"]),
         ("slime", ["slime"]), ("warden", ["warden"]), ("witch", ["witch"])]
DEATH = re.compile(r"died again, as it did \((.*)\)")


def kind(message):
    low = message.lower()
    if "lava" in low:
        return "lava"
    for name, words in KINDS:
        if any(w in low for w in words):
            return name
    return "other"


def count(path):
    kinds = collections.Counter()
    for case in ET.parse(path).getroot().iter("testcase"):
        for failure in case.findall("failure"):
            m = DEATH.search(failure.get("message") or "")
            if m and "no progress" not in m.group(1):
                kinds[kind(m.group(1))] += 1
                break
    return kinds


if __name__ == "__main__":
    runs = [(p, count(p)) for p in sys.argv[1:]]
    for p, c in runs:
        print(f"{p}: total {sum(c.values())} " + " ".join(f"{k}={n}" for k, n in sorted(c.items())))
    names = sorted(set().union(*(c for _, c in runs)), key=lambda k: -sum(c[k] for _, c in runs))
    print("kind\t" + "\t".join(p.rsplit("/", 1)[-1] for p, _ in runs))
    for k in names:
        print(k + "\t" + "\t".join(str(c[k]) for _, c in runs))
