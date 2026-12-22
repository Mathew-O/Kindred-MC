#!/usr/bin/env python3
"""The Actions probe's plan and checks (E-40c13, .github/workflows/e40-probe.yml): its inputs refused before any runner is
taken, and a seed that did not run its whole scenario failed rather than scored short.

Python 3 standard library only. Usage:
  tools/eval/probe.py plan --seeds 101,202 --scenario "goal=dragon; ticks=288000" [--ticks N]   (JSON: seeds, scenario, ticks)
  tools/eval/probe.py host run/eval/<build>/<seed> [--jar FILE]     (adds the runner, its pace and the jar's sha256 to run.json)
  tools/eval/probe.py check run/eval/<build>/<seed> --ticks N       (exit 1 unless it ran N)
  tools/eval/probe.py note run/eval/<build>                         (writes hosts.md and puts it at the top of summary.md)
"""
import argparse
import hashlib
import json
import os
import re
import sys
from pathlib import Path

ALLOWANCE = 7200  # seconds: the product's default daily activity cap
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


def host(folder, jar=None):
    """Adds to a seed's run.json where it ran (cores, memory, CPU), its pace, and the jar's sha256: its record says its host."""
    path = Path(folder) / "run.json"
    info = json.loads(path.read_text(encoding="utf-8"))
    def field(file, name):
        try:
            return next((l.split(":", 1)[1].strip() for l in Path(file).read_text().splitlines() if l.startswith(name)), None)
        except OSError:
            return None
    memory = field("/proc/meminfo", "MemTotal")
    info["host"] = {"kind": "GitHub runner" if os.environ.get("GITHUB_ACTIONS") else "local", "cores": os.cpu_count(),
                    "memoryGB": round(int(memory.split()[0]) / 1048576, 1) if memory else None, "cpu": field("/proc/cpuinfo", "model name"),
                    "run": os.environ.get("GITHUB_RUN_ID"), "attempt": os.environ.get("GITHUB_RUN_ATTEMPT")}
    info["ticksASecond"] = round(info["ticksRun"] / info["seconds"], 1) if info.get("ticksRun") and info.get("seconds") else None
    if jar:
        info["jarSha256"] = hashlib.sha256(Path(jar).read_bytes()).hexdigest()
    path.write_text(json.dumps(info) + "\n", encoding="utf-8")
    return info


def note(build):
    """hosts.md, and the same at the top of the batch's summary: each seed's host and pace, whether every seed ran one jar,
    and what a fast host changes (what is counted in real time), said in the summary itself so that no reader misses it."""
    build = Path(build)
    runs = [(p.parent.name, json.loads(p.read_text(encoding="utf-8"))) for p in sorted(build.glob("*/run.json"))]
    if not runs:
        return None
    longest = max(r.get("seconds") or 0 for _, r in runs)
    lines = ["## Host", "", "On GitHub's runners, one seed a runner. **Compare with other runner batches only.**", ""]
    if longest < ALLOWANCE:
        lines.append("The longest seed took %.0f minutes of real time. The daily activity allowance is charged in real time, so even its "
                     "2-hour default could not run out here, as it can in a container." % (longest / 60))
    else:
        lines.append("The longest seed took %.0f minutes of real time: a 2-hour daily activity allowance could run out." % (longest / 60))
    lines += ["", "| Seed | Real time, min | Ticks a second | Cores | Memory, GB | CPU |", "| --- | --- | --- | --- | --- | --- |"]
    for seed, r in runs:
        h = r.get("host") or {}
        lines.append("| %s | %.1f | %s | %s | %s | %s |" % (seed, (r.get("seconds") or 0) / 60, r.get("ticksASecond"), h.get("cores"),
                                                           h.get("memoryGB"), h.get("cpu")))
    jars = {r.get("jarSha256") for _, r in runs}
    lines += ["", "Every seed ran the same jar, sha256 `%s`." % next(iter(jars)) if len(jars) == 1 and None not in jars
              else "**The seeds' jars differ or are not recorded:** %s." % ", ".join("%s `%s`" % (s, (r.get("jarSha256") or "none")[:12]) for s, r in runs), ""]
    text = "\n".join(lines)
    (build / "hosts.md").write_text(text, encoding="utf-8")
    summary = build / "summary.md"
    if summary.is_file():
        title, _, rest = summary.read_text(encoding="utf-8").partition("\n")
        summary.write_text(title + "\n\n" + text + rest, encoding="utf-8")
    return text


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
    h = sub.add_parser("host")
    h.add_argument("folder")
    h.add_argument("--jar")
    n = sub.add_parser("note")
    n.add_argument("build_dir")
    c.add_argument("--ticks", type=int, required=True)
    args = parser.parse_args(argv)
    if args.command == "plan":
        try:
            print(json.dumps(plan(args.seeds, args.scenario, args.ticks.strip() or None)))
        except ValueError as refused:
            print("Refused: %s" % refused, file=sys.stderr)
            return 2
        return 0
    if args.command == "host":
        info = host(args.folder, args.jar)
        print("%s ticks in %s s, %s a second; %s" % (info.get("ticksRun"), info.get("seconds"), info["ticksASecond"], json.dumps(info["host"])))
        return 0
    if args.command == "note":
        print(note(args.build_dir) or "no runs")
        return 0
    wrong = check(args.folder, args.ticks)
    print("%s: %s" % (Path(args.folder).name, wrong or "ran its %d ticks" % args.ticks))
    return 1 if wrong else 0


if __name__ == "__main__":
    sys.exit(main())
