#!/usr/bin/env python3
"""Score a build's evaluation runs (F-26): summary.md and summary.json beside them.

Reads run/eval/<build>/<seed>/eval-result.json (and the server's console.txt, else latest.log, for RunMetrics) for
every seed folder, and reports per seed and per player the stage reached, the time to each stage, deaths an hour by
cause, stuck spells, RunMetrics' measures and tokens; then, across the seeds, medians and ranges, never a single number.
Whether the runs were earned or staged is said at the top. A run some of whose starters never came into the world is
named and left out. Python 3 standard library only. Usage:
  tools/eval/score.py run/eval/<build> [--no-metrics]
"""
import argparse
import json
import re
import statistics
import subprocess
import sys
from pathlib import Path

import instant_repeats

ROOT = Path(__file__).resolve().parents[2]
STAGES = ["wooden_tool", "stone_tools", "iron_ingot", "iron_pickaxe", "diamond", "obsidian", "portal_lit", "nether_entered",
          "blaze_rods", "eyes", "stronghold", "end", "dragon"]
TICKS_PER_HOUR = 72000  # a game hour at twenty ticks a second
METRICS = re.compile(r"^\s+(\S+): (\d+) tasks done, (\d+) blocked, (\d+) cut short; failure repeats within 10 min: worst (\d+).*?;"
                     r" interruptions (\d+), work resumed (\d+) \((\d+)%\); work changes ([\d.]+) a minute; stuck (\d+), recovered (\d+) \((\d+)%\);"
                     r" walks in vain (\d+) \(([\d.]+) a minute\), at most (\d+) running")


# F-29b wrote "rescue asked: spell N, T ticks ..."; since F-29c a round's number follows the spell's, and only a spell's
# first round counts toward the time from its start to its ask.
ASKED = re.compile(r"rescue asked: spell \d+(?: round (\d+))?, (\d+) ticks after its last progress")
SPELL = re.compile(r"rescue spell \d+: (out|not out) (?:after (\d+) rounds?|by its recipe)")
RECIPE = re.compile(r"rescue recipe: spell \d+, ")
KEPT = re.compile(r"rescue recipe kept: ")

def cause_of(message):
    """A death's cause as a kind: the mob that did it, or what killed it."""
    text = message.lower()
    found = re.search(r" by (?:an? )?([a-z ]+?)(?: using .*)?$", text)
    if found and "was" in text:
        return found.group(1).strip().replace(" ", "_")
    for words, kind in ((("drown",), "drowning"), (("fell", "hit the ground", "fall"), "fall"), (("lava",), "lava"),
                        (("burn", "flames", "fire"), "fire"), (("starve",), "starvation"), (("suffocat", "wall"), "suffocation"),
                        (("blew up", "blown up"), "explosion")):
        if any(w in text for w in words):
            return kind
    return "other"


# Every stuck spell and every death put in a bucket (F-26c), each rule a row: the first rule a death matches is its
# bucket; a stuck spell goes to the bucket whose lines match most often in the player's last STUCK_WINDOW console lines
# before the watchdog gave the spot up, at least STUCK_LEAST times (ties to the earlier row), else "other".
STUCK_WINDOW, STUCK_LEAST = 60, 3
STUCK_RULES = [
    ("water loop", re.compile(r"out from under the water|get out of the water|swim|in the water|surface for air", re.I)),
    ("no walkable route", re.compile(r"BLOCKED: (No walkable route|Route to .* is blocked)")),
    ("refused target repeated", None),  # the same refusal, its numbers aside, STUCK_LEAST times or more
    ("hole or pit", re.compile(r"climb toward the surface|pillar up|climb out|step up|out of the hole|\bpit\b", re.I)),
    ("hemmed in", re.compile(r"no way on from here|climb to find another way|waiting for a feasible step|look round for a way on|boxed in", re.I)),
]
# Read only where no rule above reaches STUCK_LEAST: ordinary work that went on through a spell, not a failure of its own.
STUCK_QUIET_RULES = [
    ("waiting for daylight or a teammate", re.compile(r"Wait for daylight|Wait for the team's|nothing to do before daylight")),
    ("mining for a find", re.compile(r"Branch mine for|Tunnel for (coal|water|iron|lava)|Dig down toward lava|Dig for stone")),
]
# Failing every rule, a spell whose commonest step (its numbers aside) came BUSY_LEAST times or more is busy work in a
# loop: placing and picking up a table, readying a torch, the same step over and over without progress.
BUSY, BUSY_LEAST = "busy-work loop", 6
STUCK_KINDS = [name for name, _ in STUCK_RULES + STUCK_QUIET_RULES] + [BUSY, "other"]
STEP = re.compile(r"^\w+ (?:goal at -?\d+ -?\d+ -?\d+: )?")
REFUSED = re.compile(r"refused: (.*)")
STUCK_AT = re.compile(r"Goal made no progress for \d+ ticks near (-?\d+), (-?\d+), (-?\d+)")
CLOCK = re.compile(r"^\[(\d\d):(\d\d):(\d\d)\]")
TICK_MARK = re.compile(r"Evaluation run: thinking at tick (\d+)")
RANGED = ("skeleton", "stray", "bogged", "pillager", "blaze", "ghast")
RETREAT = re.compile(r"back off|take cover|hole up|flee|run from|cornered", re.I)
DEATH_RULES = [
    ("lava", lambda d, kind: kind == "lava"),
    ("drowning", lambda d, kind: kind == "drowning"),
    ("fall", lambda d, kind: kind == "fall"),
    ("starving with a mob near", lambda d, kind: is_mob(kind) and d.get("hunger", 20) <= 6),
    ("cornered", lambda d, kind: is_mob(kind) and bool(RETREAT.search(d.get("stage", "") or ""))),
    ("dark melee", lambda d, kind: is_mob(kind) and kind not in RANGED and d.get("light", 15) <= 7),
]
DEATH_KINDS = [name for name, _ in DEATH_RULES] + ["other"]
NOT_MOBS = {"drowning", "fall", "lava", "fire", "starvation", "suffocation", "explosion", "other"}


def is_mob(kind):
    return kind not in NOT_MOBS


def death_kind(death):
    """A death record's bucket (F-26c), by the first rule in DEATH_RULES it matches."""
    kind = cause_of(death.get("cause", ""))
    return next((name for name, rule in DEATH_RULES if rule(death, kind)), "other")


def stuck_kind(lines):
    """A stuck spell's bucket (F-26c) from the player's console lines before it, by STUCK_RULES."""
    counts = []
    for name, pattern in STUCK_RULES:
        if pattern is None:
            refusals = {}
            for line in lines:
                m = REFUSED.search(line)
                if m:
                    key = re.sub(r"-?\d+", "N", m.group(1))
                    refusals[key] = refusals.get(key, 0) + 1
            counts.append(max(refusals.values(), default=0))
        else:
            counts.append(sum(1 for line in lines if pattern.search(line)))
    best = max(counts)
    if best >= STUCK_LEAST:
        return STUCK_RULES[counts.index(best)][0]
    quiet = [sum(1 for line in lines if pattern.search(line)) for _, pattern in STUCK_QUIET_RULES]
    if max(quiet) >= STUCK_LEAST:
        return STUCK_QUIET_RULES[quiet.index(max(quiet))][0]
    steps = {}
    for line in lines:
        key = re.sub(r"\(tried elsewhere \d+ times?\)", "", re.sub(r"-?\d+", "N", STEP.sub("", line))).strip()
        steps[key] = steps.get(key, 0) + 1
    return BUSY if max(steps.values(), default=0) >= BUSY_LEAST else "other"


def stuck_kinds_of(log, players):
    """Each player's stuck spells by bucket, from the run's console. A spell's moment is the watchdog's "Goal made no
    progress ... near x, y, z" line at its spot when there is one, else its tick placed on the console's clock between
    the run's tick marks ("/tick sprint", "thinking at tick N"); its lines are the player's last STUCK_WINDOW before
    then. {} when there is no console."""
    if log is None:
        return {}
    clock, marks, watchdog, lines = 0, [], {}, {name: [] for name in players}
    previous = None
    for raw in log.read_text(encoding="utf-8", errors="replace").splitlines():
        stamp = CLOCK.match(raw)
        if stamp:
            now = int(stamp.group(1)) * 3600 + int(stamp.group(2)) * 60 + int(stamp.group(3))
            if previous is not None and now < previous - 3600:
                clock += 86400  # past midnight
            previous = now
        when = clock + (previous or 0)
        body = raw.split("]: ", 1)[-1]
        if "Evaluation run: /tick sprint" in body:
            marks.append((when, 0))
        mark = TICK_MARK.search(body)
        if mark:
            marks.append((when, int(mark.group(1))))
        at = STUCK_AT.search(body)
        if at:
            watchdog.setdefault(tuple(int(v) for v in at.groups()), []).append(when)
            continue
        name = body.split(" ", 1)[0]
        if name in lines:
            lines[name].append((when, body))

    def moment(tick):
        for (a, ta), (b, tb) in zip(marks, marks[1:]):
            if ta <= tick <= tb:
                return a + (b - a) * (tick - ta) / max(1, tb - ta)
        return marks[-1][0] if marks else None

    found = {}
    for name, p in players.items():
        kinds = []
        for spell in p["stuck"]:
            seen = watchdog.get((spell["x"], spell["y"], spell["z"]))
            when = seen.pop(0) if seen else moment(spell["tick"])
            if when is None:
                continue
            before = [body for t, body in lines[name] if t <= when][-STUCK_WINDOW:]
            kinds.append(stuck_kind(before))
        found[name] = kinds
    return found


BLOCKED = re.compile(r"Native player ([0-9a-f-]{36}) blocked: Native action outcome requires reconciliation")
ALLOCATED = re.compile(r"Allocated (\w+) \(([0-9a-f-]{36})\)")


def blocked_of(log, ticks_run):
    """Each player's blocks for reconciliation, from the run's console: {name: [{"tick", "minutes", "reason"}]}. A
    block's tick is its console time placed between the run's tick marks; it lasts until the player's next completed
    action, or the run's end, in game minutes (1,200 ticks). The reason is the exception's first line. Kept apart from
    stuck minutes, which stay as every iteration has counted them. {} when there is no console."""
    if log is None:
        return {}
    clock, previous, marks, names, blocks, done = 0, None, [], {}, [], {}
    lines = log.read_text(encoding="utf-8", errors="replace").splitlines()
    for i, raw in enumerate(lines):
        stamp = CLOCK.match(raw)
        if stamp:
            now = int(stamp.group(1)) * 3600 + int(stamp.group(2)) * 60 + int(stamp.group(3))
            if previous is not None and now < previous - 3600:
                clock += 86400  # past midnight
            previous = now
        when = clock + (previous or 0)
        body = raw.split("]: ", 1)[-1]
        if "Evaluation run: /tick sprint" in body:
            marks.append((when, 0))
        mark = TICK_MARK.search(body)
        if mark:
            marks.append((when, int(mark.group(1))))
        allocated = ALLOCATED.search(body)
        if allocated:
            names[allocated.group(2)] = allocated.group(1)
        block = BLOCKED.search(body)
        if block:
            reason = lines[i + 1].strip() if i + 1 < len(lines) else ""
            blocks.append((i, when, block.group(1), reason.split("Exception: ", 1)[-1][:160]))
        name = body.split(" ", 1)[0]
        if " native_" in body and " COMPLETED" in body:
            done.setdefault(name, []).append((i, when))

    def tick_at(when):
        for (a, ta), (b, tb) in zip(marks, marks[1:]):
            if a <= when <= b:
                return ta + (tb - ta) * (when - a) / max(1, b - a)
        return None

    found = {}
    for i, when, uuid, reason in blocks:
        name = names.get(uuid, uuid)
        start = tick_at(when)
        if start is None:
            continue
        after = [w for j, w in done.get(name, []) if j > i]
        end = tick_at(after[0]) if after else None
        end = ticks_run if end is None else end
        found.setdefault(name, []).append({"tick": round(start), "minutes": round(max(0, end - start) / 1200, 1), "reason": reason})
    return found


def tally(kinds, names):
    counts = {name: 0 for name in names}
    for k in kinds:
        counts[k] = counts.get(k, 0) + 1
    return counts


def spread(values):
    """The median and the range of values; None where there are none."""
    values = [v for v in values if v is not None]
    if not values:
        return None
    return {"median": round(statistics.median(values), 2), "min": round(min(values), 2), "max": round(max(values), 2), "n": len(values)}


def by_end(values):
    """Times to a stage over every seed, a seed that never reached it (None) counted as later than any that did: so the
    median and the range are over all the seeds, and either end, or the median, can be "not reached"."""
    if not values:
        return None
    ordered = sorted(values, key=lambda v: (v is None, v or 0))
    n, half = len(ordered), len(ordered) // 2
    if n % 2:
        median = ordered[half]
    else:
        low, high = ordered[half - 1], ordered[half]
        median = None if low is None or high is None else round((low + high) / 2, 2)
    return {"median": median, "min": ordered[0], "max": ordered[-1], "n": n, "reached": sum(1 for v in values if v is not None)}


def later(x, y):
    """Whether time x is later than time y, "not reached" (None) being later than any time."""
    if x is None:
        return y is not None
    return y is not None and x > y


def fmt_by_end(s):
    if s is None:
        return "-"
    shown = lambda v: "not reached" if v is None else v
    return "%s [%s to %s] (reached on %d of %d)" % (shown(s["median"]), shown(s["min"]), shown(s["max"]), s["reached"], s["n"])


def metrics_for(logs):
    """RunMetrics' line per player for each log, by log path; nothing if it cannot be run."""
    if not logs:
        return {}
    command = [str(ROOT / "gradlew"), "--no-daemon", "-q", ":companion-testkit:runMetrics", "--args=" + " ".join(str(l) for l in logs)]
    try:
        out = subprocess.run(command, cwd=ROOT, capture_output=True, text=True, timeout=1800).stdout
    except (OSError, subprocess.TimeoutExpired) as failure:
        print("RunMetrics not run: %s" % failure, file=sys.stderr)
        return {}
    found, current = {}, None
    for line in out.splitlines():
        if line.endswith(":") and not line.startswith(" "):
            current = line[:-1]
            found[current] = {}
            continue
        m = METRICS.match(line)
        if m and current is not None:
            found[current][m.group(1)] = {"done": int(m.group(2)), "blocked": int(m.group(3)), "cutShort": int(m.group(4)),
                                          "worstRepeat": int(m.group(5)), "resumedPct": int(m.group(8)), "changesPerMin": float(m.group(9)),
                                          "stuck": int(m.group(10)), "recoveredPct": int(m.group(12)), "walksInVain": int(m.group(13))}
    return found


SHORT = "not every starter came into the world"


# The social lanes' log lines (E-51, E-53): a line between AI players said to people, a line said first to a person, and
# a meeting noted with nobody to hear.
TALK_LINE = " hearing): "
UNASKED_LINE = " unasked ("
SILENT_MEETING = "with nobody to hear: noted, nothing said"


def chatter_of(log):
    """How many lines between AI players were said, how many said first to people, and how many meetings were noted in
    silence, in a run's whole console."""
    talk = unasked = silent = 0
    if log is None:
        return {"talkLines": 0, "unaskedLines": 0, "silentMeetings": 0}
    with open(log, encoding="utf-8", errors="replace") as f:
        for line in f:
            if TALK_LINE in line:
                talk += 1
            elif UNASKED_LINE in line:
                unasked += 1
            elif SILENT_MEETING in line:
                silent += 1
    return {"talkLines": talk, "unaskedLines": unasked, "silentMeetings": silent}


def log_of(folder):
    """A run's whole log: the server's console, which run.py keeps from its start (latest.log begins again at midnight,
    and a run across midnight kept only its end); latest.log where there is no console."""
    for name in ("console.txt", "latest.log"):
        if (folder / name).is_file():
            return folder / name
    return None


def score(build_dir, use_metrics=True):
    seeds = sorted(p for p in build_dir.iterdir() if p.is_dir() and (p / "eval-result.json").is_file())
    missing = sorted(p.name for p in build_dir.iterdir() if p.is_dir() and p.name not in ("src", "cache") and not (p / "eval-result.json").is_file())
    metrics = metrics_for([log_of(p) for p in seeds if log_of(p)]) if use_metrics else {}
    per_seed, kinds, scenarios, short, other_jars, hung = {}, set(), set(), {}, {}, {}
    caps = set()
    build_info = build_dir / "build.json"
    build_record = json.loads(build_info.read_text(encoding="utf-8")) if build_info.is_file() else {}
    build_jar = build_record.get("jar")
    # A stage batch (E-40s): stopped at a stage, or started from a world kept at one. Never earned, whatever its files say.
    stage_batch = build_record.get("stageBatch")
    free_runs = {}
    for folder in seeds:
        run_info = folder / "run.json"
        info = json.loads(run_info.read_text(encoding="utf-8")) if run_info.is_file() else {}
        jar = info.get("jar")
        # A stop that hung at "Saving worlds" (M-06k4a): counted, not silent, whatever the run scored.
        if info.get("stopHung"):
            hung[folder.name] = info["stopHung"]
        if jar and build_jar and jar != build_jar:
            other_jars[folder.name] = jar
        result = json.loads((folder / "eval-result.json").read_text(encoding="utf-8"))
        # A run some of whose starters never came into the world is not the scenario asked for: named, not scored.
        if SHORT in result.get("build", ""):
            note = result["build"][result["build"].index(SHORT) + len(SHORT):].split(";")[0].rstrip(")")
            short[folder.name] = note.lstrip(": ")
            continue
        # Free travel or free items allowed (mod-support decision 6): never earned, whatever the file's kind says.
        policy = result.get("policy", {})
        free = [name for name in ("teleport", "freeItems") if policy.get(name)]
        if free:
            free_runs[folder.name] = free
        kinds.add("stage batch, non-qualifying" if stage_batch else "staged" if free else result["kind"])
        scenarios.add(result["scenario"])
        caps.add(activity_cap(result))
        hours = max(result["ticksRun"], 1) / TICKS_PER_HOUR
        players, best = {}, -1
        for name, p in result["players"].items():
            reached = [s for s in STAGES if s in p["stages"]]
            furthest = max((STAGES.index(s) for s in reached), default=-1)
            best = max(best, furthest)
            causes = {}
            for d in p["deaths"]:
                causes[cause_of(d["cause"])] = causes.get(cause_of(d["cause"]), 0) + 1
            deaths = len(p["deaths"]) + p.get("deathsNotListed", 0)
            lines = p.get("rescues", [])
            # Since F-29b an ask is a line of its own ("rescue asked: spell N, T ticks after its last progress"); a plan's
            # line is every other.
            asked = [ASKED.match(r["line"]) for r in lines if ASKED.match(r["line"])]
            asks = [int(m.group(2)) for m in asked if (m.group(1) or "1") == "1"]
            spells = [SPELL.match(r["line"]) for r in lines if SPELL.match(r["line"])]
            recipes = [r for r in lines if RECIPE.match(r["line"])]
            rescues = [r for r in lines if not r["line"].startswith("rescue asked") and not r["line"].startswith("rescue spell")
                       and not r["line"].startswith("rescue recipe")]
            players[name] = {"furthest": STAGES[furthest] if furthest >= 0 else "none", "furthestIndex": furthest,
                             "minutesTo": {s: round(p["stages"][s] / 1200, 1) for s in reached},
                             "deaths": deaths, "deathsPerHour": round(deaths / hours, 2), "causes": causes,
                             "stuckSpells": len(p["stuck"]) + p.get("stuckNotListed", 0),
                             "stuckMinutes": stuck_minutes(len(p["stuck"]) + p.get("stuckNotListed", 0), p.get("legLatchedTicks", 0)),
                             "legLatchedMinutes": round(p.get("legLatchedTicks", 0) / 1200, 1),
                             "rescues": len(rescues), "rescuesUnstuck": sum(1 for r in rescues if r["line"].endswith("-> unstuck")),
                             "rescueAsks": len(asked), "askSeconds": [round(t / 20, 1) for t in asks],
                             "rescueSpells": len(spells), "rescueSpellsOut": sum(1 for m in spells if m.group(1) == "out"),
                             "rescueRounds": sum(int(m.group(2) or 0) for m in spells),
                             "recipesTried": len(recipes),
                             "spellsOutByRecipe": sum(1 for r in lines if r["line"].endswith(": out by its recipe")),
                             "tokens": p.get("tokens", 0),
                             "metrics": metrics.get(str(log_of(folder)), {}).get(name)}
            # E-70a: the chunks it brought into its loaded area and held, per game hour of the run's ticks.
            if "chunkLoads" in p:
                players[name]["chunkLoads"] = p["chunkLoads"]
                players[name]["chunkMinutes"] = p["chunkMinutes"]
                players[name]["chunkLoadsPerHour"] = round(p["chunkLoads"] / hours, 1)
                players[name]["chunkMinutesPerHour"] = round(p["chunkMinutes"] / hours, 1)
            # E-71a: bridge blocks placed in its bridge runs, and how fast, over every run.
            if "bridgeBlocks" in p:
                players[name]["bridgeBlocks"] = p["bridgeBlocks"]
                players[name]["bridgeSeconds"] = p["bridgeSeconds"]
                if p["bridgeSeconds"] > 0:
                    players[name]["bridgeBlocksPerSecond"] = round(p["bridgeBlocks"] / p["bridgeSeconds"], 2)
        # F-26c: every death and every stuck spell in a bucket; a listed spell with no watchdog line found is "unmatched".
        found = stuck_kinds_of(log_of(folder), result["players"])
        for name, p in result["players"].items():
            players[name]["deathKinds"] = tally((death_kind(d) for d in p["deaths"]), DEATH_KINDS)
            kinds_found = found.get(name, [])[:len(p["stuck"])]
            players[name]["stuckKinds"] = tally(kinds_found, STUCK_KINDS)
            players[name]["stuckKinds"]["unmatched"] = len(p["stuck"]) - len(kinds_found)
        # Blocked for reconciliation (E-40): minutes and blocks, apart from stuck minutes.
        blocked = blocked_of(log_of(folder), result["ticksRun"])
        for name in players:
            players[name]["blockedForReconciliation"] = len(blocked.get(name, []))
            players[name]["blockedMinutes"] = round(sum(b["minutes"] for b in blocked.get(name, [])), 1)
            if blocked.get(name):
                players[name]["blocks"] = blocked[name]
        # Instant repeats (E-74): seconds lost to a step that ends as it begins, by step, apart from stuck minutes. None: no console.
        repeats = instant_repeats.repeats_of(folder, result)
        for name in players:
            mine = None if repeats is None else [{k: r[k] for k in ("step", "seconds", "times")} for r in repeats if r["player"] == name]
            players[name]["instantRepeatSeconds"] = None if mine is None else sum(r["seconds"] for r in mine)
            players[name]["instantRepeats"] = mine
        chatter = chatter_of(log_of(folder))
        minutes = max(result["ticksRun"], 1) / 1200
        chatter["linesPerMinute"] = round((chatter["talkLines"] + chatter["unaskedLines"]) / minutes, 3)
        # A faction world's audit (M-06i): what the World Record held and every locked rule it shows broken.
        factions = result.get("factions")
        per_seed[folder.name] = {"complete": result["complete"], "ticksRun": result["ticksRun"], "hours": round(hours, 2), "chatter": chatter,
                                 "factions": factions, "server": result.get("server"),
                                 **({"itemViolations": carried_in(result.get("items"))} if stage_batch else {}),
                                 "teamFurthest": STAGES[best] if best >= 0 else "none", "teamFurthestIndex": best,
                                 "teamDeathsPerHour": round(sum(p["deaths"] for p in players.values()) / hours, 2), "players": players}
        lost = [p["instantRepeatSeconds"] for p in players.values()]
        per_seed[folder.name]["teamInstantRepeatSeconds"] = None if None in lost else sum(lost)
        # E-70a: a night slept through passes in moments, so a run's ticks cover more of the world's days. The same counts
        # per game day (the Overworld's time of day's advance) beside those per game hour of ticks.
        days = result.get("days")
        if days is not None and days > 0:
            per_seed[folder.name]["days"] = round(days, 3)
            per_seed[folder.name]["teamDeathsPerDay"] = round(sum(p["deaths"] for p in players.values()) / days, 2)
            per_seed[folder.name]["teamStuckMinutesPerDay"] = round(sum(p["stuckMinutes"] for p in players.values()) / days, 2)
        if all("chunkLoads" in p for p in players.values()) and players:
            per_seed[folder.name]["teamChunkLoadsPerHour"] = round(sum(p["chunkLoads"] for p in players.values()) / hours, 1)
            per_seed[folder.name]["teamChunkMinutesPerHour"] = round(sum(p["chunkMinutes"] for p in players.values()) / hours, 1)
        # E-71a: the team's bridge blocks over the seconds its bridge runs took, where it bridged at all.
        bridge_seconds = sum(p.get("bridgeSeconds", 0) for p in players.values())
        if bridge_seconds > 0:
            per_seed[folder.name]["teamBridgeBlocksPerSecond"] = round(sum(p.get("bridgeBlocks", 0) for p in players.values()) / bridge_seconds, 2)
    team = {
        "teamFurthestIndex": spread([s["teamFurthestIndex"] for s in per_seed.values()]),
        "teamDeathsPerHour": spread([s["teamDeathsPerHour"] for s in per_seed.values()]),
        "stuckSpells": spread([sum(p["stuckSpells"] for p in s["players"].values()) for s in per_seed.values()]),
        "stuckMinutes": spread([round(sum(p["stuckMinutes"] for p in s["players"].values()), 1) for s in per_seed.values()]),
        "instantRepeatSeconds": spread([s["teamInstantRepeatSeconds"] for s in per_seed.values()]),
        "blockedForReconciliation": spread([sum(p.get("blockedForReconciliation", 0) for p in s["players"].values()) for s in per_seed.values()]),
        "blockedMinutes": spread([round(sum(p.get("blockedMinutes", 0) for p in s["players"].values()), 1) for s in per_seed.values()]),
        "rescues": spread([sum(p["rescues"] for p in s["players"].values()) for s in per_seed.values()]),
        "rescuesUnstuck": spread([sum(p["rescuesUnstuck"] for p in s["players"].values()) for s in per_seed.values()]),
        "rescueAsks": spread([sum(p.get("rescueAsks", 0) for p in s["players"].values()) for s in per_seed.values()]),
        "rescueSpells": spread([sum(p.get("rescueSpells", 0) for p in s["players"].values()) for s in per_seed.values()]),
        "rescueSpellsOut": spread([sum(p.get("rescueSpellsOut", 0) for p in s["players"].values()) for s in per_seed.values()]),
        "rescueRounds": spread([sum(p.get("rescueRounds", 0) for p in s["players"].values()) for s in per_seed.values()]),
        "recipesTried": spread([sum(p.get("recipesTried", 0) for p in s["players"].values()) for s in per_seed.values()]),
        "spellsOutByRecipe": spread([sum(p.get("spellsOutByRecipe", 0) for p in s["players"].values()) for s in per_seed.values()]),
        # Each seed's median game seconds from a spell's last progress to its ask, and every ask's, pooled.
        "askSeconds": spread([statistics.median(a) if a else None
                              for a in ([x for p in s["players"].values() for x in p.get("askSeconds", [])] for s in per_seed.values())]),
        "askSecondsPooled": spread([x for s in per_seed.values() for p in s["players"].values() for x in p.get("askSeconds", [])]),
        "tokens": spread([sum(p["tokens"] for p in s["players"].values()) for s in per_seed.values()]),
        "linesPerMinute": spread([s["chatter"]["linesPerMinute"] for s in per_seed.values()]),
        "talkLines": spread([s["chatter"]["talkLines"] for s in per_seed.values()]),
        "unaskedLines": spread([s["chatter"]["unaskedLines"] for s in per_seed.values()]),
        "silentMeetings": spread([s["chatter"]["silentMeetings"] for s in per_seed.values()]),
    }
    for key in ("days", "teamDeathsPerDay", "teamStuckMinutesPerDay", "teamChunkLoadsPerHour", "teamChunkMinutesPerHour",
                "teamBridgeBlocksPerSecond"):
        values = [s[key] for s in per_seed.values() if key in s]
        if values:
            team[key] = spread(values)
    for stage in STAGES:
        firsts = [min((p["minutesTo"][stage] for p in s["players"].values() if stage in p["minutesTo"]), default=None) for s in per_seed.values()]
        team["minutesTo_" + stage] = by_end(firsts)
        team["reached_" + stage] = sum(1 for f in firsts if f is not None)
    # F-26c: the build's stuck spells and deaths by bucket, over every seed.
    stuck_kinds, death_kinds = tally([], STUCK_KINDS + ["unmatched"]), tally([], DEATH_KINDS)
    for s in per_seed.values():
        for p in s["players"].values():
            for k, n in p["stuckKinds"].items():
                stuck_kinds[k] = stuck_kinds.get(k, 0) + n
            for k, n in p["deathKinds"].items():
                death_kinds[k] = death_kinds.get(k, 0) + n
    causes = {}
    for s in per_seed.values():
        for p in s["players"].values():
            for cause, n in p["causes"].items():
                causes[cause] = causes.get(cause, 0) + n
    return {"build": build_dir.name, "jar": build_jar, "otherJars": other_jars, "stopHung": hung, "seeds": sorted(per_seed), "missing": missing, "short": short,
            **({"stageBatch": stage_batch} if stage_batch else {}),
            "freeSwitches": free_runs, "kinds": sorted(kinds), "scenarios": sorted(scenarios),
            "activityCaps": sorted(caps),
            # What instantRepeatSeconds counts from: under these it says 0, so a later change of them is not a change in play.
            "instantRepeatLimits": {"endsPerGameSecond": instant_repeats.ENDS, "leastSeconds": instant_repeats.LEAST},
            "team": team, "deathCauses": dict(sorted(causes.items(), key=lambda kv: -kv[1])),
            "stuckKinds": stuck_kinds, "deathKinds": death_kinds, "perSeed": per_seed}


def carried_in(items):
    """(started with, other, untagged pickups) of a run's item ledger: the violations for what a player already held when it
    was started from a kept world, which the ledger counts since an earned run starts empty; every other; and the pickups of
    drops with no tag, as every drop that lay in the world when it was saved is. None without a ledger."""
    if not items or "violationCount" not in items:
        return None
    started = sum(" started with " in v for v in items.get("violations", []))
    return started, items["violationCount"] - started, items.get("untaggedPickups", 0)


def stage_lines(summary):
    """A stage batch's own words in the summary (E-40s): what it is, what its restart lost, and a table by world. Runs from
    one world are not independent, so they are counted within it and never pooled into one rate."""
    batch = summary["stageBatch"]
    lines = ["**STAGE BATCH, NON-QUALIFYING:** for diagnosis; it counts toward no rung and no exit batch."]
    if batch.get("stopOn"):
        lines.append("Each run was stopped on the first console line matching `%s`, or ran to its end." % batch["stopOn"])
    if batch.get("worlds"):
        lines += ["Each run started from a kept world. What that restart cost: %s." % batch["restartLoses"],
                  "The tables over all runs below pool runs from the same world: read them by world, here.",
                  "The item ledger counts one violation for each player that starts with items, as every player here does; those are said apart from any other. "
                  "A drop that lay in the world when it was saved has lost its source's tag, so picking it up can count one too: read any "
                  "other violation against the untagged pickups beside it, and against the console.", "",
                  "| World (seed) | Made by | Its stage line | Runs | Deaths, each run | Runs with blaze rods | Furthest stage, each run | Item violations, each run (carried in + other; untagged pickups) |", "| --- | --- | --- | --- | --- | --- | --- | --- |"]
        for seed, world in batch["worlds"].items():
            ran = [summary["perSeed"][r] for r in world["runs"] if r in summary["perSeed"]]
            deaths = [sum(p["deaths"] for p in s["players"].values()) for s in ran]
            furthest = [s["teamFurthestIndex"] for s in ran]
            found = [s.get("itemViolations") for s in ran]
            made = world.get("madeBy")
            lines.append("| %s | %s | %s | %d of %d | %s | %d of %d | %s | %s |" % (
                seed, "not recorded" if not made else "this build" if world["sameBuild"] else "**another build** (jar %s)" % made[:12], world["line"].split("]: ", 1)[-1].replace("|", "/"), len(ran), len(world["runs"]), ", ".join(map(str, deaths)) or "-",
                sum(f >= STAGES.index("blaze_rods") for f in furthest), len(ran), ", ".join(STAGES[f] if f >= 0 else "none" for f in furthest) or "-",
                ", ".join("%d + %d; %d" % tuple(v) if v else "not recorded" for v in found) or "-"))
        lines.append("")
    return lines


def activity_cap(result):
    """E-40c12a: the players' daily activity cap the run played under, as one line: the scenario's cap (the eval's operator
    policy, set openly) with the caps read back from the store, or the product's default when the scenario set none. A
    run record from before the field says so."""
    if "activityCap" not in result:
        return "not recorded (a run from before E-40c12a; the product default of 2 h unless set by hand)"
    hours = result.get("activityCapHours")
    stored = result.get("activityCapsStoredHours") or {}
    read = (", stored " + ", ".join("%s %g h" % (name, h) for name, h in sorted(stored.items()))) if stored else ", not read back"
    if hours is None:
        return "default 2 h, not set" + read
    return "%d h, set by the scenario (the eval's operator policy)%s" % (hours, read)


def stuck_minutes(spells, latched_ticks=0):
    """Game minutes the watchdog counted as stuck: three for each spell, the minutes of no progress after which it gives a
    spot up. Time spent on a move elsewhere that got nowhere, short of another spell, is not counted. With them, the End
    leg's latched ticks (F-25c6k3, slice e): time worked with still no headway after a step's one spell a stall, which
    earns no second spell but is stuck time all the same (run records without the field count 0)."""
    return 3 * spells if not latched_ticks else round(3 * spells + latched_ticks / 1200, 1)


def fmt(s, unit=""):
    if s is None:
        return "-"
    return "%s%s [%s to %s] (n=%d)" % (s["median"], unit, s["min"], s["max"], s["n"])


def distribution(summary):
    """F-26c: the build's stuck spells and deaths by bucket, as two lines and their shares."""
    out = []
    for key, label in (("stuckKinds", "Stuck spells by kind"), ("deathKinds", "Deaths by kind")):
        counts = summary.get(key)
        if not counts:
            continue
        total = sum(counts.values())
        shown = ["%s %d (%d%%)" % (k, n, round(100 * n / total)) for k, n in counts.items() if n] if total else []
        out += ["%s, all seeds (F-26c): %s." % (label, ", ".join(shown) or "none"), ""]
    return out


def repeat_lines(summary):
    """The time lost to instant repeats (E-74), by player and by step: a table of its own, as some of it lies inside stuck spells."""
    if not any("instantRepeatSeconds" in p for s in summary["perSeed"].values() for p in s["players"].values()):
        return []
    read = {seed: s for seed, s in summary["perSeed"].items() if s.get("teamInstantRepeatSeconds") is not None}
    unread = [seed for seed in summary["perSeed"] if seed not in read]
    rows = sorted(((seed, name, r) for seed, s in read.items() for name, p in s["players"].items() for r in p["instantRepeats"]),
                  key=lambda row: -row[2]["seconds"])
    played = sum(s["ticksRun"] * len(s["players"]) // 20 for s in read.values())
    lines = ["## Time lost to instant repeats (E-74)", "",
             "A step that ends as it begins and is asked for again at once, eight times or more a game second, thirty seconds or more in the run. "
             "**%d of %d player-seconds.** Some of it may lie inside stuck spells, so the two are never added." % (sum(r["seconds"] for _, _, r in rows), played)]
    if unread:
        lines.append("No console, so not read: %s." % ", ".join(unread))
    if rows:
        lines += ["", "| Seed | Player | Game seconds | Times | The step |", "| --- | --- | --- | --- | --- |"]
        lines += ["| %s | %s | %d | %d | %s |" % (seed, name, r["seconds"], r["times"], r["step"].replace("|", "/")) for seed, name, r in rows]
    return lines + [""]


def markdown(summary):
    lines = ["# Evaluation summary: %s" % summary["build"], ""]
    kind = " and ".join(summary["kinds"]) or "none"
    lines.append("Runs: %d seeds (%s), %s. Scenario: %s." % (len(summary["seeds"]), ", ".join(summary["seeds"]), kind.upper(),
                                                           "; ".join(summary["scenarios"]) or "none"))
    if summary.get("stageBatch"):
        lines += stage_lines(summary)
    if summary.get("activityCaps"):
        lines.append("Daily activity cap: %s." % "; ".join(summary["activityCaps"]))
    if "staged" in summary["kinds"]:
        lines.append("These runs are staged (something was kept or edits were off): they are not earned progress.")
    for seed, free in summary.get("freeSwitches", {}).items():
        lines.append("Seed %s ran with %s allowed: not earned, and no ladder counts it." % (seed, " and ".join(free)))
    if summary["missing"]:
        lines.append("No result from: %s." % ", ".join(summary["missing"]))
    for seed, came in summary.get("short", {}).items():
        lines.append("Not scored: seed %s, where not every starter came into the world (only %s did)." % (seed, came))
    for seed, jar in summary.get("otherJars", {}).items():
        lines.append("Seed %s ran on %s, the others on %s." % (seed, jar, summary["jar"]))
    for seed, stop in summary.get("stopHung", {}).items():
        killed = stop.get("killedAfter")
        lines.append("Seed %s: stop hung past Saving worlds, %s, dumps in %s (M-06k4a)." % (
            seed, "killed at %d s" % killed if killed is not None else "saved in the end", stop.get("dumps", "stall/")))
    if len(summary["seeds"]) < 10:
        lines.append("Fewer than ten seeds: too few to compare with another build.")
    lines += ["", "Medians, with the range across seeds in brackets.", "", "| Measure | Median [range] (seeds) |", "| --- | --- |"]
    t = summary["team"]
    lines.append("| The team's furthest stage (index in the list below) | %s |" % fmt(t["teamFurthestIndex"]))
    lines.append("| Deaths a game hour, the team | %s |" % fmt(t["teamDeathsPerHour"]))
    if "days" in t:
        lines.append("| The world's days over the run | %s |" % fmt(t["days"]))
        lines.append("| Deaths a game day, the team | %s |" % fmt(t["teamDeathsPerDay"]))
        lines.append("| Stuck game minutes a game day, the team | %s |" % fmt(t["teamStuckMinutesPerDay"]))
    if "teamChunkLoadsPerHour" in t:
        lines.append("| Chunk-loads a game hour, the team | %s |" % fmt(t["teamChunkLoadsPerHour"]))
        lines.append("| Chunk-minutes a game hour, the team | %s |" % fmt(t["teamChunkMinutesPerHour"]))
    if "teamBridgeBlocksPerSecond" in t:
        lines.append("| Bridge blocks a second, the team | %s |" % fmt(t["teamBridgeBlocksPerSecond"]))
    lines.append("| Stuck spells, the team | %s |" % fmt(t["stuckSpells"]))
    lines.append("| Stuck game minutes, the team | %s |" % fmt(t["stuckMinutes"]))
    if "instantRepeatSeconds" in t:
        lines.append("| Game seconds lost to instant repeats, the team (0: under the limits below; beside stuck minutes, never added to them) | %s |" % fmt(t["instantRepeatSeconds"]))
    if "blockedMinutes" in t:
        lines.append("| Blocked for reconciliation, game minutes, the team (apart from stuck) | %s |" % fmt(t["blockedMinutes"]))
        lines.append("| Blocks for reconciliation, the team | %s |" % fmt(t["blockedForReconciliation"]))
    lines.append("| Rescue plans, the team (of them, out) | %s (%s) |" % (fmt(t["rescues"]), fmt(t["rescuesUnstuck"])))
    if "rescueAsks" in t:
        lines.append("| Rescues asked (rounds), the team | %s |" % fmt(t["rescueAsks"]))
        if "rescueSpells" in t:
            lines.append("| Rescue spells ended, the team (of them, out; rounds in them) | %s (%s; %s) |"
                         % (fmt(t["rescueSpells"]), fmt(t["rescueSpellsOut"]), fmt(t["rescueRounds"])))
        if "recipesTried" in t:
            lines.append("| Rescue recipes tried first, the team (spells out by a recipe) | %s (%s) |"
                         % (fmt(t["recipesTried"]), fmt(t["spellsOutByRecipe"])))
        lines.append("| Game seconds from a spell's last progress to its ask: each seed's median / every ask | %s / %s |"
                     % (fmt(t["askSeconds"]), fmt(t["askSecondsPooled"])))
    lines.append("| Model tokens, the team | %s |" % fmt(t["tokens"]))
    if "linesPerMinute" in t:
        lines.append("| Lines spoken a game minute (between AI players, and said first to people) | %s |" % fmt(t["linesPerMinute"]))
        lines.append("| Lines between AI players said / said first to people / meetings noted with nobody to hear | %s / %s / %s |"
                     % (fmt(t["talkLines"]), fmt(t["unaskedLines"]), fmt(t["silentMeetings"])))
    for stage in STAGES:
        if t["reached_" + stage]:
            lines.append("| First to %s, game minutes (a seed not reaching it counted as later than all) | %s |"
                         % (stage, fmt_by_end(t["minutesTo_" + stage])))
    lines += ["", "Stages: " + ", ".join("%d %s" % (i, s) for i, s in enumerate(STAGES)) + ".", "",
              "Deaths by cause, all seeds: " + (", ".join("%s %d" % kv for kv in summary["deathCauses"].items()) or "none") + ".", ""]
    lines += distribution(summary)
    lines += repeat_lines(summary)
    lines += [
              "| Seed | Ticks run | Team furthest | Deaths/h | Per player: furthest, deaths, stuck spells, RunMetrics (done/blocked, worst repeat, recovered %, walks in vain) |",
              "| --- | --- | --- | --- | --- |"]
    for seed, s in summary["perSeed"].items():
        cells = []
        for name, p in s["players"].items():
            m = p["metrics"]
            extra = "" if not m else ", %d/%d, %d, %d%%, %d" % (m["done"], m["blocked"], m["worstRepeat"], m["recoveredPct"], m["walksInVain"])
            cells.append("%s: %s, %d, %d%s" % (name, p["furthest"], p["deaths"], p["stuckSpells"], extra))
        lines.append("| %s | %d%s | %s | %s | %s |" % (seed, s["ticksRun"], "" if s["complete"] else " (cut short)", s["teamFurthest"],
                                                     s["teamDeathsPerHour"], "; ".join(cells)))
    loads = {seed: s["server"] for seed, s in summary["perSeed"].items() if s.get("server")}
    if loads:
        lines += ["", "## The server's load", "",
                  "Each seed's mean tick (over the run, from the server's own last-hundred mean once a game second), its worst tick "
                  "and when it fell (ticks into the run), the ticks that took over 50 and over 200 ms, and its heap at most. A run "
                  "from before these were kept shows a dash for them.", "",
                  "| Seed | Mean tick, ms | Worst tick, ms | Worst at tick | Over 50 ms | Over 200 ms | Heap at most, MB |",
                  "| --- | --- | --- | --- | --- | --- | --- |"]
        for seed, l in loads.items():
            lines.append("| %s | %.2f | %.2f | %s | %s | %s | %d |" % (seed, l["tickMsMean"], l["tickMsWorst"], l.get("tickMsWorstAt", "-"),
                                                                    l.get("ticksOver50ms", "-"), l.get("ticksOver200ms", "-"), l["heapMbMax"]))
    audited = {seed: s["factions"] for seed, s in summary["perSeed"].items() if s.get("factions")}
    if audited:
        lines += ["", "## The faction world's audit (M-06i)", "",
                  "Every claim and capture decided again from the World Record by the rules, the safe zone, coins and the auction house's hand-overs.", "",
                  "| Seed | Audited | Factions | Claims | Captures | Sales | Kills | Rules broken |", "| --- | --- | --- | --- | --- | --- | --- | --- |"]
        broken = 0
        for seed, a in audited.items():
            c = a.get("counts", {})
            broken += len(a.get("violations", []))
            lines.append("| %s | %s | %s | %s | %s | %s | %s | %s |" % (seed, "yes" if a.get("audited") else "no: " + a.get("note", ""),
                         c.get("factions", "-"), c.get("claims", "-"), c.get("captures", "-"), c.get("sales", "-"), c.get("kills", "-"),
                         len(a.get("violations", []))))
        lines.append("")
        lines.append("No rule broken on any seed." if broken == 0 and all(a.get("audited") for a in audited.values())
                     else "RULES BROKEN or not audited: see each seed's eval-result.json.")
        for seed, a in audited.items():
            for v in a.get("violations", [])[:20]:
                lines.append("- seed %s: %s" % (seed, v))
    lines.append("")
    return "\n".join(lines)


def main():
    parser = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    parser.add_argument("build_dir")
    parser.add_argument("--no-metrics", action="store_true", help="skip RunMetrics (it builds the testkit through Gradle)")
    args = parser.parse_args()
    folder = Path(args.build_dir).resolve()
    summary = score(folder, not args.no_metrics)
    (folder / "summary.json").write_text(json.dumps(summary, indent=1) + "\n", encoding="utf-8")
    (folder / "summary.md").write_text(markdown(summary), encoding="utf-8")
    print(markdown(summary))


if __name__ == "__main__":
    main()
