"""Was a handed-over piece received? (F-26g, by the rule of F-25c4ij.) Python 3 standard library only.

As a toss ends the console says "A handed over an iron sword for B", and the promise counts as kept; nobody looks at who picks
it up. Two answers, both from the "picked up" lines of that item within 20 seconds of the server's clock:

  firstHolder   F-25c4ij's count: who picked one up first after the line: "receiver", "giver", "another", or None, nobody seen.
                One pick-up can be the first after several hand-overs (three swords tossed in one second).
  verified      each pick-up answers for one hand-over, the oldest still open: True when its receiver had it, False when anyone
                else did, None when none is left for it. Only True may be told as cooperation.

The repair of F-25c4ij changes the line: "... for B: B picked it up after N ticks". Such a row has said "picked up", the older
one "tossed"; they are different claims and are never counted together. The new one comes after the pick-up, so that is looked
for in the 20 seconds before it: verified True if it is there, else None.

The console says the kind of item and not which one, so a slow pick-up can be another of its kind. No name is kept.
"""
import re

WINDOW = 20
DAY = 24 * 3600
LINE = re.compile(r"^\[(\d\d):(\d\d):(\d\d)\] \[[^\]]*\](?: \([^)]*\))?:? (.*)$")
GIVEN = re.compile(r"^(\S+) handed over (?:an? )?(.+) for (\S+)$")
KEPT = re.compile(r"^(\S+) handed over (?:an? )?(.+) for (\S+): \3 picked it up after \d+ ticks\b")
PICKED = re.compile(r"^(\S+) picked up \d+ minecraft:(\w+)$")


def item_of(title):
    """The item a promise's title names: "gold boots" is golden_boots."""
    words = title.split()
    return "_".join(["golden" if words[0] == "gold" else words[0], *words[1:]])


def hand_overs(lines):
    """Each recorded hand-over of one console, in order."""
    out, waiting, spare = [], [], []  # Spare: pick-ups that answered for no toss, for a line that comes after its pick-up.
    for line in lines:
        stamped = LINE.match(line.rstrip("\r\n"))
        kept = stamped and KEPT.match(stamped[4])
        given = stamped and not kept and GIVEN.match(stamped[4])
        picked = stamped and not given and PICKED.match(stamped[4])
        if not kept and not given and not picked:
            continue
        now = int(stamped[1]) * 3600 + int(stamped[2]) * 60 + int(stamped[3])
        waiting = [w for w in waiting if (now - w[1]) % DAY <= WINDOW]
        spare = [p for p in spare if (now - p[0]) % DAY <= WINDOW]
        if kept:
            item = item_of(kept[2])
            seen = next((p for p in reversed(spare) if p[1:] == (kept[3], item)), None)
            if seen:
                spare.remove(seen)
            out.append({"item": item, "recorded": True, "said": "picked up", "verified": True if seen else None,
                        "firstHolder": "receiver" if seen else None, "seconds": None})
            continue
        if given:
            out.append({"item": item_of(given[2]), "recorded": True, "said": "tossed", "verified": None, "firstHolder": None, "seconds": None})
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
        else:
            spare.append((now, picked[1], picked[2]))
    return out


def tally(rows):
    """Counts of the "tossed" rows, and how many say "picked up": two claims, never one sum."""
    tossed = [r for r in rows if r["said"] == "tossed"]
    return {"recorded": len(tossed), "verified": sum(r["verified"] is True for r in tossed),
            "refuted": sum(r["verified"] is False for r in tossed), "unknown": sum(r["verified"] is None for r in tossed),
            "saidPickedUp": len(rows) - len(tossed)}
