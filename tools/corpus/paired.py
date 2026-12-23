"""The paired corpus gate's judge (F-27a12): a branch's whole-corpus runs against main's, made in the same gate.

usage: paired.py first   --branch XML ... --main XML ... [--out FILE]
       paired.py look    --branch XML ... --main XML ... [--out FILE]
       paired.py verdict --branch XML ... --main XML ... [--alone-branch XML ...] [--alone-main XML ...] [--out FILE]

Each XML is one `runCorpus` run's report with its log beside it (results-N.log or .log.gz), the same number a side.
- first: after three runs a side, whether three more a side are needed. It never blocks.
- look: over every run made, the single scenes to run alone on both sides.
- verdict: over every run made, whether the gate stops the branch. Exit 0 passes, 1 stops, 2 cannot be judged.

The stratified test. Were the branch no different, which of a scene's runs were the branch's would be chance: of a scene's
T failures over n runs a side, the branch's share is hypergeometric. The shares are added over all scenes, exactly, and p is
the chance of the branch having as many failures as it had, or more. A scene that never fails or always fails says nothing;
one that fails sometimes counts. Death kinds take the same test, on that kind's deaths alone.

The thresholds are fixed from resampled runs (docs/evidence/F-27a12.md) and are not moved after a paired run.
"""
import argparse
import collections
import json
import random
import sys
import xml.etree.ElementTree as ET
from math import comb
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import death_count  # noqa: E402

ALL_P = 0.03          # all scenes together
KIND_P = 0.02         # the worst death kind, its p times the number of kinds that killed on either side
# Not stopped, but sent for a read (F-27a12): never a refusal.
READ_P = 0.35         # a death kind this unlikely
ZOMBIES_READ = 41.0   # or this many zombie deaths a run, on the mean: main's own is 38.3 over six runs on F-27a10's replay.
#                       Refresh it from main's own runs in later gates (baseline.json is not read here). With READ_P, 18% of harmless gates have deaths to read.
READ_SCENES = 8       # how many scenes a death kind's read names
ALONE_READ = 4        # a scene run alone that fails this many more times than main's
TOP_UP_ALL = 0.25     # after three a side: three more when either is this unclear
TOP_UP_KIND = 0.30
ALONE_RUNS = 10       # a single scene's runs alone, a side
ALONE_P = 0.01
SPLITS = 200
KINDS = [k for k, _ in death_count.KINDS] + ["lava", "other"]


def excess(runs):
    """How many more runs a scene must fail on the branch than on main to be run alone: half of a side's, rounded up."""
    return (runs + 1) // 2


def stratified(branch, main, runs):
    """One-sided exact p of the branch's failures, given each scene's total. branch and main: failures by scene, same order."""
    totals = collections.Counter()
    seen = 0
    for b, m in zip(branch, main):
        if 0 < b + m < 2 * runs:
            totals[b + m] += 1
            seen += b
    dist, low = [1.0], 0
    for total, scenes in totals.items():
        least, most = max(0, total - runs), min(runs, total)
        share = [comb(runs, k) * comb(runs, total - k) / comb(2 * runs, total) for k in range(least, most + 1)]
        for _ in range(scenes):
            made = [0.0] * (len(dist) + len(share) - 1)
            for i, a in enumerate(dist):
                for j, c in enumerate(share):
                    made[i + j] += a * c
            dist, low = made, low + least
    return min(1.0, sum(dist[max(0, seen - low):]))


def fisher(branch, main, runs):
    """One-sided exact p for one scene."""
    total = branch + main
    return sum(comb(runs, k) * comb(runs, total - k) for k in range(branch, min(runs, total) + 1)) / comb(2 * runs, total)


def outcomes(path):
    """scene -> "pass", or how it failed: its death's kind in this run, "stuck" when it failed without a death."""
    out = {}
    for case in ET.parse(path).getroot().iter("testcase"):
        name = case.get("name") or ""
        name = name[len("corpus."):] if name.startswith("corpus.") else name
        if not name.startswith("spacer."):
            out[name] = "pass" if case.find("failure") is None and case.find("error") is None else "stuck"
    found = death_count.actual(str(path))
    if found is None:
        raise SystemExit(f"{path}: no log beside it")
    for scene, _, message, _ in found[1]:
        if message and out.get(scene) == "stuck":
            out[scene] = death_count.kind(message)
    return out


class Sides:
    def __init__(self, branch, main):
        if len(branch) != len(main) or not branch:
            raise Unjudged(f"the sides have {len(branch)} and {len(main)} runs")
        self.runs = len(branch)
        on_branch, on_main = set().union(*branch), set().union(*main)
        self.scenes = sorted(on_branch & on_main)
        self.only = {"branch": sorted(on_branch - on_main), "main": sorted(on_main - on_branch)}
        if not self.scenes:
            raise Unjudged("no scene is on both sides")
        # A scene with no result in a run failed there, as report.py has it.
        self.branch = [[r.get(s, "stuck") for r in branch] for s in self.scenes]
        self.main = [[r.get(s, "stuck") for r in main] for s in self.scenes]

    def count(self, side, what=None):
        return [sum(o != "pass" if what is None else o == what for o in row) for row in side]

    def all_p(self):
        return stratified(self.count(self.branch), self.count(self.main), self.runs)

    def kinds(self):
        """kind -> (branch's deaths, main's, p times the number of kinds that killed on either side)"""
        found = {k: (self.count(self.branch, k), self.count(self.main, k)) for k in KINDS}
        seen = sum(1 for b, m in found.values() if sum(b) + sum(m))
        return {k: (sum(b), sum(m), min(1.0, stratified(b, m, self.runs) * max(1, seen))) for k, (b, m) in found.items()}

    def alone(self):
        b, m = self.count(self.branch), self.count(self.main)
        return [s for s, x, y in zip(self.scenes, b, m) if x - y >= excess(self.runs) and y <= self.runs // 3]


class Unjudged(Exception):
    pass


def splits(runs, times, seed=1):
    """One commit against itself: how many of `times` random splits of its own runs the rules over all scenes and over kinds stop."""
    rng, stopped = random.Random(seed), 0
    for _ in range(times):
        picked = rng.sample(runs, 12)
        a, b = picked[:6], picked[6:]
        sides = Sides(a[:3], b[:3])
        if first(sides)[0]:
            sides = Sides(a, b)
        stopped += bool(verdict(sides, {})[0])
    return stopped


def first(sides):
    kind, (_, _, p) = min(sides.kinds().items(), key=lambda kv: kv[1][2])
    whole = sides.all_p()
    return whole <= TOP_UP_ALL or p <= TOP_UP_KIND, whole, kind, p


def alone_results(scenes, branch, main):
    """scene -> (branch's failures, main's, p), each side exactly ALONE_RUNS runs of it."""
    out = {}
    for s in scenes:
        b, m = ([r[s] for r in side if s in r] for side in (branch, main))
        if len(b) != ALONE_RUNS or len(m) != ALONE_RUNS:
            raise Unjudged(f"{s} has {len(b)} and {len(m)} runs alone, not {ALONE_RUNS} a side")
        x, y = sum(o != "pass" for o in b), sum(o != "pass" for o in m)
        out[s] = (x, y, fisher(x, y, ALONE_RUNS))
    return out


def verdict(sides, alone):
    whole, kinds = sides.all_p(), sides.kinds()
    stops = []
    if whole <= ALL_P:
        stops.append(f"all scenes together, p = {whole:.3f}")
    stops += [f"{k} deaths, {b} against {m}, corrected p = {p:.3f}" for k, (b, m, p) in kinds.items() if p <= KIND_P]
    stops += [f"{s}, {b} against {m} of {ALONE_RUNS} alone, p = {p:.4f}" for s, (b, m, p) in alone.items() if p <= ALONE_P]
    return stops, whole, kinds


def reads(sides, kinds, alone):
    """What a gate not stopped is sent to be read: death kinds, and scenes by name."""
    out = []
    for k, (b, m, p) in kinds.items():
        why = [f"corrected p = {p:.3f}, read at {READ_P}"] if p <= READ_P else []
        if k == "zombie" and b / sides.runs > ZOMBIES_READ:
            why.append(f"{b / sides.runs:.1f} a run, read over {ZOMBIES_READ}")
        if why:
            more = sorted(((x - y, n, x, y) for n, x, y in zip(sides.scenes, sides.count(sides.branch, k), sides.count(sides.main, k)) if x > y), reverse=True)
            where = ", ".join(f"{n} {x} against {y}" for _, n, x, y in more[:READ_SCENES])
            out.append(f"the {k} deaths, {b} against {m} ({'; '.join(why)}). Most of the rise, of {sides.runs} runs: {where or 'no scene has more'}")
    return out + [f"{s}, {b} against {m} of {ALONE_RUNS} alone" for s, (b, m, _) in alone.items() if b - m >= ALONE_READ]


def page(sides, alone):
    stops, whole, kinds = verdict(sides, alone)
    b, m = sum(sides.count(sides.branch)), sum(sides.count(sides.main))
    lines = [f"# Paired corpus gate: {'stops the branch' if stops else 'passes'}", "",
             f"{sides.runs} runs a side, {len(sides.scenes)} scenes on both.", ""]
    lines += [f"- Stopped by {s}." for s in stops] or ["- Nothing over a threshold."]
    if not stops:
        lines += [f"- To read: {r}." for r in reads(sides, kinds, alone)]
    if not stops:
        lines += ["", "**A pass says \"no broad harm\" and nothing more:** it finds about ten more failing scenes a run nine times in ten, and "
                  "misses half that more often than not. Fixtures and a reading of the change stay as they are."]
    lines += ["", f"**All scenes:** {b / sides.runs:.1f} failing a run on the branch, {m / sides.runs:.1f} on main, "
              f"p = {whole:.3f} (stops at {ALL_P}).", "", "| Death kind | Branch, all runs | Main | Corrected p |", "|---|---|---|---|"]
    lines += [f"| {k} | {x} | {y} | {p:.3f} |" for k, (x, y, p) in kinds.items() if x + y]
    lines += ["", f"A kind stops at {KIND_P}, its p already times the {sum(1 for x, y, _ in kinds.values() if x + y)} kinds here.", ""]
    if alone:
        lines += [f"| Scene run alone, {ALONE_RUNS} a side | Branch failed | Main failed | p (stops at {ALONE_P}) |", "|---|---|---|---|"]
        lines += [f"| {s} | {x} | {y} | {p:.4f} |" for s, (x, y, p) in alone.items()]
    else:
        lines.append("No scene failed enough more on the branch to be run alone.")
    if sides.runs >= 12:
        for name, side in (("this side", 0), ("the other side", 1)):
            runs = [{s: rows[i] for s, rows in zip(sides.scenes, (sides.branch, sides.main)[side])} for i in range(sides.runs)]
            lines += ["", f"{name[0].upper()}{name[1:]} against itself: {splits(runs, SPLITS)} of {SPLITS} random splits of its runs, 3 and then 6 a side, "
                      "would have been stopped by the rules over all scenes and kinds. The splits share runs, so this is a check, not an exact rate."]
    for side, only in sides.only.items():
        if only:
            lines += ["", f"Not judged, on {side} only: {', '.join(only)}"]
    if stops:
        lines += ["", "To clear an alarm: show that the scenes where the change acted cannot account for the excess. That it looks like noise is not enough."]
    return "\n".join(lines) + "\n", not stops


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("step", choices=["first", "look", "verdict"])
    for name in ("branch", "main", "alone-branch", "alone-main"):
        parser.add_argument("--" + name, nargs="*", type=Path, default=[])
    parser.add_argument("--out", type=Path)
    args = parser.parse_args()
    try:
        sides = Sides([outcomes(p) for p in args.branch], [outcomes(p) for p in args.main])
        if args.step == "first":
            more, whole, kind, p = first(sides)
            text, code = json.dumps({"more": more, "all_p": round(whole, 4), "kind": kind, "kind_p": round(p, 4)}) + "\n", 0
        elif args.step == "look":
            text, code = json.dumps(sides.alone()) + "\n", 0
        else:
            alone = alone_results(sides.alone(), [outcomes(p) for p in args.alone_branch], [outcomes(p) for p in args.alone_main])
            text, passed = page(sides, alone)
            code = 0 if passed else 1
    except Unjudged as why:
        text, code = f"# Paired corpus gate: cannot be judged\n\n{why}\n", 2
    print(text, end="")
    if args.out:
        args.out.write_text(text, encoding="utf-8")
    sys.exit(code)


if __name__ == "__main__":
    main()
