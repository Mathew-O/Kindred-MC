#!/usr/bin/env python3
"""The Actions probe's plan and checks (E-40p, .github/workflows/e40-probe.yml): its inputs refused before any runner is
taken, and a seed that did not run its whole scenario failed rather than scored short.

Python 3 standard library only. Usage:
  tools/eval/probe.py plan --seeds 101,202 --scenario "goal=dragon; ticks=288000" [--ticks N]   (JSON: seeds, scenario, ticks)
  tools/eval/probe.py host run/eval/<build>/<seed> [--jar FILE]     (adds the runner, its pace and the jar's sha256 to run.json)
  tools/eval/probe.py record run/eval/<build>/<seed> --to recorded  (its players' record sealed; left out if a person joined)
  tools/eval/probe.py check run/eval/<build>/<seed> --ticks N       (exit 1 unless it ran N)
  tools/eval/probe.py gather got run/eval/<build> --plan plan.json  (the seeds' artifacts put together; missing.txt)
  tools/eval/probe.py note run/eval/<build>                         (writes hosts.md and puts it at the top of summary.md)
"""
import argparse
import hashlib
import json
import os
import re
import shutil
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import memory_arms  # noqa: E402
import sealed  # noqa: E402

ALLOWANCE = 7200  # seconds: the product's default daily activity cap
KEPT_APART = "stage-world-apart.txt"  # in a seed's folder once its kept world is an artifact of its own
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


def stage(planned, stop_on="", stop_wait="", stage_run="", repeat="", jar_run="", other_build=False, arms=""):
    """A stage batch's inputs (E-40s) added to the plan, ValueError for a wrong one: `stopOn` and `stopWait`, or `stageRun`
    with `repeat`; `runs`, the folders each seed's job leaves; `staged`. With none of them given the plan is an ordinary batch's."""
    stop_on, stage_run, wait, times = stop_on, stage_run.strip(), stop_wait.strip(), repeat.strip()
    if stop_on:
        if not stop_on.isprintable():
            raise ValueError("stop_on must be one line")
        try:
            re.compile(stop_on)
        except re.error as wrong:
            raise ValueError("stop_on is not a regular expression: %s" % wrong) from None
    if wait and (not stop_on or not re.fullmatch(r"\d{1,4}(?:\.\d+)?", wait)):
        raise ValueError("stop_wait is a number of seconds, and only with stop_on")
    if stage_run:
        if not re.fullmatch(r"\d{1,20}", stage_run):
            raise ValueError("not a run ID: %r" % stage_run)
        # run.py refuses a kept world on another jar unless told it is meant; said here, before a runner is taken.
        if not other_build and jar_run.strip() != stage_run:
            raise ValueError("stage_run needs jar_run to be the same run: a kept world starts on the jar that made it, or on another only with other_build")
        if other_build and jar_run.strip() == stage_run:
            raise ValueError("other_build is for another jar than the worlds' own, and jar_run names theirs")
    elif other_build:
        raise ValueError("other_build is only with stage_run")
    if times not in ("", "1") and (not stage_run or not re.fullmatch(r"[1-9]\d?", times)):
        raise ValueError("repeat is 1 to 99, and only with stage_run")
    times = int(times or 1)
    memory = memory_arms.parse([a.strip() for a in arms.split(",") if a.strip()])
    if memory and not stage_run:
        raise ValueError("memory_arms is only with stage_run")
    if any(not re.match(r"(?:own|empty):", what) for what in memory.values()):
        raise ValueError("memory_arms here are own: or empty: only; a named set is for run.py itself")
    if memory and (barred := (memory_arms.RESERVED | memory_arms.HELD_OUT) & set(planned["seeds"])):
        raise ValueError("reserved or held out: %s" % ", ".join(sorted(barred)))
    runs = {seed: list(memory_arms.runs(seed, times, memory)) if stage_run else [seed] for seed in planned["seeds"]}
    return {**planned, "stopOn": stop_on, "stopWait": wait, "stageRun": stage_run, "repeat": times, "otherBuild": other_build, "memoryArms": ["%s=%s" % arm for arm in memory.items()], "runs": runs, "staged": bool(stop_on or stage_run)}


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
    # Its pace while it played: the minutes a hung stop stood before it was killed are not play (the stage trial's 101-r2).
    played = (info.get("seconds") or 0) - ((info.get("stopHung") or {}).get("killedAfter") or 0 if isinstance(info.get("stopHung"), dict) else 0)
    info["ticksASecond"] = round(info["ticksRun"] / played, 1) if info.get("ticksRun") and played > 0 else None
    if jar:
        info["jarSha256"] = hashlib.sha256(Path(jar).read_bytes()).hexdigest()
    path.write_text(json.dumps(info) + "\n", encoding="utf-8")
    return info


AI_IN = re.compile(r": (\w{1,16})\[Kindred native player\] logged in with entity id ")
ANY_IN = re.compile(r": (.{1,64}?)(?:\[[^\]]*\])? (?:logged in with entity id |joined the game)")


def people(folder):
    """Why a game can't be said to have had AI players alone, or None if it had. No name is given: a person's would be in the log."""
    folder = Path(folder)
    try:
        lines = (folder / "console.txt").read_text(encoding="utf-8", errors="replace").splitlines()
        cached = {entry["name"] for entry in json.loads((folder / "usercache.json").read_text(encoding="utf-8"))}
    except (OSError, ValueError, KeyError, TypeError):
        return "its console or its list of accounts can't be read"
    players = {m[1] for line in lines if (m := AI_IN.search(line))}
    if not players:
        return "no AI player is seen to join"
    if any(m[1] not in players for line in lines if (m := ANY_IN.search(line))):
        return "an account that is not an AI player joined"
    if any("logged in with entity id" in line and not AI_IN.search(line) for line in lines):
        return "an account that is not an AI player joined"
    return None if cached <= players else "the server knew an account that is not an AI player"


def record(folder, to):
    """Takes a run's experience/ (F-26e) out of its folder into left-out/, which nothing uploads. If AI players alone were in the game and
    there is a key, each shard is sealed into to/<run>/experience. run.json says which. Returns the line to print."""
    folder = Path(folder)
    source, name = folder / "experience", folder.name
    shards = sorted(p for p in source.glob("*.jsonl*") if p.is_file()) if source.is_dir() else []
    why = people(folder) if shards else "none was written"
    if shards:
        target = Path("left-out") / name / "experience"
        target.parent.mkdir(parents=True, exist_ok=True)
        shutil.move(str(source), str(target))
        key = sealed.public() if why is None else None
        if why is None and key is None:
            why = "there is no key to seal it with (tools/eval/record-key.txt), and it may not be public"
        if key is not None:
            (Path(to) / name / "experience").mkdir(parents=True)
            for shard in shards:
                (Path(to) / name / "experience" / (shard.name + sealed.SEALED)).write_bytes(sealed.seal((target / shard.name).read_bytes(), key))
    try:
        info = json.loads((folder / "run.json").read_text(encoding="utf-8"))
    except (OSError, ValueError):
        info = None
    if info is not None:
        info["experience"] = {"kept": why is None, **({"why": why} if why else {"files": {
            p.name: hashlib.sha256((target / p.name).read_bytes()).hexdigest() for p in shards}})}
        (folder / "run.json").write_text(json.dumps(info) + "\n", encoding="utf-8")
    if why:
        return "::warning::%s: NO RECORD KEPT of its players: %s" % (name, why)
    return "%s: its players' record sealed for the archive, %d bytes" % (name, sum((target / p.name).stat().st_size for p in shards))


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


def check(folder, ticks, stop_on=False):
    """What is wrong with a seed's run, or None: no result, or fewer ticks than asked. A run cut off is not a run. With
    `stop_on` (E-40s) one stopped at its line with its world kept is right too, and one that never came to its line is right
    if it ran whole; any other end kept no world, and is wrong."""
    folder = Path(folder)
    try:
        info = json.loads((folder / "run.json").read_text(encoding="utf-8"))
    except (OSError, ValueError):
        return "no run.json: its server was never finished"
    if stop_on:
        outcome = (info.get("stage") or {}).get("outcome")
        if outcome == "kept":
            return None if (folder / "stage-world" / "stage.json").is_file() or (folder / KEPT_APART).is_file() else "its world was kept but is not there"
        if outcome != "not reached":
            return "no world kept: %s" % (outcome or "no stage outcome recorded")
    if not info.get("result"):
        return "no eval-result.json: its server ended (exit %s) before the scenario did" % info.get("exit")
    if info.get("ticksRun") != ticks:
        return "ran %s of %d ticks" % (info.get("ticksRun"), ticks)
    return None


def gather(got, build, planned, attempt_of=lambda p: int(p.name.rsplit("-", 1)[1])):
    """The seeds' artifacts (got/e40-seed-<seed>-<attempt>/<run>/) put together as one build's folder, each run from its
    latest attempt that is right; the names of those with none, and why. A stage batch's worlds, which each job's build.json
    names for its own seed alone, are put together too."""
    got, build, missing, worlds, record = Path(got), Path(build), [], {}, None
    build.mkdir(parents=True, exist_ok=True)
    for seed in planned["seeds"]:
        tries = sorted(got.glob("e40-seed-%s-*" % seed), key=lambda p: -attempt_of(p))
        for run in planned["runs"][seed]:
            right = [t for t in tries if check(t / run, planned["ticks"], bool(planned["stopOn"])) is None]
            if not right:
                missing.append("%s (%s)" % (run, check(tries[0] / run, planned["ticks"], bool(planned["stopOn"])) if tries else "no artifact"))
                continue
            shutil.copytree(right[0] / run, build / run)
            record = json.loads((right[0] / "build.json").read_text(encoding="utf-8"))
            worlds.update((record.get("stageBatch") or {}).get("worlds") or {})
    if record:
        if record.get("stageBatch"):
            record["stageBatch"]["worlds"] = worlds
        (build / "build.json").write_text(json.dumps(record, indent=1) + "\n", encoding="utf-8")
    return missing


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    sub = parser.add_subparsers(dest="command", required=True)
    p = sub.add_parser("plan")
    p.add_argument("--seeds", required=True)
    p.add_argument("--scenario", required=True)
    p.add_argument("--ticks", default="")
    for name in ("--stop-on", "--stop-wait", "--stage-run", "--repeat", "--jar-run", "--memory-arms"):
        p.add_argument(name, default="")
    p.add_argument("--other-build", action="store_true", help="the kept worlds are run on another jar than their own, to compare two builds (E-40s)")
    g = sub.add_parser("gather")
    g.add_argument("got")
    g.add_argument("build_dir")
    g.add_argument("--plan", required=True)
    r = sub.add_parser("record")
    r.add_argument("folder")
    r.add_argument("--to", required=True)
    c = sub.add_parser("check")
    c.add_argument("folder")
    h = sub.add_parser("host")
    h.add_argument("folder")
    h.add_argument("--jar")
    n = sub.add_parser("note")
    n.add_argument("build_dir")
    c.add_argument("--ticks", type=int, required=True)
    c.add_argument("--stop-on", action="store_true", help="a run stopped at its line, its world kept, is right too (E-40s)")
    args = parser.parse_args(argv)
    if args.command == "plan":
        try:
            planned = plan(args.seeds, args.scenario, args.ticks.strip() or None)
            print(json.dumps(stage(planned, args.stop_on, args.stop_wait, args.stage_run, args.repeat, args.jar_run, args.other_build, args.memory_arms)))
        except ValueError as refused:
            print("Refused: %s" % refused, file=sys.stderr)
            return 2
        return 0
    if args.command == "host":
        info = host(args.folder, args.jar)
        print("%s ticks in %s s, %s a second; %s" % (info.get("ticksRun"), info.get("seconds"), info["ticksASecond"], json.dumps(info["host"])))
        return 0
    if args.command == "record":
        print(record(args.folder, args.to))
        return 0
    if args.command == "note":
        print(note(args.build_dir) or "no runs")
        return 0
    if args.command == "gather":
        missing = gather(args.got, args.build_dir, json.loads(Path(args.plan).read_text(encoding="utf-8")))
        Path("missing.txt").write_text("\n".join(missing), encoding="utf-8")
        print("missing:", missing or "none")
        return 0
    wrong = check(args.folder, args.ticks, args.stop_on)
    reached = None if wrong else (json.loads((Path(args.folder) / "run.json").read_text(encoding="utf-8")).get("stage") or {}).get("outcome")
    print("%s: %s" % (Path(args.folder).name, wrong or ("stopped at its line, its world kept" if reached == "kept" else
                                                       "ran its %d ticks%s" % (args.ticks, "; it never came to its line" if reached else ""))))
    return 1 if wrong else 0


if __name__ == "__main__":
    sys.exit(main())
