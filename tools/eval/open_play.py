#!/usr/bin/env python3
"""What one unassigned player spent its run on (E-73): time with a skill running and without, the distinct steps it finished, the
steps refused again and again, and the lines in which the runtime itself says why it began something. Read-only.

Python 3 standard library only. Usage:
  tools/eval/open_play.py SEED_FOLDER [--view VIEW_FOLDER] [--player NAME]     (JSON on stdout)

Time comes from the recording (run.py --view events, one sample each 20 ticks; on Actions the e40-view-<seed> artifact), the rest
from the seed's console.txt. What it does not say:
- "noSkill" is a sample with no skill running. That covers idling, deciding and the gaps between two steps: it is not a verdict
  that the player had nothing to do. native_wait and native_sleep are skills, so they are listed by name, not as noSkill.
- A stretch with no sample (dropped frames, or the player not in the world) is "unobserved", never counted as idle.
- The console carries no run tick, so refused steps are counted, not timed.
- "said" quotes the runtime's own notes. A kind of note is not by itself proof of where a project came from: trace it in the code.
"""
import argparse
import collections
import gzip
import json
import re
import sys
from pathlib import Path

STRIDE = {"events": 20, "light": 10, "standard": 5, "diagnostic": 2}
LINE = re.compile(r"^\[\d\d:\d\d:\d\d\] \[[^\]]*\](?: \(Kindred\)|:) (.*)$")
OUTCOME = re.compile(r"^(\S+) (native_\w+) (COMPLETED|BLOCKED|CANCELLED)(?:: (.*?))?(?: \[(.*)\])?$")
SAID = re.compile(r"^(\S+) (base|build|ranch|field|horse|life|lesson): (.*)$")


def segments(view):
    """The recording's segments in order; none for a folder without one."""
    files = sorted(Path(view).glob("*.json.gz"), key=lambda p: int(p.name.split(".")[0])) if Path(view).is_dir() else []
    for path in files:
        with gzip.open(path, "rt", encoding="utf-8") as f:
            yield json.load(f)


def time_spent(parts, player, ticks):
    """Ticks by skill from the samples, each standing for the ticks to the next one, a stride at most; the rest unobserved."""
    samples, stride = [], None
    for part in parts:
        stride = STRIDE[part["profile"]]
        for frame in part["frames"]:
            here = next((p for p in frame["players"] if p["name"] == player), None)
            samples.append((frame["tick"], here))
    if not samples:
        return None
    by, longest, run = collections.Counter(), 0, 0
    for i, (tick, here) in enumerate(samples):
        following = samples[i + 1][0] if i + 1 < len(samples) else ticks
        held = max(0, min(stride, following - tick, ticks - tick))
        if here is None or "intent" not in here:
            kind = None
        elif here["health"] <= 0:
            kind = "dead"
        else:
            kind = "noSkill" if here["intent"]["skill"] == "idle" else here["intent"]["skill"]
        if kind:
            by[kind] += held
        run = run + held if kind == "noSkill" else 0
        if held < following - tick:
            longest, run = max(longest, run), 0  # The samples stop here: what went on between is not known.
        longest = max(longest, run)
    skills = {k: v for k, v in sorted(by.items()) if k not in ("noSkill", "dead")}
    return {"ticks": ticks, "skillRunning": sum(skills.values()), "noSkill": by["noSkill"], "dead": by["dead"],
            "unobserved": ticks - sum(by.values()), "longestNoSkill": longest, "bySkill": skills}


def steps(lines, player):
    """The steps the console says ended, and the runtime's notes, for one player."""
    ended, done, refused, said, quoted = collections.Counter(), collections.Counter(), collections.Counter(), collections.Counter(), {}
    for line in lines:
        stamped = LINE.match(line.rstrip("\n"))
        if not stamped:
            continue
        m = OUTCOME.match(stamped.group(1))
        if m and m.group(1) == player:
            skill, state, why, label = m.group(2), m.group(3), m.group(4) or "", m.group(5) or ""
            ended[state.lower()] += 1
            if state == "COMPLETED":
                done[(skill, label)] += 1
            elif state == "BLOCKED":
                refused[(skill, why, label)] += 1
            continue
        m = SAID.match(stamped.group(1))
        if m and m.group(1) == player:
            said[m.group(2)] += 1
            notes = quoted.setdefault(m.group(2), [])
            if m.group(3) not in notes and len(notes) < 20:
                notes.append(m.group(3))
    again = [(key, n) for key, n in refused.most_common() if n > 1]
    return {"ended": dict(ended), "distinctCompleted": len(done), "completed": [{"skill": s, "label": l, "times": n} for (s, l), n in done.most_common(40)],
            "refusedAgain": sum(n - 1 for _, n in again), "mostRefused": [{"skill": s, "why": w, "label": l, "times": n} for (s, w, l), n in again[:20]],
            "said": dict(said), "quoted": quoted}


def read(folder, view=None, player=None):
    folder = Path(folder)
    result = json.loads((folder / "eval-result.json").read_text(encoding="utf-8"))
    names = list(result["players"])
    if player is None:
        if len(names) != 1:
            raise ValueError("%d players in the result: name one with --player" % len(names))
        player = names[0]
    if player not in names:
        raise ValueError("no such player in the result: %s" % player)
    with open(folder / "console.txt", encoding="utf-8", errors="replace") as console:
        found = steps(console, player)
    return {"seed": result["seed"], "scenario": result["scenario"], "kind": result["kind"], "complete": result["complete"], "player": player,
            "days": result.get("days"), "deaths": len(result["players"][player]["deaths"]) + result["players"][player].get("deathsNotListed", 0),
            "stages": result["players"][player]["stages"],
            "time": time_spent(segments(view or folder / "view"), player, result["ticksRun"]), **found}


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    parser.add_argument("folder")
    parser.add_argument("--view")
    parser.add_argument("--player")
    args = parser.parse_args(argv)
    try:
        print(json.dumps(read(args.folder, args.view, args.player), indent=1))
    except (OSError, ValueError, KeyError) as wrong:
        print("Not read: %r" % wrong, file=sys.stderr)
        return 2
    return 0


if __name__ == "__main__":
    sys.exit(main())
