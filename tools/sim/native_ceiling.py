#!/usr/bin/env python3
"""How well native play tells native play: the ceiling the simulator's score is to be read under.

usage: native_ceiling.py REPORT [--runs tools/corpus/native-runs-main-a7ef2cc3d.json] [--resamples N]

The simulator is scored on the scenes where six native runs all agree. Here the same scenes and the same scorer, with the
simulator's place taken by native play of the same commit that had no part in the labels:

  one run      a single native run's verdict: what a perfect copy of the game would score, luck and all (the six told one by one)
  most of six  the commoner verdict of the six, three and three read as a pass: what a simulator would score that always
               says the likelier end, which is the most one fixed answer a scene can do, as near as six runs tell it

REPORT is the Java simulator's report.json: its scenes are the ones scored, and its own line is given beside.
"""
import argparse
import json
from pathlib import Path

from cohort_score import SCENE
from spell_verdict import PASSES, told


def label(runs):
    return "pass" if "0" not in runs else "fail" if "1" not in runs else "intermittent"


def rows(scenes, kind, labels, verdict):
    out = []
    for scene, s in sorted(scenes.items()):
        if s["kind"] == kind and scene in labels and label(labels[scene]) != "intermittent":
            named = SCENE.search(scene)
            out.append({"scene": scene, "seed": named[1] if named else scene, "game": label(labels[scene]), "sim_pass": bool(verdict(scene, s))})
    return out


def line(t):
    return "%-9s failures caught %-9s passes called pass %-11s balanced %s %s" % (t["scenes"], t["failures_caught"], t["passes_called_pass"],
                                                                                 t["balanced_accuracy"], t["balanced_accuracy_95"])


def main():
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ap.add_argument("report", type=Path)
    ap.add_argument("--runs", type=Path, default=Path("tools/corpus/native-runs-main-a7ef2cc3d.json"))
    ap.add_argument("--resamples", type=int, default=10000)
    args = ap.parse_args()
    sim = json.loads(args.report.read_text())["scenes"]
    sets = {k: v["scenes"] for k, v in json.loads(args.runs.read_text())["sets"].items()}
    for kind in ("death", "spell"):
        for of, by in (("stored", "second"), ("second", "stored")):
            labels, play = sets[of], sets[by]
            both = [i for i, s in sim.items() if s["kind"] == kind and i in labels]
            same = sum(label(labels[i]) == label(play[i]) for i in both)
            print("%s, labels of the %s six: %d of %d labels differ between the two sixes" % (kind, of, len(both) - same, len(both)))
            own = (lambda i, s: s["survivalPass"]) if kind == "death" else (lambda i, s: s["verdict"] in PASSES)
            print("  simulator   ", line(told(rows(sim, kind, labels, own), args.resamples)))
            for r in range(6):
                print("  one run %d   " % (r + 1), line(told(rows(sim, kind, labels, lambda i, s: play[i][r] == "1"), args.resamples)))
            print("  most of six ", line(told(rows(sim, kind, labels, lambda i, s: play[i].count("1") >= 3), args.resamples)))


if __name__ == "__main__":
    main()
