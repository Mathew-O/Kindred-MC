#!/usr/bin/env python3
"""Score the simulator on a cohort of native scenes, by kind, as docs/simulation-fidelity/fresh-cohort-prereg.md fixes it.

usage: cohort_score.py REPORT [--resamples N]

REPORT is the Java simulator's report.json (`kindred replay --backend java`). A scene counts where the game's label is
pass or fail, the same in all of its native runs. Deaths and spells are scored apart: a mix of them moves with how many of
each were caught. Intervals are 95%, whole seeds drawn again with replacement; the failure detection's Wilson interval is
beside it. A spell on which the simulator gives no verdict of its own is scored by survival, as the history is, and counted.
Every number comes with its denominator. Nothing here is fitted to the scenes.
"""
import argparse
import json
import random
import re
from collections import Counter, defaultdict
from pathlib import Path

from confidence import binary_metrics, wilson_95

LEAST_FAILURES = 20
SCENE = re.compile(r"-(\d+)-(?:kindred|sol|echo)-\d+$")


def rows_of(scenes):
    rows = []
    for scene, s in sorted(scenes.items()):
        if s.get("game") not in ("pass", "fail"):
            continue
        named = SCENE.search(scene)
        rows.append({"scene": scene, "seed": named[1] if named else scene, "kind": s.get("kind", "unknown"), "game": s["game"],
                     "sim_pass": bool(s["survivalPass"]), "verdict": s.get("verdict")})
    return rows


def balanced(t):
    """Balanced accuracy of (failures, caught, passes, passed), None without both."""
    return (t[1] / t[0] + t[3] / t[2]) / 2 if t[0] and t[2] else None


def interval(rows, resamples, seed=1):
    by = defaultdict(lambda: [0, 0, 0, 0])
    for r in rows:
        t, at = by[r["seed"]], 0 if r["game"] == "fail" else 2
        t[at] += 1
        t[at + 1] += (r["game"] == "pass") == r["sim_pass"]
    groups, rng, out = list(by.values()), random.Random(seed), []
    for _ in range(resamples):
        b = balanced([sum(c) for c in zip(*rng.choices(groups, k=len(groups)))]) if groups else None
        if b is not None:
            out.append(b)
    out.sort()
    return (round(out[int(.025 * len(out))], 3), round(out[min(len(out) - 1, int(.975 * len(out)))], 3)) if out else None


def verdict(failures, balance, low, high, detection):
    """The bars of the pre-registration, in its order."""
    if failures < LEAST_FAILURES:
        return "undecided: fewer than %d native failures" % LEAST_FAILURES
    if low > .70 and detection > .65:
        return "useful"
    if high < .70:
        return "not useful"
    return "undecided, balanced accuracy below 0.60" if balance < .60 else "undecided"


def score(rows, resamples):
    m = binary_metrics(rows)
    failures, caught = m["tn"] + m["fp"], m["tn"]
    both = failures and m["tp"] + m["fn"]
    ci = interval(rows, resamples) if both else None
    return {"scenes": m["n"], "seeds": len({r["seed"] for r in rows}), "agree": m["agree"], "majority": max(failures, m["n"] - failures),
            "failures": failures, "failures_caught": caught, "detection_wilson_95": list(wilson_95(caught, failures)),
            "passes": m["tp"] + m["fn"], "passes_called_pass": m["tp"], "balanced_accuracy": m["balanced_accuracy"] if both else None,
            "balanced_accuracy_95": ci, "no_verdict_of_its_own": sum(r["verdict"] == "UNAVAILABLE" for r in rows),
            "result": verdict(failures, m["balanced_accuracy"], *ci, caught / failures) if both else "undecided: no native failures or no passes"}


def main():
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ap.add_argument("report", type=Path)
    ap.add_argument("--resamples", type=int, default=10000)
    args = ap.parse_args()
    scenes = json.loads(args.report.read_text())["scenes"]
    rows = rows_of(scenes)
    out = {"labels": dict(Counter(s.get("game") for s in scenes.values())),
           "death": score([r for r in rows if r["kind"] == "death"], args.resamples),
           "spell": score([r for r in rows if r["kind"] == "spell"], args.resamples),
           "both_mixed_no_bar": score(rows, args.resamples)}
    out["both_mixed_no_bar"].pop("result")
    print(json.dumps(out, indent=2))


if __name__ == "__main__":
    main()
