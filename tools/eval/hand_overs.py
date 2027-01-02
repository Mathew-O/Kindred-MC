"""Was a handed-over piece received? (F-26g, by the rule of F-25c4ij.) Python 3 standard library only.

As a toss ends the console says "A handed over an iron sword for B", and the promise counts as kept; nobody looks at who picks
it up. Two answers, both from the "picked up" lines of that item within 20 seconds of the server's clock:

  firstHolder   F-25c4ij's count: who picked one up first after the line: "receiver", "giver", "another", or None, nobody seen.
                One pick-up can be the first after several hand-overs (three swords tossed in one second).
  verified      each pick-up answers for one hand-over, the oldest still open: True when its receiver had it, False when anyone
                else did, None when none is left for it. Only True may be told as cooperation.

The console says the kind of item and not which one, so a slow pick-up can be another of its kind. No name is kept.
"""
import re

WINDOW = 20
DAY = 24 * 3600
LINE = re.compile(r"^\[(\d\d):(\d\d):(\d\d)\] \[[^\]]*\](?: \([^)]*\))?:? (.*)$")
GIVEN = re.compile(r"^(\S+) handed over (?:an? )?(.+) for (\S+)$")
PICKED = re.compile(r"^(\S+) picked up \d+ minecraft:(\w+)$")


def item_of(title):
    """The item a promise's title names: "gold boots" is golden_boots."""
    words = title.split()
    return "_".join(["golden" if words[0] == "gold" else words[0], *words[1:]])


def hand_overs(lines):
    """Each recorded hand-over of one console, in order."""
    out, waiting = [], []
    for line in lines:
        stamped = LINE.match(line.rstrip("\r\n"))
        given = stamped and GIVEN.match(stamped[4])
        picked = stamped and not given and PICKED.match(stamped[4])
        if not given and not picked:
            continue
        now = int(stamped[1]) * 3600 + int(stamped[2]) * 60 + int(stamped[3])
        waiting = [w for w in waiting if (now - w[1]) % DAY <= WINDOW]
        if given:
            out.append({"item": item_of(given[2]), "recorded": True, "verified": None, "firstHolder": None, "seconds": None})
            waiting.append((out[-1], now, given[1], given[3]))
            continue
        here = [w for w in waiting if w[0]["item"] == picked[2]]
        for row, at, giver, receiver in here:
            if row["firstHolder"] is None:
                row["firstHolder"] = "receiver" if picked[1] == receiver else "giver" if picked[1] == giver else "another"
        if here:
            row, at, _, receiver = here[0]
            row["verified"], row["seconds"] = picked[1] == receiver, (now - at) % DAY
            waiting.remove(here[0])
    return out


def tally(rows):
    return {"recorded": len(rows), "verified": sum(r["verified"] is True for r in rows),
            "refuted": sum(r["verified"] is False for r in rows), "unknown": sum(r["verified"] is None for r in rows)}
