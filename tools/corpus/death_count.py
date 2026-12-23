"""The fleet's gate death counter (F-25c4do2; F-27a8): the one counter for every gate's death bar.

Input: one corpus run's JUnit XML (the gate's results-N.xml, or a main run's), and beside it, when there is one, that run's
server log (results-N.log or results-N.log.gz).

Recorded (as before F-27a8): one death per testcase whose failure message reads `died again, as it did (<death message>)`,
its kind taken from that message: the scene's RECORDED death, the one the replay was made from. "no progress for ... ticks"
in the parentheses is not a death and is excluded.

Actual (F-27a8): for each of those testcases, the death in THIS run: the scene's own player is the one that logged in
within NEAR blocks of where the scene was placed, after it was placed ("Corpus scene <id> placed at x, y, z"); its first
"<name> died at x, y, z: <message> (tick" line after that is the run's death, and its kind is taken from that message. A
scene whose player has no such line (it timed out, or failed some other way) is counted as no death, and listed. A
scene whose player died more than once is counted once, by its first death, and its count of deaths is listed.
Recorded counted a scene slain by a zombie as a fall when its recording was a fall (e40a15-dbf4e5c-505-kindred-38374 in
F-25c6n's gate, run 2), so the bar's kinds were the recordings', not what died.

The kind of a death message: lava first ("tried to swim in lava to escape Zombie" is lava), then the first of KINDS whose
word it holds, else "other". A magma block's "discovered the floor was lava" is lava by that rule. A warden's sonic boom kills with "was obliterated by a sonically-charged shriek", which names
no warden: that is a warden death (F-27a10, the lead's ruling; it had been counted other).
The Nether's are named since 2026-12-23, as KINDS below has them (F-27a12). They had been "other", the wither skeleton a skeleton and
the zombified piglin a zombie, and drowned and water had been one.

Usage: python3 -I death_count.py RUN.xml [RUN.xml ...]
  prints, for each run, its recorded and actual counts; then a table of each kind by run, recorded and actual; then the
  scenes counted as no death, and those whose actual kind is not their recorded one. A run with no log beside it has no
  actual count (shown as "-").
Bar (as LEAD set it): lava mean <= main's mean; every other kind's mean <= main's worst run. Until LEAD refreshes the bar
from actual counts, a gate is judged on recorded and reports both.

The bar for a gate on main 262cc554 (train 60) or later (2026-12-23, the lead's ruling; docs/evidence/F-27a10.md), from ACTUAL counts over nine
runs on two builds, each kind's worst run, lava the highest three-run mean; the mean of a branch's three runs is held to each:
  zombie 42, skeleton 25, drowned 14, spider 6, creeper 3, fall 3, other 4, warden 1, witch 2, slime 0, lava mean 7.67.
That is without e40c12's 16 Nether scenes. For a branch that has them (from the change that brought them on), lava's mean is 10.0 and:
  piglin 3, hoglin 2, blaze 1, magma cube 1, burning 2; they rest on three runs. The rest as above.
No gate ever used those five: the scenes reached main in the same train as the paired gate (F-27a12), which reads no caps, so every gate
with the 16 scenes is a paired one. They were counted under other names than KINDS has: a blaze's deaths and burning are both fire here.

The bar on F-27a10's replay, for a gate on an older main (stone under an Overworld scene's lowest layer; for gates whose branch and main both have it),
by the same rule as the 2026-12-21 bar below, from ACTUAL counts over six Actions runs, all on main 5395c9f0 plus F-27a10
(runs 51054637434 and 51079454790, three each):
  zombie 42, skeleton 25, drowned 13, spider 3, creeper 3, fall 3, other 4, warden 1, witch 2, slime 0, lava mean 7.67.
Drowned's 13 is the mob's deaths and water's added together, which were one kind when it was made: read their sum against it.
Fall's 3, other's 4 and witch's 2 each rest on one run of the six: a gate whose fall count is over 1, other over 3 or witch
over 1 (the next-highest runs) still gets the 10 s by-step check, even under the cap. No other kind does: zombie's 42 is now
reached by two runs.

Which run of main to compare a gate with (2026-12-22, the lead's word):
  - A branch on main 262cc554 (train 60) or later: run 51193824499, three runs of ec3e0422, which is 262cc554 plus 16 new e40c12 Nether
    scenes and no other change. Read the older scenes alone against the caps above: the 16 would raise lava, fall and other for no fault.
    For a branch that has the 16 as well, read all 488 against the caps that go with them.
  - The six runs above are main from before train 59's own code (5395c9f0 and F-27a10). They fit the ground of a gate on train 59 or later,
    and not what train 59 or 60 did to play.
  - Not a gate from before F-27a10: against one, four scenes go from 0 of 15 failing to 4 of 4 with no fault of the branch
    (f29e-on-4h-31102026-kindred-216171; in factions-110-d5057a4-110, kindred-254029, sol-187246 and sol-21363).

The bar from 2026-12-21, for the replay before F-27a10 (F-22c69; for gates started after it landed; gates in flight report
both bars), from ACTUAL counts over six Actions runs of main (bf66596f, run 50688132713, and 33e90117, run 50699725093, three each): each kind's cap is
its worst run of the six, lava the higher of the two three-run means, a kind seen in none of the six 0:
  zombie 42, skeleton 22, drowned 10, spider 8, creeper 5, fall 2, other 1, warden 1, witch 1, slime 1, lava mean 7.0.
Spider's 8 and zombie's 42 each rest on one run of the six: a gate whose spider count is over 4, or zombie count over 41
(the next-highest runs), still gets the 10 s by-step check, even under the cap.
"""
import collections
import gzip
import os
import re
import sys
import xml.etree.ElementTree as ET

# In order, the most exact name first. The Nether's (F-27a12, the lead's word) had all been other, the wither skeleton a skeleton:
# - wither: a wither skeleton, and what its blow leaves ("withered away"), one danger; the Wither and its skulls too.
# - zombified piglin: neither a zombie nor a piglin; it fights only once provoked, with every other near it.
# - piglin, the brute with it; hoglin, the zoglin with it; magma cube, not a slime.
# - drowned, the mob, and water, which had been one: a message names the mob after by, due to, escape or fighting. They need
#   different fixes, and either could hide a rise in the other (F-27a12).
# - fire, last, so a player that burned while fighting a zombie is still a zombie's: flames, and a blaze's or a ghast's fireball.
KINDS = [("wither", ["wither"]), ("zombified piglin", ["zombified piglin"]), ("piglin", ["piglin"]), ("hoglin", ["hoglin", "zoglin"]),
         ("magma cube", ["magma cube"]),
         ("creeper", ["creeper"]), ("skeleton", ["skeleton", "stray"]), ("zombie", ["zombie"]),
         ("spider", ["spider"]), ("drowned", ["by drowned", "to drowned", "escape drowned", "fighting drowned"]), ("water", ["drowned"]), ("fall", ["fell", "hit the ground"]),
         ("slime", ["slime"]), ("warden", ["warden", "sonically-charged shriek"]), ("witch", ["witch"]),
         ("fire", ["burned to", "went up in flames", "walked into fire", "fireballed", "blaze", "ghast"])]
DEATH = re.compile(r"died again, as it did \((.*)\)")
AT = re.compile(r"^\((-?\d+), (-?\d+), (-?\d+)\)")
PLACED = re.compile(r"Corpus scene (\S+) placed at (-?\d+), (-?\d+), (-?\d+)")
# Its position as the server prints a double: past 10,000,000 in E notation ("1.14402315E7", F-25c6n's gate run 3).
NUMBER = r"-?[\d.]+(?:E-?\d+)?"
LOGIN = re.compile(r"\(Minecraft\) (\S+)\[Kindred native player\] logged in with entity id \d+ at \((" + NUMBER + "), (" + NUMBER + "), (" + NUMBER + r")\)")
DIED = re.compile(r"\(Kindred\) (\S+) died at -?\d+, -?\d+, -?\d+: (.*?) \(tick ")
# How far from where its scene was placed a scene's player logs in: 16 and 16 in the gate's logs (F-27a8), 48 for room.
NEAR = 48


def kind(message):
    low = message.lower()
    if "lava" in low:
        return "lava"
    for name, words in KINDS:
        if any(w in low for w in words):
            return name
    return "other"


def recorded(path):
    """The testcases counted as a death, in file order: (name, recorded message, (x, z) placed or None)."""
    out = []
    for case in ET.parse(path).getroot().iter("testcase"):
        for failure in case.findall("failure"):
            message = failure.get("message") or ""
            m = DEATH.search(message)
            if m and "no progress" not in m.group(1):
                at = AT.match(message.strip())
                out.append((case.get("name"), m.group(1), (int(at.group(1)), int(at.group(3))) if at else None))
                break
    return out


def count(path):
    """The recorded count by kind (before F-27a8, the only count)."""
    return collections.Counter(kind(message) for _, message, _ in recorded(path))


def log_beside(path):
    """The run's log beside its XML: results-N.log or results-N.log.gz; None if there is none."""
    stem = path[:-4] if path.endswith(".xml") else path
    for candidate in (stem + ".log", stem + ".log.gz"):
        if os.path.exists(candidate):
            return candidate
    return None


def read_lines(path):
    opener = gzip.open if path.endswith(".gz") else open
    with opener(path, "rt", encoding="utf-8", errors="replace") as f:
        return f.read().splitlines()


def deaths_by_scene(lines):
    """Each scene's deaths in the run, from its log: scene id -> [death message, ...], first first."""
    placements, logins, died = [], [], collections.defaultdict(list)
    for i, line in enumerate(lines):
        m = PLACED.search(line)
        if m:
            placements.append((i, m.group(1), int(m.group(2)), int(m.group(4))))
            continue
        m = LOGIN.search(line)
        if m:
            logins.append((i, m.group(1), float(m.group(2)), float(m.group(4))))
            continue
        m = DIED.search(line)
        if m:
            died[m.group(1)].append((i, m.group(2)))
    out = {}
    for n, (i, scene, x, z) in enumerate(placements):
        # The player that logged in nearest after it was placed, before another scene was placed on the same spot.
        later = [p for p in placements[n + 1:] if abs(p[2] - x) < NEAR and abs(p[3] - z) < NEAR]
        until = later[0][0] if later else len(lines)
        names = {name for (j, name, lx, lz) in logins if i < j < until and abs(lx - x) < NEAR and abs(lz - z) < NEAR}
        out[scene] = [message for j, message in sorted((j, message) for name in names for (j, message) in died[name] if i < j < until)]
    return out


def actual(path, lines=None):
    """The run's own deaths for the testcases counted as a death: (Counter of actual kinds, [(scene, recorded, actual
    message or None, number of deaths)]). None if the run has no log."""
    if lines is None:
        log = log_beside(path)
        if log is None:
            return None
        lines = read_lines(log)
    by_scene = deaths_by_scene(lines)
    kinds, rows = collections.Counter(), []
    for name, message, _ in recorded(path):
        scene = name.split(".", 1)[1] if name.startswith("corpus.") else name
        if scene.startswith("spacer."):
            scene = scene[len("spacer."):]
        deaths = by_scene.get(scene, [])
        if deaths:
            kinds[kind(deaths[0])] += 1
        rows.append((scene, message, deaths[0] if deaths else None, len(deaths)))
    return kinds, rows


def report(paths, out=sys.stdout):
    runs = []
    for p in paths:
        rec = count(p)
        act = actual(p)
        runs.append((p, rec, act))
        line = f"{p}: recorded total {sum(rec.values())} " + " ".join(f"{k}={n}" for k, n in sorted(rec.items()))
        if act is not None:
            line += f"; actual total {sum(act[0].values())} " + " ".join(f"{k}={n}" for k, n in sorted(act[0].items()))
        print(line, file=out)
    every = set()
    for _, rec, act in runs:
        every |= set(rec)
        if act is not None:
            every |= set(act[0])
    names = sorted(every, key=lambda k: (-sum(rec[k] for _, rec, _ in runs), k))
    heads = [p.rsplit("/", 1)[-1] for p, _, _ in runs]
    print("kind\t" + "\t".join(f"{h} recorded\t{h} actual" for h in heads), file=out)
    for k in names:
        cells = []
        for _, rec, act in runs:
            cells += [str(rec[k]), "-" if act is None else str(act[0][k])]
        print(k + "\t" + "\t".join(cells), file=out)
    for p, _, act in runs:
        if act is None:
            continue
        for scene, message, death, n in act[1]:
            if death is None:
                print(f"no death: {p.rsplit('/', 1)[-1]} {scene} (recorded {kind(message)}: {message})", file=out)
            elif kind(death) != kind(message) or n > 1:
                print(f"differs: {p.rsplit('/', 1)[-1]} {scene} recorded {kind(message)} ({message}); "
                      f"actual {kind(death)} ({death}){'; died ' + str(n) + ' times' if n > 1 else ''}", file=out)


if __name__ == "__main__":
    report(sys.argv[1:])
