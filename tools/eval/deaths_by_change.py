#!/usr/bin/env python3
"""Each death of a batch of whole games against the conditions of the changes in hand, by script.

    python3 -I tools/eval/deaths_by_change.py DIR [--csv OUT.csv]

DIR holds one folder a seed as an e40-seed artifact unpacks (SEED/SEED/console.txt, or SEED/console.txt), or SEED.gz files of the
consoles alone. A condition met says that the change would have had something to say there, not that the player would have lived.

  herds   #914        its errand was "hurt and out of food", and it had gone for an animal within 256 blocks of the place before
  plan    F-25c6k30   the same step stopped for a mob, a hoglin or a block it is stuck in, twice or more, and no answer to it given
  pearl   #1001       a pearl hunt's enderman fight begun under 16 health in its last minute
  cube    #812        a magma cube fight begun with none within 8 in its last minute
  magma   #995        the floor killed it
  stair   #925        a stair's step ended without landing in its last ten seconds
  fall    F-25c6n21   in the Nether it came down four or more onto lava, magma or its feet within three seconds of a fortress search's step, and died within a minute
  water   #929 etc.   it drowned, or its step was one out of the water

fall and water name a kind of death, not a condition: read those by hand. Ticks between two known ones are reckoned by lines.
"""
import argparse, bisect, collections, csv, glob, gzip, math, os, re, sys

NAMES = ("Kindred", "Sol", "Echo")
RULES = ("herds", "plan", "pearl", "cube", "magma", "stair", "fall", "water")
MINUTE, HERD, FALLING = 1200, 256, 60
OWN = re.compile(r"^(?:F-25c6j8: )?(%s)[: ](.*)" % "|".join(NAMES))
DIED = re.compile(r"died at (-?\d+), (-?\d+), (-?\d+): (.*?) \(tick (\d+), (.*)\)$")
GOAL = re.compile(r"goal at (-?\d+) (-?\d+) (-?\d+): (.*)")
STOP = re.compile(r"native_\w+ CANCELLED: (A hostile mob is attacking; fight back first|A hoglin is after it; out of its reach first|"
                  r"Stuck in a wall; dig out first)[^\[]*\[(.*)\]")
FIGHT = re.compile(r"fight starts with (\w+): health ([\d.]+).*?mobs within 8 (none|\{.*?\})")
ANSWER = re.compile(r"fight starts with|goal at .*(?:fight back|Fight |Back off|Take cover|Run from|Hole up|Dig out of)")
REACT = re.compile(r"fight back|Take cover|[Bb]ack off|Fight |outmatched")


def lines(path):
    opener = gzip.open if path.endswith(".gz") else open
    with opener(path, "rt", errors="replace") as f:
        for line in f:
            yield re.sub(r"^\[[\d:]+\] \[[^\]]*\]: ?", "", line.rstrip("\n"))


def clock(log):
    """Line numbers and ticks known for certain, both rising."""
    at, ticks = [], []
    for i, line in enumerate(log):
        m = re.search(r"asked again at tick (\d+)", line) or re.search(r" died at .*\(tick (\d+)", line)
        if m and (not ticks or int(m[1]) >= ticks[-1]):
            at.append(i)
            ticks.append(int(m[1]))
    return at, ticks


def tick_of(i, at, ticks):
    k = bisect.bisect(at, i)
    if not at:
        return 0
    if k == 0:
        return ticks[0]
    if k == len(at):
        return ticks[-1]
    return int(ticks[k - 1] + (ticks[k] - ticks[k - 1]) * (i - at[k - 1]) / max(1, at[k] - at[k - 1]))


def read(log, seed):
    at, ticks = clock(log)
    who = {n: dict(errand="", hunts=[], stops=(None, 0, 0), pearl=-9e9, pearl_low=None, cube=None, stair=-9e9, fell=None, high=[], nether=False) for n in NAMES}
    out = []
    for i, line in enumerate(log):
        m = OWN.match(line)
        if not m:
            continue
        s, q = who[m[1]], m[2]
        now = tick_of(i, at, ticks)
        g = GOAL.match(q)
        if g:
            here, label = tuple(map(int, g.groups()[:3])), g[4]
            if not REACT.search(label):
                s["errand"] = label
            if re.search(r"(Approach|Hunt) (cow|pig|sheep|chicken|rabbit)", label) and not s["nether"]:
                s["hunts"].append(here)
            if "its pearl" in label:
                s["pearl"] = now
            if s["nether"]:
                s["high"] = [h for h in s["high"] if now - h[0] <= 100] + [(now, here[1], "for a fortress" in label)]
        # It landed: on or in lava or magma, or hurt by the fall itself.
        down = re.match(r"hazard spell at -?\d+, (-?\d+), -?\d+ in the_nether.*saw (?:lava|magma_block) (?:at its|under)", q) \
            or re.match(r"hurt fast: .*by (?:[^;]*, )?fall [\d.]+.*at -?\d+, (-?\d+), -?\d+ in the_nether", q)
        if down and s["nether"]:
            high = [h for h in s["high"] if now - h[0] <= FALLING]
            top = max((h[1] for h in high), default=-999) - int(down[1])
            if top >= 4 and any(h[2] for h in high) and not (s["fell"] and now - s["fell"][0] < 60):
                s["fell"] = (now, top)
        x = STOP.match(q)
        if x:
            step = re.sub(r"-?\d+", "#", x[2])
            same = s["stops"][0] == step and now - s["stops"][2] < 400
            s["stops"] = (step, s["stops"][1] + 1 if same else 1, now)
        elif ANSWER.match(q):
            s["stops"] = (None, 0, 0)
        f = FIGHT.match(q)
        if f and f[1] == "enderman" and now - s["pearl"] <= MINUTE and float(f[2]) < 16:
            s["pearl_low"] = (now, float(f[2]))
        if f and f[1] == "magma_cube" and f[3] == "none":
            s["cube"] = (now, float(f[2]))
        if "ended unlanded" in q:
            s["stair"] = now
        w = re.match(r"steps through the portal from (\w+)", q)
        if w:
            s["nether"], s["high"] = w[1] == "overworld", []
        d = DIED.match(q)
        if not d:
            continue
        spot, words, t = tuple(map(int, d.groups()[:3])), d[4].replace(m[1] + " ", "", 1), int(d[5])
        met = {}
        near = min((math.dist(spot, h) for h in s["hunts"]), default=None)
        if "hurt and out of food" in s["errand"] and near is not None and near <= HERD:
            met["herds"] = "an animal gone for %d off" % near
        if s["stops"][1] >= 2 and t - s["stops"][2] < 400:
            met["plan"] = "%d stops of '%s'" % (s["stops"][1], s["stops"][0][:40])
        if s["pearl_low"] and t - s["pearl_low"][0] <= MINUTE:
            met["pearl"] = "begun at %.1f health" % s["pearl_low"][1]
        if s["cube"] and t - s["cube"][0] <= MINUTE and s["nether"]:
            met["cube"] = "begun at %.1f health" % s["cube"][1]
        if "floor was lava" in words:
            met["magma"] = "on magma"
        if t - s["stair"] <= 200:
            met["stair"] = "a step unlanded"
        if s["fell"] and t - s["fell"][0] <= MINUTE and s["nether"]:
            met["fall"] = "%d down" % s["fell"][1]
        if "drown" in words.lower() or re.search(r"out of the water|in deep water", s["errand"]) and "hurt" not in s["errand"]:
            met["water"] = s["errand"][:50]
        armour = re.search(r"armour (\d+)", d[6])
        out.append(dict(seed=seed, player=m[1], tick=t, at="%d %d %d" % spot, death=words, nether=s["nether"], armour=armour[1] if armour else "",
                        errand=s["errand"][:90], met=met))
        for key, value in dict(errand="", stops=(None, 0, 0), pearl=-9e9, pearl_low=None, cube=None, stair=-9e9, fell=None, high=[], nether=False).items():
            s[key] = value
    return out


def consoles(folder):
    for path in sorted(glob.glob(os.path.join(folder, "*.gz"))):
        yield os.path.basename(path)[:-3], path
    for path in sorted(glob.glob(os.path.join(folder, "*", "console.txt")) + glob.glob(os.path.join(folder, "*", "*", "console.txt"))):
        yield os.path.basename(os.path.dirname(path)), path


def main():
    p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    p.add_argument("folder")
    p.add_argument("--csv")
    a = p.parse_args()
    deaths = [d for seed, path in consoles(a.folder) for d in read(list(lines(path)), seed)]
    if not deaths:
        sys.exit("no deaths read in " + a.folder)
    count = collections.Counter(r for d in deaths for r in d["met"])
    print("%d deaths; %s; none met %d" % (len(deaths), ", ".join("%s %d" % (r, count[r]) for r in RULES), sum(not d["met"] for d in deaths)))
    if a.csv:
        with open(a.csv, "w", newline="") as f:
            w = csv.writer(f)
            w.writerow(["seed", "player", "tick", "at", "nether", "armour", "death", "errand", *RULES])
            for d in deaths:
                w.writerow([d["seed"], d["player"], d["tick"], d["at"], "yes" if d["nether"] else "", d["armour"], d["death"], d["errand"], *(d["met"].get(r, "") for r in RULES)])


if __name__ == "__main__":
    main()
