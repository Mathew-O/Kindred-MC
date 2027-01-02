#!/usr/bin/env python3
"""F-25c4ik: what happened between a respawn and a death within 600 ticks of the one before it. Read-only; standard library.

Usage: python3 -I relives.py CONSOLE[.gz] [VIEW_FOLDER [REPLAY_FOLDER]] [-v]     (JSON on stdout)

One console of one run. A "short life" is a death at most 600 ticks after the same player's last. Everything is counted over
the short lives alone, and "lives" is all later lives for comparison. With VIEW_FOLDER (one player, a sample each 20 ticks)
it adds the first hurt and the way moved; with REPLAY_FOLDER, which mobs stood in the kept box as it woke. A file this needs
and does not find leaves its counts out. Directions: north is -z.
"""
import collections
import gzip
import json
import math
import re
import sys
from pathlib import Path

DIED = re.compile(r"INFO\]: (\w+) died at (-?\d+), (-?\d+), (-?\d+): (.*?) \(tick (\d+), (\w+), (under [a-z ]+), hunger (\d+), armour (\d+), holding ([^,]+), .*?doing \"(.*?)\" in")
WOKE = re.compile(r"INFO\]: (\w+) respawned at (-?\d+), (-?\d+), (-?\d+)")
STEP = re.compile(r"INFO\]: (\w+) (native_\w+) (COMPLETED|BLOCKED|CANCELLED)(?:: (.*?))?(?: \[(.*)\])?$")
NOHEAD = re.compile(r"INFO\]: (\w+) retreat (\w+) no headway")
HURT = re.compile(r"INFO\]: (\w+) hurt fast: .*?; health ([\d.]+), .*?mobs within 8 \{(.*?)\}")
FIGHT = re.compile(r"INFO\]: (\w+) (?:fight ends|fights )")
WALKERS = ("Husk", "Zombie", "Drowned", "Spider", "Zombie Villager", "Cave Spider")


def opened(path):
    return gzip.open(path, "rt", encoding="utf-8", errors="replace") if str(path).endswith(".gz") else open(path, encoding="utf-8", errors="replace")


def killer(cause):
    m = re.search(r"(?:by|escape|fighting) (?:an? )?([A-Z][\w ]+?)(?: using.*)?$", cause)
    return m[1] if m else re.sub(r"^\w+ ", "", cause)


def lives(console):
    """Each life that began with a respawn and ended in a death, with its console lines read."""
    last, live, out = {}, {}, []
    with opened(console) as f:
        for line in f:
            line = line.rstrip("\n")
            if m := WOKE.search(line):
                live[m[1]] = {"player": m[1], "woke": tuple(map(int, m.group(2, 3, 4))), "steps": collections.Counter(), "blocked": collections.Counter(),
                              "nohead": collections.Counter(), "near": [], "fights": 0}
            elif m := DIED.search(line):
                d = {"at": tuple(map(int, m.group(2, 3, 4))), "by": killer(m[5]), "tick": int(m[6]), "time": m[7], "sky": m[8] == "under the sky",
                     "food": int(m[9]), "armour": int(m[10]), "hand": m[11], "doing": m[12]}
                life = live.pop(m[1], None)
                if life and m[1] in last:
                    life.update(d, before=last[m[1]])
                    out.append(life)
                last[m[1]] = d
            elif m := STEP.search(line):
                if m[1] in live:
                    live[m[1]]["steps"][m[2] + " " + m[3]] += 1
                    if m[3] == "BLOCKED":
                        live[m[1]]["blocked"][(m[4] or "")[:60]] += 1
            elif m := NOHEAD.search(line):
                if m[1] in live:
                    live[m[1]]["nohead"][m[2]] += 1
            elif m := HURT.search(line):
                if m[1] in live:
                    live[m[1]]["near"].append((float(m[2]), m[3]))
            elif m := FIGHT.search(line):
                if m[1] in live:
                    live[m[1]]["fights"] += 1
    return out


def flat(a, b):
    return math.hypot(a[0] - b[0], a[2] - b[2])


def mid(values):
    v = sorted(values)
    return round(v[len(v) // 2], 1) if v else None


def main(argv):
    verbose = "-v" in argv
    args = [a for a in argv if a != "-v"]
    every = lives(args[0])
    short = [x for x in every if x["tick"] - x["before"]["tick"] <= 600]
    count = collections.Counter
    walked = [x for x in short if x["by"] in WALKERS]
    out = {
        "lives": len(every), "short": len(short), "shortByKiller": count(x["by"] for x in short).most_common(),
        "sameKindAsLast": sum(x["by"] == x["before"]["by"] for x in short),
        "walkers": len(walked), "walkersOnlyOneMobNear": sum(bool(x["near"]) and all(re.fullmatch(r"\w+=1", n) for _, n in x["near"]) for x in walked),
        "walkersWithAHurtLine": sum(bool(x["near"]) for x in walked),
        "night": sum(x["time"] == "night" for x in short), "underSky": sum(x["sky"] for x in short),
        "emptyHand": sum(x["hand"] == "nothing" for x in short), "noArmour": sum(x["armour"] == 0 for x in short),
        "foodAtDeathLowest": min((x["food"] for x in short), default=None), "foodAtDeathUnder17": sum(x["food"] < 17 for x in short),
        "wokeFromLastDeath": mid(flat(x["woke"], x["before"]["at"]) for x in short), "wokeWithin32OfLastDeath": sum(flat(x["woke"], x["before"]["at"]) <= 32 for x in short),
        "diedFromWaking": mid(flat(x["woke"], x["at"]) for x in short), "ticksLived": mid(x["tick"] - x["before"]["tick"] - 20 for x in short),
        "doingAtDeath": count(x["doing"] for x in short).most_common(8),
        "steps": sum((x["steps"] for x in short), count()).most_common(12), "blocked": sum((x["blocked"] for x in short), count()).most_common(6),
        "livesWithRetreat": sum(any(k.startswith("native_retreat") for k in x["steps"]) for x in short),
        "livesWithNoHeadway": sum(bool(x["nohead"]) for x in short), "noHeadwayWay": sum((x["nohead"] for x in short), count()).most_common(),
        "livesWithAttackOrFight": sum(x["fights"] > 0 or any("native_attack" in k or "native_fight" in k for k in x["steps"]) for x in short),
        "livesWithNoStep": sum(not x["steps"] for x in short),
    }
    if len(args) > 1:
        frames = []
        for path in sorted(Path(args[1]).glob("*.json.gz"), key=lambda p: int(p.name.split(".")[0])):
            with gzip.open(path, "rt", encoding="utf-8") as f:
                frames += json.load(f)["frames"]
        offset = None
        deaths = [e["tick"] for x in frames for e in x["events"] if e["kind"] == "death"]
        said = [x["before"]["tick"] for x in every[:1]] + [x["tick"] for x in every]
        if deaths and said:
            offset = said[0] - deaths[0]
        rows = []
        for x in short:
            a, b = x["before"]["tick"] + 21 - offset, x["tick"] - offset
            seen = [(f["tick"], f["players"][0]) for f in frames if a <= f["tick"] < b and f["players"][0]["health"] > 0]
            hurts = [e["tick"] for f in frames if a <= f["tick"] <= b + 20 for e in f["events"] if e["kind"] == "damage" and a <= e["tick"] <= b]
            if not seen or not hurts:
                continue
            first = hurts[0]
            quiet = [p for t, p in seen if t < first]
            skills = [p["intent"]["skill"] for t, p in seen if t >= first]
            rows.append({"health": seen[0][1]["health"], "food": seen[0][1]["food"], "firstHurt": first - a, "hurtToDeath": b - first,
                         "movedBefore": math.dist((quiet[0]["x"], quiet[0]["z"]), (quiet[-1]["x"], quiet[-1]["z"])) if quiet else None,
                         "dx": x["at"][0] - x["woke"][0], "dz": x["at"][2] - x["woke"][2], "skills": skills,
                         "items": bool(seen[-1][1]["inventory"]), "walker": x["by"] in WALKERS})
        after = count(s for r in rows for s in r["skills"])
        out["view"] = {"read": len(rows), "tickOffset": offset, "healthFirstSampleUnder20": sum(r["health"] < 20 for r in rows), "foodFirstSampleUnder20": sum(r["food"] < 20 for r in rows),
                       "firstHurtMedian": mid(r["firstHurt"] for r in rows), "firstHurtToDeathMedian": mid(r["hurtToDeath"] for r in rows),
                       "stillUntilFirstHurt": sum(r["movedBefore"] is None or r["movedBefore"] < 1.5 for r in rows),
                       "livesEndingWithAnItem": sum(r["items"] for r in rows), "samplesFromFirstHurt": after.most_common(6),
                       "walkersEndedNorthSouthEastWest": [sum(r["walker"] and t(r) for r in rows) for t in (
                           lambda r: r["dz"] < 0 and -r["dz"] >= abs(r["dx"]), lambda r: r["dz"] > 0 and r["dz"] >= abs(r["dx"]),
                           lambda r: r["dx"] > abs(r["dz"]), lambda r: -r["dx"] > abs(r["dz"]))]}
    if len(args) > 2:
        wakes = {}
        for path in Path(args[2]).rglob("replay.json"):
            d = json.loads(path.read_text(encoding="utf-8"))
            if d["kind"] == "respawn":
                text = (path.parent / "replay.snbt").read_text(encoding="utf-8")
                wakes[(tuple(d["death"]), d["tick"] - d["deathAgo"])] = re.findall(r'id: "minecraft:(\w+)"', "\n".join(
                    line for line in text.splitlines() if line.startswith("{blockPos")))
        kept = [(x, wakes[(x["before"]["at"], t)]) for x in short for t in (x["before"]["tick"], x["before"]["tick"] + 1, x["before"]["tick"] - 1) if (x["before"]["at"], t) in wakes]
        out["replays"] = {"wakingsKept": len(kept), "killersKindInTheBoxOnWaking": sum(x["by"].lower().replace(" ", "_") in mobs for x, mobs in kept)}
    print(json.dumps(out, indent=None if verbose else 1, default=str))
    if verbose:
        for x in short:
            print(json.dumps({k: v for k, v in x.items()}, default=str))


if __name__ == "__main__":
    main(sys.argv[1:])
