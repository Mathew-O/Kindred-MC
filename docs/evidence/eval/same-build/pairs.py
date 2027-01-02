"""How far the score moves when nothing changes: every pair of two-hour E-40 batches of one build on the same ten seeds.

    python3 docs/evidence/eval/same-build/pairs.py        (reads the kept summaries; standard library only)
"""
import json
import math
from pathlib import Path
import random
import re
import statistics as st

HERE = Path(__file__).resolve().parents[1]


def deaths(seed):
    return sum(p["deaths"] if isinstance(p["deaths"], (int, float)) else len(p["deaths"]) for p in seed["players"].values())


def stuck(seed):
    return sum(p["stuckMinutes"] or 0 for p in seed["players"].values())


batches = {p.parent.name: json.loads(p.read_text(encoding="utf-8"))["perSeed"] for p in sorted(HERE.glob("e40a*/summary.json"))}
pairs = [(a, again) for a in batches if (again := re.sub(r"^(e40a\d+)-", r"\1r-", a)) in batches and again != a]
pairs.append(("e40a24e-3360ef2", "e40a24h-3360ef2"))
for name, of in (("deaths", deaths), ("stuck minutes", stuck)):
    worlds, shifts, values = [], [], []
    for a, b in pairs:
        one = [of(batches[b][seed]) - of(batches[a][seed]) for seed in batches[a]]
        worlds += one
        shifts.append(st.mean(one))
        values += [of(batches[x][seed]) for x in (a, b) for seed in batches[a]]
    sd = math.sqrt(st.mean(x * x for x in worlds))  # About zero, not about their mean: nothing changed between the two.
    print("%s, the team a game: %d pairs, %d worlds, mean %.2f" % (name, len(pairs), len(worlds), st.mean(values)))
    print("  one world's difference: sd %.2f, variance of one play over the mean %.2f" % (sd, sd * sd / 2 / st.mean(values)))
    print("  a batch's mean moved by: %s; rms %.2f" % (", ".join("%+.1f" % x for x in shifts), math.sqrt(st.mean(x * x for x in shifts))))


# Which measure needs the fewest games to show one and the same gain? The gain is put into the real games: each death, or each
# stuck spell, taken out with a chance of 3 in 10 (its expected effect, worked out exactly), or each time cut by 3 tenths.
GAIN = 0.3


def thinned(n, of):
    """What `of` comes to on average when each of n events is taken out with the chance GAIN."""
    return sum(math.comb(n, k) * (1 - GAIN) ** k * GAIN ** (n - k) * of(k) for k in range(n + 1))


def each(seed, key):
    return [p[key] if isinstance(p[key], (int, float)) else len(p[key]) for p in seed["players"].values()]


def kinds(seed, key, kind):
    return sum(p[key].get(kind, 0) for p in seed["players"].values())


def first(seed, stage):
    """Game minutes to the team's first, a game that never gets there counted as its whole length."""
    return min([p["minutesTo"].get(stage, 120) for p in seed["players"].values()] + [120])


same, log = (lambda x: x), (lambda x: math.log1p(x))
MEASURES = {  # Each: the value of a game, and the same game after the gain.
    "deaths": (deaths, lambda s: (1 - GAIN) * deaths(s)),
    "deaths, each game's square root": (lambda s: math.sqrt(deaths(s)), lambda s: thinned(deaths(s), math.sqrt)),
    "players who died at all": (lambda s: sum(d > 0 for d in each(s, "deaths")), lambda s: sum(thinned(d, lambda k: k > 0) for d in each(s, "deaths"))),
    "deaths, at most two a player": (lambda s: sum(min(d, 2) for d in each(s, "deaths")),
                                     lambda s: sum(thinned(d, lambda k: min(k, 2)) for d in each(s, "deaths"))),
    "deaths cornered, alone": (lambda s: kinds(s, "deathKinds", "cornered"), lambda s: (1 - GAIN) * kinds(s, "deathKinds", "cornered")),
    "deaths in lava, alone": (lambda s: kinds(s, "deathKinds", "lava"), lambda s: (1 - GAIN) * kinds(s, "deathKinds", "lava")),
    "minutes stuck": (stuck, lambda s: (1 - GAIN) * stuck(s)),
    "minutes stuck, each game's logarithm": (lambda s: log(stuck(s)), lambda s: log((1 - GAIN) * stuck(s))),
    "stuck spells": (lambda s: sum(each(s, "stuckSpells")), lambda s: (1 - GAIN) * sum(each(s, "stuckSpells"))),
    "minutes to the first iron pickaxe": (lambda s: first(s, "iron_pickaxe"), lambda s: (1 - GAIN) * first(s, "iron_pickaxe")),
    "minutes to the first portal": (lambda s: first(s, "portal_lit"), lambda s: (1 - GAIN) * first(s, "portal_lit")),
}


def needed(chosen, before, after):
    """Games with each build to show the gain: 80% power at 5%, two-sided, one world paired with itself."""
    spread = st.mean((before(batches[b][s]) - before(batches[a][s])) ** 2 for a, b in chosen for s in batches[a])
    effect = st.mean(before(batches[x][s]) - after(batches[x][s]) for a, b in chosen for x in (a, b) for s in batches[a])
    return 2.802 ** 2 * spread / effect ** 2 if effect else math.inf


print("\nGames with each build to show a gain of 3 in 10 (interval: pairs drawn again 2000 times)")
draw = random.Random(1)
for name, (before, after) in MEASURES.items():
    again = sorted(needed([draw.choice(pairs) for _ in pairs], before, after) for _ in range(2000))
    print("  %-40s %5.0f  (%.0f to %.0f)" % (name, needed(pairs, before, after), again[49], again[1949]))
lit = [[min(first(batches[x][s], "portal_lit"), 120) < 120 for s in batches[a]] for a, b in pairs for x in (a, b)]
print("  worlds with a portal lit: %.0f%% of %d games" % (100 * st.mean(v for one in lit for v in one), sum(map(len, lit))))


def ranks(values):
    order = sorted(values)
    return [(order.index(v) + len(order) - 1 - order[::-1].index(v)) / 2 for v in values]


print("\nDoes the quick measure follow the slow one? Rank correlation of the 120 differences, build unchanged")
change = lambda of: [of(batches[b][s]) - of(batches[a][s]) for a, b in pairs for s in batches[a]]
for quick in ("iron_pickaxe", "portal_lit"):
    for name, of in (("deaths", deaths), ("minutes stuck", stuck)):
        print("  first %s and %s: %.2f" % (quick, name, st.correlation(ranks(change(lambda s: first(s, quick))), ranks(change(of)))))

print("\nFour-hour games, by e40c22's ten worlds alone: a rough figure, as ten worlds fix it loosely and their scatter holds the worlds' own differences too")
kept = json.loads((HERE.parents[1] / "scoreboard.json").read_text(encoding="utf-8"))["e40"]["seeds"]
for key in ("deaths", "stuckMinutes", "ironPickaxe", "portal"):
    values = [s[key] for s in kept]
    print("  %-14s %3.0f" % (key, 2.802 ** 2 * 2 * st.variance(values) / (GAIN * st.mean(values)) ** 2))
