#!/usr/bin/env python3
"""Score the simulator's own verdict on stuck spells against one or more sets of native labels, beside two older readings.

usage: spell_verdict.py REPORT --labels NAME=FILE [NAME=FILE ...] [--resamples N]

REPORT is the Java simulator's report.json; a label FILE holds {"scenes": {scene: pass | fail | intermittent}}, as
tools/corpus/baseline.json does. Three readings of the same play, each against each set of labels:

  lives        alive at the end: what was scored before the simulator had a verdict of its own on a spell
  out only     out of its 8 blocks for half its time, a gain not counted (its GAINED read as failed unless it was out as well)
  own verdict  out, or a gain of its goal's before any death, as the native replay judges

"out only" is not in a report that has gains, so it is read from an older report given with --before. Intervals draw whole
seeds again. The scenes are old ones the simulator's rules were tuned on: not held out.
"""
import argparse
import json
from collections import Counter
from pathlib import Path

from cohort_score import SCENE, balanced, interval

PASSES = ("OUT", "GAINED", "ALIVE")


def read(scenes, labels, passes):
    rows = []
    for scene, s in sorted(scenes.items()):
        if s["kind"] == "spell" and labels.get(scene) in ("pass", "fail"):
            named = SCENE.search(scene)
            rows.append({"scene": scene, "seed": named[1] if named else scene, "game": labels[scene], "sim_pass": passes(s)})
    return rows


def told(rows, resamples):
    failures = [r for r in rows if r["game"] == "fail"]
    wins = [r for r in rows if r["game"] == "pass"]
    caught, passed = sum(not r["sim_pass"] for r in failures), sum(r["sim_pass"] for r in wins)
    bal = balanced([len(failures), caught, len(wins), passed])
    return {"scenes": len(rows), "failures_caught": "%d of %d" % (caught, len(failures)), "passes_called_pass": "%d of %d" % (passed, len(wins)),
            "agree": "%d of %d" % (caught + passed, len(rows)), "majority": max(len(failures), len(wins)),
            "balanced_accuracy": None if bal is None else round(bal, 3), "balanced_accuracy_95": interval(rows, resamples) if bal is not None else None}


def main():
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ap.add_argument("report", type=Path)
    ap.add_argument("--before", type=Path, help="a report of the same plays from before gains were read")
    ap.add_argument("--labels", nargs="+", required=True, metavar="NAME=FILE")
    ap.add_argument("--resamples", type=int, default=10000)
    args = ap.parse_args()
    now = json.loads(args.report.read_text())["scenes"]
    before = json.loads(args.before.read_text())["scenes"] if args.before else None
    out = {"verdicts": dict(Counter(s["verdict"] for s in now.values() if s["kind"] == "spell"))}
    for item in args.labels:
        name, file = item.split("=", 1)
        labels = json.loads(Path(file).read_text())["scenes"]
        one = {"lives": told(read(now, labels, lambda s: bool(s["survivalPass"])), args.resamples)}
        if before:
            one["out only"] = told(read(before, labels, lambda s: s["verdict"] in PASSES), args.resamples)
        one["own verdict"] = told(read(now, labels, lambda s: s["verdict"] in PASSES), args.resamples)
        out[name] = one
    print(json.dumps(out, indent=2))


if __name__ == "__main__":
    main()
