#!/usr/bin/env python3
"""F-26f: the one-player games of a build, read by world. Python 3 standard library only.

  tools/eval/one_player.py --plays 4 FOLDER                       a reference: every world x Kindred, Sol, Echo x 4 plays (120 games)
  tools/eval/one_player.py --plays 4 FOLDER --with 2 OTHER         another build's games (2 plays, 60 games) less the reference's plays 1 and 2
  ... --record-differs                                              the same, when the players' record was on in one of the two and off in the other

FOLDER holds the batches as they were unpacked. Each batch is ten worlds of one player's one play, named ...-<player>-p<play>; a game that
did not finish is played again in a batch named ...-<player>-p<play>-again.

THE UNIT IS THE WORLD. All of a world's games are averaged first, so twelve games in one world count as one, and every interval is over the
ten worlds. More games in a world make its average steadier; they never add a world.

A game runs its 288,000 ticks whatever happens in it: EvalBootstrap ends one only at its ticks, and not at a death or at the dragon's. So fewer
ticks always mean that the server stopped, and a game is never refused for having reached its goal.

A game played again replaces one that did not finish. That is right for a server that fell by itself and wrong if the play made it fall, as the
worst games would then be dropped. So each is named with how it ended: its exit, its minutes and its console's last lines. With three or more
nothing is read until --replays-agreed says how many were looked at and agreed to.

Nothing is printed of how the games went until every one is there: so no half is read before the other. A game still missing after its second
try is let through only by --missing with its name (world/player/play; --missing-other for the other build's), and is said. Every game must have run one and the same jar, and with the
players' record (F-26e) on in all of them or in none.

Another build's games are paired with the reference's of the same world, player and play. The reference's further plays are not used for it.
"""
import collections
import json
import math
import re
import statistics
import sys
from pathlib import Path

import scoreboard

WORLDS = ["101", "202", "303", "404", "505", "606", "707", "8675309", "20261030", "31102026"]
PLAYERS = ["Kindred", "Sol", "Echo"]
NAME = re.compile(r"-(kindred|sol|echo)-p(\d+)(-again)?$", re.I)
T9, CHI_LOW, CHI_HIGH = 2.262, 3.247, 20.483  # 95%, two-sided: t on 9 degrees of freedom; chi-square on 10, for a mean square about zero.


def how_it_ended(run):
    """Of a game that did not finish: its exit, its minutes, and the last three lines of its console."""
    about = json.loads((run / "run.json").read_text(encoding="utf-8"))
    console = run / "console.txt"
    last = [x.strip()[:200] for x in console.read_text(encoding="utf-8", errors="replace").splitlines() if x.strip()][-3:] if console.is_file() else []
    return "exit %s after %.0f min; %s" % (about.get("exit"), (about.get("seconds") or 0) / 60, " | ".join(last) or "no console")


def collect(folder, plays, missing=(), agreed=0):
    """{(world, player, play): (folder, result)} the one jar, and {label: how it ended} of each that did not finish at first; SystemExit, naming what is wrong, unless the whole plan is there."""
    planned = {"%s/%s/%d" % (w, p, n): (w, p, n) for w in WORLDS for p in PLAYERS for n in range(1, plays + 1)}
    found, failed, jars, wrong = {}, {}, collections.Counter(), []
    again, recorded = set(), collections.Counter()
    for build in sorted(Path(folder).rglob("build.json")):
        about = json.loads(build.read_text(encoding="utf-8"))
        named = NAME.search(about["build"])
        if about.get("stageBatch") or not named:
            wrong.append("%s is not one of these batches" % about["build"])
            continue
        for run in sorted(p for p in build.parent.iterdir() if (p / "run.json").is_file()):
            key = (run.name, named[1].capitalize(), int(named[2]))
            label, at = "%s/%s/%d" % key, run / "eval-result.json"
            result = json.loads(at.read_text(encoding="utf-8")) if at.is_file() else {}
            if label not in planned:
                wrong.append("%s is not in the plan" % label)
            elif not result or result.get("complete") is not True:
                failed[label + (" (again)" if named[3] else "")] = how_it_ended(run)
            elif result.get("kind") != "earned" or list(result["players"]) != [key[1]] or str(result["seed"]) != key[0] or result["ticksRun"] != 288000:
                wrong.append("%s is not an earned 288,000-tick game of %s alone" % (label, key[1]))
            elif key in found:
                wrong.append("%s is there twice" % label)
            else:
                found[key] = (run, result)
                if named[3]:
                    again.add(label)
                about_run = json.loads((run / "run.json").read_text(encoding="utf-8"))
                jars[about_run.get("jarSha256")] += 1
                recorded[{True: "on", False: "off"}.get(about_run.get("recorder"), "not said")] += 1
    gone = [label for label, key in planned.items() if key not in found]
    if sorted(gone) != sorted(missing):
        wrong.append("%d games planned, %d finished. Missing: %s" % (len(planned), len(found), ", ".join(gone) or "none, but some were said to be"))
    for label in again - set(failed):
        failed[label] = "nothing of it was kept, so why is unknown"
    replayed = len({label.split(" ")[0] for label in failed})
    if replayed >= 3 and replayed != agreed:
        wrong.append("%d games did not finish at first: to be looked at and agreed to before anything is read (--replays-agreed %d)" % (replayed, replayed))
    if len(jars) > 1 or None in jars:
        wrong.append("not one jar for all: %s" % dict(jars))
    if len(recorded) > 1 or "not said" in recorded:
        wrong.append("the players' record was not on in all or off in all: %s" % dict(recorded))
    if wrong:
        raise SystemExit("\n".join(["Not read:"] + wrong + ["Did not finish: %s, %s" % x for x in sorted(failed.items())]))
    return found, next(iter(jars)), failed


def worlds(values, keep=lambda play: True):
    """Each world's average over its games: ten numbers, in WORLDS' order."""
    out = []
    for world in WORLDS:
        mine = [v for (w, _, play), v in values.items() if w == world and keep(play)]
        if not mine:
            raise SystemExit("world %s has no game" % world)
        out.append(statistics.mean(mine))
    return out


def over_worlds(ten):
    """(mean, low, high): the 95% t interval over the ten worlds."""
    mean, half = statistics.mean(ten), T9 * statistics.stdev(ten) / math.sqrt(len(ten))
    return mean, mean - half, mean + half


def spread(differences):
    """(root mean square, low, high): how far one world's average moves with nothing changed."""
    square = sum(d * d for d in differences)
    return math.sqrt(square / 10), math.sqrt(square / CHI_HIGH), math.sqrt(square / CHI_LOW)


def recorder(games):
    """Whether the players' record was on in these games: collect() lets no set through that mixes."""
    return "on" if json.loads((next(iter(games.values()))[0] / "run.json").read_text(encoding="utf-8"))["recorder"] else "off"


def deaths(games):
    return {key: scoreboard.deaths(result) for key, (_, result) in games.items()}


def stuck(games):
    import unclocked_stays
    return {key: unclocked_stays.game(folder)[0]["official"] for key, (folder, _) in games.items()}


def tell(failed):
    print("  games that did not finish at first: %d" % len({label.split(" ")[0] for label in failed}))
    for label, how in sorted(failed.items()):
        print("  did not finish: %s, %s" % (label, how))


def said(label, ten, unit=""):
    return "%s: %.2f%s, 95%% over the ten worlds %.2f to %.2f" % ((label,) + (lambda m: (m[0], unit, m[1], m[2]))(over_worlds(ten)))


def main(argv):
    def take(flag, count):
        if flag not in argv:
            return None
        i = argv.index(flag)
        got, argv[i:i + 1 + count] = argv[i + 1:i + 1 + count], []
        return got
    plays, other, missing, lacks = take("--plays", 1), take("--with", 2), take("--missing", 1), take("--missing-other", 1)
    agreed = int((take("--replays-agreed", 1) or ["0"])[0])
    differs = take("--record-differs", 0) is not None
    if not plays or len(argv) != 1 or (other and int(other[0]) > int(plays[0])):
        raise SystemExit(__doc__)
    plays = int(plays[0])
    games, jar, failed = collect(argv[0], plays, missing[0].split(",") if missing else (), agreed)
    print("Reference: %d games planned, %d read; worlds: 10; the players' record %s; jar %s" % (30 * plays, len(games), recorder(games), jar))
    tell(failed)
    if not other:
        for label, of, claim in (("Deaths a game", deaths(games), ""), ("Minutes stuck a game, the official clock (no claim)", stuck(games), "")):
            first, second = worlds(of, lambda n: n <= plays // 2), worlds(of, lambda n: n > plays // 2)
            change = [b - a for a, b in zip(first, second)]
            print(said(label, worlds(of)))
            print("  by world: " + ", ".join("%s %.2f" % x for x in zip(WORLDS, worlds(of))))
            print("  " + said("second half less first, nothing changed", change))
            print("  one world moved by %.2f (95%%: %.2f to %.2f)" % spread(change))
        return
    theirs, its, failed = collect(other[1], int(other[0]), lacks[0].split(",") if lacks else (), agreed)
    print("Other build: %d games planned, %d read; the players' record %s; jar %s" % (30 * int(other[0]), len(theirs), recorder(theirs), its))
    tell(failed)
    if (recorder(games) != recorder(theirs)) != differs:
        raise SystemExit("Not compared: the players' record was %s in the reference and %s in the other; --record-differs is for when it is meant to differ" % (recorder(games), recorder(theirs)))
    pairs = sorted(set(games) & set(theirs))
    games, theirs = {k: games[k] for k in pairs}, {k: theirs[k] for k in pairs}
    print("Compared: %d pairs of the same world, player and play, %d a world or fewer" % (len(pairs), 3 * int(other[0])))
    for label, a, b in (("Deaths a game", deaths(games), deaths(theirs)), ("Minutes stuck a game, the official clock (no claim)", stuck(games), stuck(theirs))):
        ten = [y - x for x, y in zip(worlds(a), worlds(b))]
        _, low, high = over_worlds(ten)
        print(said(label + ", other less reference", ten))
        if "no claim" not in label:
            print("  " + ("other build has FEWER" if high < 0 else "other build has MORE" if low > 0 else "NOT SHOWN, which is not 'no change'"))


if __name__ == "__main__":
    main(sys.argv[1:])
