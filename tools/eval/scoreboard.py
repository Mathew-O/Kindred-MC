#!/usr/bin/env python3
"""The daily scoreboard: one page, two panels, from finished run artifacts. Python 3 standard library only.

  tools/eval/scoreboard.py read e40 RUN COMMIT DATE STARTED FOLDER            E-40 goal play; FOLDER holds one folder a seed
  tools/eval/scoreboard.py read e73 RUN COMMIT DATE STARTED FOLDER VIEWS      E-73 open play; VIEWS holds each seed's recording
  tools/eval/scoreboard.py                                            write the page again from the kept numbers

"read" replaces that panel's numbers in docs/scoreboard.json and writes docs/scoreboard.md. Only the figures named here are
kept: no console line, place, name or message. A folder is found by its eval-result.json, so artifacts can be unpacked as
they come. A batch with an unfinished, staged or repeated seed is refused, not averaged. So is one with fewer worlds here than STARTED, the
number that were set going: a server that fell leaves no eval-result.json, and would go missing without a word.

"handOvers" in docs/scoreboard.json is typed in from the archive's own read, as its rows are private; the interval draws whole games
again, since one game can hold several hand-overs.

Stuck minutes are unclocked_stays.py's four columns, which need each seed's console.txt. Projects are counted by the runtime's
own notes (open_play.py "said"): none means no note of one, not proof that nothing was attempted.
"""
import concurrent.futures
import json
import math
import statistics
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
DATA, PAGE = ROOT / "docs" / "scoreboard.json", ROOT / "docs" / "scoreboard.md"
RESERVED = {"174715391", "975300345", "1558755810"}  # E-40's gate: never read here.
HOUR, MINUTE, STUCK_BAR = 72000, 1200, 24

# Targets as they were proposed, each with what became of it: never deleted, said when and why it changed.
RETIRED = "retired as a pass mark 2027-01-02 (%s): one batch of ten worlds cannot show it ([why](evidence/F-26f-same-build.md)). e40c22: %s"
DEATHS, STUCK = "median 6.5, interval 5 to 9", "median 60, interval 31 to 131"
TARGETS = [
    ("Goal play, by 9 January: deaths a game, the team", "5.5", RETIRED % ("Engineering and ChatGPT", DEATHS)),
    ("Goal play, by 9 January: minutes stuck a game, the team", "60", RETIRED % ("the same", STUCK)),
    ("Goal play, by 16 January: deaths a game, the team", "4.5", RETIRED % ("the same", DEATHS)),
    ("Goal play, by 16 January: minutes stuck a game, the team", "45", RETIRED % ("the same", STUCK)),
]

# Each row that no run can give yet, and the record that would.
MISSING = [
    ("Diversity of what it chooses to do", "a record of each choice with its options and source; today a finished step names only the code that offered it"),
    ("Persistence with a project", "each project's start, interruption, resumption and end, under one project id"),
    ("Adaptation to an obstacle or a changed place", "what the player observed and which options it had when it changed plan"),
    ("Social initiative", "open play with two or more players, and who began each exchange, unprompted"),
    ("Creativity in what it builds", "each finished structure with its site, its materials and whether it was copied, selected, changed or composed"),
    ("Whether memory changes what it does", "copies of one saved world with the memory kept and cleared. Games on this page start fresh and never restart, "
     "so the recall of places after a restart plays no part in them"),
    ("Learning carried to a new situation", "what it learned in one world tried in unfamiliar ones, against a player without it"),
]


def median_interval(values):
    """The narrowest interval between two ordered values that holds the median with 90% or more, and its exact coverage."""
    ordered, n = sorted(values), len(values)
    best = None
    for k in range(n // 2):
        coverage = 1 - 2 * sum(math.comb(n, i) for i in range(k + 1)) / 2 ** n
        if coverage >= 0.9:
            best = (ordered[k], ordered[n - 1 - k], coverage)
    return best


def share_interval(hits, n):
    """Wilson's 95% interval for a share."""
    z, p = 1.959964, hits / n
    middle, half = p + z * z / (2 * n), z * math.sqrt(p * (1 - p) / n + z * z / (4 * n * n))
    return max(0, (middle - half) / (1 + z * z / n)), min(1, (middle + half) / (1 + z * z / n))


def seed_folders(folder, started):
    found = {}
    for path in sorted(Path(folder).rglob("eval-result.json")):
        result = json.loads(path.read_text(encoding="utf-8"))
        seed = str(result["seed"])
        if seed in RESERVED:
            raise SystemExit("a reserved gate seed is in this folder: not read")
        if seed in found:
            raise SystemExit("seed %s is there twice" % seed)
        policy = result.get("policy") or {}
        if result.get("complete") is not True or result.get("kind") != "earned" or policy.get("teleport") or policy.get("freeItems"):
            raise SystemExit("seed %s is not a finished earned run" % seed)
        build = next((p / "build.json" for p in path.parents if (p / "build.json").is_file()), None)
        if build and json.loads(build.read_text(encoding="utf-8")).get("stageBatch"):
            raise SystemExit("seed %s is from a stage batch, never earned" % seed)
        found[seed] = (path.parent, result)
    if not found:
        raise SystemExit("no eval-result.json under %s" % folder)
    if len(found) != started:
        raise SystemExit("%d worlds started, %d with a result: %s" % (started, len(found), ", ".join(sorted(found))))
    return found


def deaths(result):
    return sum(len(p["deaths"]) + p.get("deathsNotListed", 0) for p in result["players"].values())


def first(result, stage):
    """Game minutes to the first player's stage; None when nobody reached it."""
    ticks = [p["stages"][stage] for p in result["players"].values() if stage in p["stages"]]
    return round(min(ticks) / MINUTE, 2) if ticks else None


def e40_seed(item):
    seed, (folder, result) = item
    import instant_repeats
    import unclocked_stays
    row, _ = unclocked_stays.game(folder)
    repeats = instant_repeats.repeats_of(folder, result)
    return {"seed": seed, "players": len(result["players"]), "hours": result["ticksRun"] / HOUR, "deaths": deaths(result),
            "officialStuckMinutes": round(row["official"], 2),
            "instantRepeatSeconds": None if repeats is None else sum(r["seconds"] for r in repeats),
            "stuckMinutes": round(sum(row[k] for k in ("official", "missed", "circles", "fourth")), 2),
            "ironPickaxe": first(result, "iron_pickaxe"), "portal": first(result, "portal_lit"), "dragon": first(result, "dragon")}


def e73_seed(item, views):
    seed, (folder, result) = item
    import open_play
    view = next((p.parent for p in sorted(Path(views).rglob("*.json.gz")) if p.parent.name == seed), None)
    if view is None:
        raise SystemExit("no recording of seed %s" % seed)
    read = open_play.read(folder, view)
    time = read["time"]
    return {"seed": seed, "players": len(result["players"]), "hours": result["ticksRun"] / HOUR, "deaths": deaths(result),
            "projectNotes": sum(n for kind, n in read["said"].items() if kind in ("base", "build", "ranch", "field", "horse")),
            "skillPercent": round(100 * time["skillRunning"] / (time["ticks"] - time["unobserved"]), 2), "distinctSteps": read["distinctCompleted"]}


def number(value):
    return "none" if value is None else "%.1f" % value if value != int(value) else "%d" % value


def measured(label, values, unit, bar, end=None):
    """A row for a figure each seed has. A seed that never got there counts as the run's whole length in the median."""
    filled = [end if v is None else v for v in values]
    interval = median_interval(filled)
    show = lambda v: "never" if end is not None and v == end else number(v) + unit
    span = "%s to %s (%d%%)" % (show(interval[0]), show(interval[1]), int(interval[2] * 100)) if interval else "too few seeds"
    mean = number(statistics.mean(filled)) + unit if None not in values else "not given: %d never did" % values.count(None)
    return "| %s | %s | %s | %s | %d | %s |" % (label, mean, show(statistics.median(filled)), span, len(values), bar)


def share(label, hits, n, bar):
    low, high = share_interval(hits, n)
    return "| %s | %d of %d | | %d%% to %d%% (95%%) | %d | %s |" % (label, hits, n, round(100 * low), round(100 * high), n, bar)


def panel(batch):
    seeds = batch["seeds"]
    return ["Build `%s`, [run %s](https://github.com/Mathew-O/Kindred-MC/actions/runs/%s) of %s. %d worlds, %s player%s each, %s game hours. Seeds: %s."
            % (batch["commit"][:9], batch["run"], batch["run"], batch["date"], len(seeds), seeds[0]["players"], "" if seeds[0]["players"] == 1 else "s",
               number(seeds[0]["hours"]), ", ".join(s["seed"] for s in seeds)), "",
            "| Measure, per world | Mean or count | Median | Interval | Worlds | Bar |", "| --- | --- | --- | --- | --- | --- |"]


def page(data):
    lines = ["# Scoreboard", "", "<!-- Written by tools/eval/scoreboard.py from docs/scoreboard.json. Do not edit by hand. -->", "",
             "How well players do, in two kinds of play. Each panel is its newest full batch, not today's main unless the build says so.", ""]
    lines += ["## Goal play (E-40): three players, told to beat the dragon", ""]
    e40 = data["e40"]
    s, n, end = e40["seeds"], len(e40["seeds"]), e40["seeds"][0]["hours"] * 60
    get = lambda key: [x[key] for x in s]
    lines += panel(e40)
    lines += [measured("Deaths, the team", get("deaths"), "", ""),
              measured("**Deaths, one player**", [x["deaths"] / x["players"] for x in s], "", ""),
              measured("Deaths a game hour, the team", [x["deaths"] / x["hours"] for x in s], "", "median 0.5 or less"),
              measured("Minutes stuck, the team (all four columns)", get("stuckMinutes"), " min", "see below"),
              measured("**Minutes stuck, one player** (all four columns)", [x["stuckMinutes"] / x["players"] for x in s], " min", ""),
              share("Worlds under %d minutes stuck" % STUCK_BAR, sum(v < STUCK_BAR for v in get("stuckMinutes")), n, "7 of 10"),
              measured("First iron pickaxe", get("ironPickaxe"), " min", "median under 30 min", end),
              share("Worlds with a portal lit", sum(v is not None for v in get("portal")), n, "7 of 10"),
              share("Worlds with the dragon killed", sum(v is not None for v in get("dragon")), n, "")]
    all_, official, played = sum(get("stuckMinutes")), sum(get("officialStuckMinutes")), sum(x["players"] * x["hours"] * 60 for x in s)
    lines += ["", "**Two advantages over a person.** Every score up to and including e40c22 was earned with them: furnaces and chests used through walls (E-75a), and "
              "full-strength hits straight after digging or placing (E-75b). Both are being removed. Later batches are not comparable with these on fights or cooking "
              "without saying so."]
    lines += ["", "**One player** is the team's figure shared out over the players of its world, so it is one player in a team of %d. What one does alone is not "
              "measured here ([why it matters](evidence/F-26f-same-build.md#one-player-or-three))." % s[0]["players"]]
    lines += ["", "**Two stuck figures, never mixed.** *All four columns*, the one in this table: %d minutes in the %d games, %.1f%% of %s player-minutes. "
              "*The official clock alone*, used by pages that read a batch step by step: %d. The other %d are minutes that clock does not count."
              % (round(all_), n, 100 * all_ / played, format(round(played), ","), round(official), round(all_) - round(official))]
    repeats = [x.get("instantRepeatSeconds") for x in s]
    lines += ["", "**Instant repeats** (a step that ends as it begins, asked for again at once; never added to the stuck minutes): "
              + ("unknown, %d of %d games not read for it." % (repeats.count(None), n) if None in repeats
                 else "%s of %s player-seconds in the %d games, counted from 30 seconds a step, so 0 means under that, not never." % (format(sum(repeats), ","), format(round(played * 60), ","), n))
              + " What took e40c22's stuck time: [Simulation's read](evidence/eval/e40c22-lost-time.md)."]
    lines += ["", "## Open play (E-73): one player, no goal given", ""]
    e73 = data["e73"]
    s, n = e73["seeds"], len(e73["seeds"])
    get = lambda key: [x[key] for x in s]
    lines += panel(e73)
    lines += [share("Worlds with any project noted", sum(v > 0 for v in get("projectNotes")), n, "none set"),
              measured("Time with a skill running", get("skillPercent"), "%", "none set"),
              measured("Different steps finished", get("distinctSteps"), "", "none set"),
              measured("Deaths", get("deaths"), "", "none set")]
    h = data["handOvers"]
    lines += ["", "## Hand-overs: did the piece arrive?", "",
              "From the archive's earned games, all builds together (%d games with a hand-over, %d builds), read %s. Staged starts are left out." % (h["games"], h["builds"], h["date"]), "",
              "| Measure | Count | Share | Interval |", "| --- | --- | --- | --- |",
              "| **Seen to reach the teammate** | %d of %d | %.0f%% | %d%% to %d%% (95%%, by whole games) |" % (h["verified"], h["recorded"], 100 * h["verified"] / h["recorded"], *h["interval"]),
              "| Seen not to | %d of %d | %.0f%% | |" % (h["refuted"], h["recorded"], 100 * h["refuted"] / h["recorded"]),
              "| Not known | %d of %d | %.0f%% | |" % (h["unknown"], h["recorded"], 100 * h["unknown"] / h["recorded"]), "",
              "In these builds \"handed over\" meant tossed. This is the number the repair of F-25c4ij has to move; games after it are counted apart."]
    lines += ["", "## Targets", "", "None is set. Retired ones stay as history.", "", "| Target | Proposed 2027-01-02 | Now |", "| --- | --- | --- |"]
    lines += ["| %s | %s | %s |" % row for row in TARGETS]
    lines += ["", "## Not measurable yet", "", "| Measure | Value |", "| --- | --- |"]
    lines += ["| %s | not measurable yet: needs %s |" % row for row in MISSING]
    lines += ["", "## How to read it", "",
              "- **One world is one sample.** The interval for a median runs between two of the worlds' own values and its exact chance of holding the "
              "median is in brackets; for a count it is Wilson's. With five or ten worlds both are wide.",
              "- **E-40's ten worlds are the same ones each batch** and have been worked on, so its figures describe those worlds, not new ones. "
              "E-73's are five development worlds.",
              "- **One batch of ten worlds shows only a large change:** by [the estimate](evidence/F-26f-same-build.md), about 3 to 4 deaths a game. "
              "A smaller move from one batch to the next is not evidence of anything.",
              "- The two panels are different experiments. Do not compare a figure across them.",
              "- Minutes stuck add the three players' time and all four stuck columns of `tools/eval/unclocked_stays.py`. Stuck time is not measured in open play: "
              "its clock runs only under a goal.",
              "- A skill running is not the same as useful activity: waiting while hurt counts as one.",
              "- \"Project noted\" means the runtime wrote a base, build, ranch, field or horse line. No line is no note, not proof that nothing was tried.",
              "", "To refresh: unpack a batch's seed artifacts and run `tools/eval/scoreboard.py read` (its header has the commands).", ""]
    return "\n".join(lines)


def main(args):
    sys.path.insert(0, str(Path(__file__).resolve().parent))
    data = json.loads(DATA.read_text(encoding="utf-8")) if DATA.is_file() else {}
    if args:
        if args[0] != "read" or len(args) < 2 or args[1] not in ("e40", "e73") or len(args) != (7 if args[1] == "e40" else 8) or not args[5].isdigit():
            raise SystemExit(__doc__)
        found = sorted(seed_folders(args[6], int(args[5])).items(), key=lambda item: int(item[0]))
        with concurrent.futures.ProcessPoolExecutor() as pool:
            jobs = [pool.submit(e40_seed, item) if args[1] == "e40" else pool.submit(e73_seed, item, args[7]) for item in found]
            seeds = [job.result() for job in jobs]
        if len({(s["players"], s["hours"]) for s in seeds}) != 1:
            raise SystemExit("the worlds differ in players or length: not one batch")
        data[args[1]] = {"run": args[2], "commit": args[3], "date": args[4], "seeds": seeds}
        DATA.write_text(json.dumps(data, indent=1, sort_keys=True) + "\n", encoding="utf-8")
    if {"e40", "e73", "handOvers"} - set(data):
        raise SystemExit("one panel has no numbers yet: read it too")
    PAGE.write_text(page(data), encoding="utf-8")


if __name__ == "__main__":
    main(sys.argv[1:])
