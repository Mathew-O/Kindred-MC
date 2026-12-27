"""Five counts by game, as STRONGHOLD made them on e40c16 and e40c17, for the ladders after them.

python3 -I docs/evidence/eval/stuck-by-change/five_counts.py <dir of games> [game ...]

A game is a folder with console.txt, recordings and kindred/replays or replays/world as an evaluation leaves it. Read only.
1 look     F-25c4hh: stuck minutes of the windows in which a look for animals is turned round into the climb twice or more.
2 deep/near F-25c4ea5's mark: minutes a player held at its portal for food stands or looks by night, a night's first such stand
           more than 8 below the sky it knows (deep), or not (near). Nights with a minute of it or less are left out. On and off the clock.
3 furnace  F-25c4hn: its furnace set down and picked up again with no smelting between; the most by one player beside it. The pack is in
           no line, so "with gold in it" is not looked at: a furnace down for raw iron is not picked up empty, so nearly all are the gold's.
4 rests    F-25c6k49: minutes resting behind its wall by day, under 18 food said within five minutes before; and by day with none said.
           With nothing to eat is not looked at: no line says it. The hour is from the nearest moments kept; unsure ones are left out.
5 hoglin   F-25c6p9: a hoglin given up from a perch within 6,000 ticks and 32 blocks of the time before by the same player. The lines
           don't name the hoglin, so this is by place and time.
"""
import bisect
import glob
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[4]
sys.path[:0] = [str(ROOT / "tools/eval"), str(ROOT / "docs/evidence/eval/e40c15")]
import stuck_by_change as B  # noqa: E402

LOOK = re.compile(r"hurt and out of food - (Explore \w+ for animals|Cut through \w+ for animals|Back to where it saw animals|To where it last saw)")
UP = re.compile(r"hurt and out of food - Climb toward the surface for food: (its own way back|back the way it came|open its way)")
HOLD = "Look for food before going through"
REST = "native_wait COMPLETED [Hole up: recover behind the wall]"


def look(game, players):
    got = 0
    for s in B.stays(game):
        turns, before = 0, None
        for t, _, goal in players[s["who"]].goals:
            kind = "look" if LOOK.search(goal) else "up" if UP.search(goal) else None
            if kind and s["start"] <= t <= s["end"]:
                turns += before == "look" and kind == "up"
                before = kind
        got += s["min"] if turns >= 2 else 0
    return got


def nights(players):
    spans = []
    for t in sorted(t for p in players.values() for t, x in p.lines if "not offered (night)" in x or "Wait for daylight" in x and "goal at" in x):
        if spans and t - spans[-1][1] < 3000:
            spans[-1][1] = t
        else:
            spans.append([t, t])
    return spans


def skies(p):
    for t, x in p.lines:
        if m := re.search(r"way up: depth (\d+) from its (?:way in|own sky) at -?\d+, (-?\d+),", x):
            yield t, int(m[1]) + int(m[2])
        elif m := re.search(r"daylight at -?\d+, (-?\d+),", x):
            yield t, int(m[1])
        elif m := re.search(r"climbs on by night from -?\d+, (-?\d+), -?\d+, (\d+) below", x):
            yield t, int(m[1]) + int(m[2])


def held(players):
    deep = near = 0
    for p in players.values():
        sky = list(skies(p))
        at = [t for t, _ in sky]
        for a, b in nights(players):
            ticks, first = 0, None
            for k, (t, pos, goal) in enumerate(p.goals):
                if a - 600 <= t <= b + 100 and HOLD in goal:
                    ticks += min(p.goals[k + 1][0] if k + 1 < len(p.goals) else b, b) - t
                    if first is None and ticks > 60:
                        first = t, pos[1]
            if ticks <= 1200 or first is None:
                continue
            j = bisect.bisect(at, first[0])
            by = [sky[i] for i in (j - 1, j) if 0 <= i < len(sky)]
            known = min(by, key=lambda q: abs(q[0] - first[0]))[1] if by else None
            if known is not None and known - first[1] > 8:
                deep += ticks / 1200
            else:
                near += ticks / 1200
    return deep, near


def furnace(players):
    each = []
    for p in players.values():
        n, down = 0, False
        for _, x in p.lines:
            if "asked again" in x:
                continue
            if "native_place COMPLETED" in x and "Place a furnace" in x:
                down = True
            elif "native_smelt COMPLETED" in x:
                down = False
            elif down and "native_break COMPLETED" in x and "Pick up the furnace" in x:
                n, down = n + 1, False
        each.append(n)
    return sum(each), max(each, default=0)


def rests(game, players):
    clock = []
    for f in glob.glob(f"{game}/**/replay.json", recursive=True):
        moment = json.loads(Path(f).read_text())
        if moment["dimension"].endswith("overworld"):
            clock.append((moment["tick"], (moment["timeOfDay"] - moment["tick"]) % 24000))
    clock.sort()

    def day(t):
        i = bisect.bisect(clock, (t, 99999))
        says = {not 12542 <= (t + c[1]) % 24000 <= 23460 for c in clock[max(0, i - 1):i + 1]}
        return says.pop() if len(says) == 1 else None

    low = unsaid = 0
    for p in players.values():
        food, said = None, -9e9
        for t, x in p.lines:
            if m := re.search(r"\bfood (\d+)", x):
                food, said = int(m[1]), t
            if REST in x and day(t):
                if t - said >= 6000:
                    unsaid += 1
                elif food < 18:
                    low += 1
    return low / 15, unsaid / 15


def hoglin(players):
    n = 0
    for p in players.values():
        last = None
        for t, x in p.lines:
            if m := re.search(r"treed spell given up at (-?\d+), (-?\d+), (-?\d+)", x):
                at = tuple(map(int, m.groups()))
                n += last is not None and t - last[0] <= 6000 and sum((a - b) ** 2 for a, b in zip(at, last[1])) <= 32 * 32
                last = t, at
    return n


if __name__ == "__main__":
    games = [g for g in sorted(Path(sys.argv[1]).iterdir()) if (g / "console.txt").exists() and (len(sys.argv) < 3 or g.name in sys.argv[2:])]
    total = [0] * 9
    print("game | 1 look min | 2 deep min | near min | 3 furnace | most by one | 4 rests min | none said min | 5 hoglin again")
    for g in games:
        players = B.players(g)
        row = [look(g, players), *held(players), *furnace(players), *rests(g, players), hoglin(players)]
        total = [a + b if i != 4 else max(a, b) for i, (a, b) in enumerate(zip(total, row))]
        print(g.name, "|", " | ".join(f"{v:.1f}" if isinstance(v, float) else str(v) for v in row))
    print("all |", " | ".join(f"{v:.1f}" if isinstance(v, float) else str(v) for v in total))
