#!/usr/bin/env python3
"""The Actions probe's plan and checks (E-40c13, .github/workflows/e40-probe.yml): its inputs refused before any runner is
taken, and a seed that did not run its whole scenario failed rather than scored short.

Python 3 standard library only. Usage:
  tools/eval/probe.py plan --seeds 101,202 --scenario "goal=dragon; ticks=288000" [--ticks N]   (JSON: seeds, scenario, ticks)
  tools/eval/probe.py check run/eval/<build>/<seed> --ticks N                                   (exit 1 unless it ran N)
"""
import argparse
import json
import re
import sys
from pathlib import Path

MOST_SEEDS = 20  # GitHub runs about this many jobs at once for the account: more would hold every other run back


def plan(seeds, scenario, ticks=None):
    """The seeds, the scenario line and its ticks, as the run will have them; ValueError for an input it may not have.

    The line is passed on as given, only its ticks replaced when `ticks` is: a batch compared with an earlier one must be
    able to run that one's line to the letter."""
    listed = [s.strip() for s in seeds.split(",") if s.strip()]
    if not listed:
        raise ValueError("no seeds")
    for seed in listed:
        if not re.fullmatch(r"-?\d{1,19}", seed):
            raise ValueError("not a seed: %r" % seed)
    if len(set(listed)) != len(listed):
        raise ValueError("a seed given twice")
    if len(listed) > MOST_SEEDS:
        raise ValueError("%d seeds, over %d" % (len(listed), MOST_SEEDS))
    scenario = scenario.strip()
    if not scenario or not scenario.isprintable():
        raise ValueError("the scenario must be one line")
    # The workflow has no model key: a line asking for one would run without it and be scored as if it had.
    if re.search(r"(?:^|;)\s*(?:strategist|voice)\s*=\s*on\s*(?:;|$)", scenario, re.I):
        raise ValueError("strategist=on and voice=on need a model key, and this workflow has none")
    found = re.findall(r"(?:^|;)\s*ticks\s*=\s*(\d+)\s*(?=;|$)", scenario)
    if len(found) != 1:
        raise ValueError("the scenario must name its ticks once")
    if ticks:
        if not re.fullmatch(r"[1-9]\d{0,8}", str(ticks)):
            raise ValueError("not a number of ticks: %r" % ticks)
        scenario = re.sub(r"((?:^|;)\s*ticks\s*=\s*)\d+", lambda m: m.group(1) + str(ticks), scenario)
        found = [str(ticks)]
    return {"seeds": listed, "scenario": scenario, "ticks": int(found[0])}


def check(folder, ticks):
    """What is wrong with a seed's run, or None: no result, or fewer ticks than asked. A run cut off is not a run."""
    folder = Path(folder)
    try:
        info = json.loads((folder / "run.json").read_text(encoding="utf-8"))
    except (OSError, ValueError):
        return "no run.json: its server was never finished"
    if not info.get("result"):
        return "no eval-result.json: its server ended (exit %s) before the scenario did" % info.get("exit")
    if info.get("ticksRun") != ticks:
        return "ran %s of %d ticks" % (info.get("ticksRun"), ticks)
    return None


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    sub = parser.add_subparsers(dest="command", required=True)
    p = sub.add_parser("plan")
    p.add_argument("--seeds", required=True)
    p.add_argument("--scenario", required=True)
    p.add_argument("--ticks", default="")
    c = sub.add_parser("check")
    c.add_argument("folder")
    c.add_argument("--ticks", type=int, required=True)
    args = parser.parse_args(argv)
    if args.command == "plan":
        try:
            print(json.dumps(plan(args.seeds, args.scenario, args.ticks.strip() or None)))
        except ValueError as refused:
            print("Refused: %s" % refused, file=sys.stderr)
            return 2
        return 0
    wrong = check(args.folder, args.ticks)
    print("%s: %s" % (Path(args.folder).name, wrong or "ran its %d ticks" % args.ticks))
    return 1 if wrong else 0


if __name__ == "__main__":
    sys.exit(main())
