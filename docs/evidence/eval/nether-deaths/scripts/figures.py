#!/usr/bin/env python3
"""The Nether's figures of a batch of whole games, from their consoles (the page beside this says what each means).

    python3 -I figures.py DIR [--csv OUT.csv]        DIR holds SEED.txt, or SEED/console.txt

A trip runs from "steps through the portal from overworld" to the way home, the death or the run's end. Where a player is, is
told by that line and by its later lines of a hazard, a hurt or a hoglin below, which name the world it stands in: neither alone is
always right. Other lines name a world it only remembers. Ticks between two known
ones are reckoned by lines. A day's 72,000 ticks are one player hour.
"""
import argparse, bisect, collections, csv, glob, os, re

WHO = "Kindred|Sol|Echo"
OWN = re.compile(r"^(?:F-[\w-]+: )?(%s)\b(.*)" % WHO)
WORLD = re.compile(r"^ (?:hazard spell at|hurt fast:|treed spell at) .*?\bin (the_nether|overworld)\b")
HEALTH = [re.compile(p) for p in (r"fight starts with \w+: health ([\d.]+)", r"; health ([\d.]+), food \d+", r"unarmed(?: hold)?.* at ([\d.]+) health",
          r"hold's [\w-]+ at ([\d.]+) health", r"\(health ([\d.]+), food", r"held to fight at ([\d.]+) health", r"fight ends .*?: health ([\d.]+)",
          r"badly hurt \(([\d.]+) health", r"in the open at ([\d.]+) health")]


def load(path):
    log = [re.sub(r"^\[[\d:]+\] \[[^\]]*\]:? ?(\(\w+\) )?", "", x) for x in open(path, errors="replace").read().split("\n")]
    at, ticks = [], []
    for i, x in enumerate(log):
        m = re.search(r"asked again at tick (\d+)", x) or re.search(r" died at .*\(tick (\d+)", x)
        if m and (not ticks or int(m[1]) >= ticks[-1]):
            at.append(i), ticks.append(int(m[1]))

    def tick(i):
        k = bisect.bisect(at, i)
        if k == 0 or k == len(at):
            return ticks[0 if k == 0 else -1]
        return int(ticks[k - 1] + (ticks[k] - ticks[k - 1]) * (i - at[k - 1]) / max(1, at[k] - at[k - 1]))
    return log, tick


def read(seed, path):
    log, tick = load(path)
    hours, trips, deaths = collections.Counter(), [], []
    for who in WHO.split("|"):
        world, since, trip, homes, nth, hp, food, recover, dead = "overworld", 0, None, 0, 0, [], [], None, False

        def move(to, now):
            nonlocal world, since
            hours[world] += now - since
            world, since = to, now

        def end(how, now):
            nonlocal trip, homes
            if trip:
                trips.append(dict(trip, seed=seed, player=who, ended=how, ticks=now - trip["began"]))
                homes += how == "home"
            trip = None
        for i, line in enumerate(log):
            m = OWN.match(line)
            if not m or m[1] != who:
                continue
            q, now = m[2], tick(i)
            if dead:  # Its last fight's and hurt's lines may come after its death's: they are not the next life's.
                dead = not q.startswith(" respawned at")
                continue
            for p in HEALTH:
                h = p.search(q)
                if h:
                    hp.append((now, float(h[1])))
                    break
            f = re.search(r"food (\d+)", q)
            if f and "food floor" not in q:
                food.append((now, int(f[1])))
            if " goal at" in q and "Recover" in q:
                recover = now
            step = re.match(r" steps through the portal from (\w+): (.*)", q)
            if step and step[1] == "overworld":
                end("home", now)
                move("the_nether", now)
                nth += 1
                h, f = re.search(r"health ([\d.]+)", step[2]), re.search(r"food (\d+)", step[2])
                trip = dict(began=now, nth=nth, homes=homes, health_in=float(h[1]) if h else None, food_in=int(f[1]), none="food held none" in step[2])
                continue
            if step:
                end("home", now)
                move("overworld", now)
                continue
            died = re.match(r" died at .*?: (.*?) \(tick (\d+),", q)
            named = WORLD.search(q)
            if named and named[1] != world and not died:
                if named[1] == "overworld":
                    end("home", now)
                move(named[1], now)
            if died:
                t = int(died[2])
                then = lambda known: ([v for k, v in known if k <= t - 1200][-1:] or [v for _, v in known][:1] or [None])[0]
                deaths.append(dict(seed=seed, player=who, tick=t, world=world, death=died[1], health_then=then(hp), food_then=then(food),
                                   recover="yes" if recover is not None and t - recover <= 1200 else "", **{k: trip[k] if trip else "" for k in ("nth", "homes", "health_in", "food_in", "none")}))
                end("died", now)
                move("overworld", now)
                hp, food, recover, dead = [], [], None, True
        end("run's end", tick(len(log) - 1))
        move(world, tick(len(log) - 1))
    return hours, trips, deaths


def main():
    a = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    a.add_argument("folder"), a.add_argument("--csv")
    a = a.parse_args()
    files = {os.path.basename(p)[:-4]: p for p in glob.glob(os.path.join(a.folder, "*.txt"))}
    files.update({os.path.basename(os.path.dirname(p)): p for p in glob.glob(os.path.join(a.folder, "*", "console.txt"))})
    hours, trips, deaths = collections.Counter(), [], []
    for seed in sorted(files):
        h, t, d = read(seed, files[seed])
        hours.update(h), trips.extend(t), deaths.extend(d)
    n = [d for d in deaths if d["world"] == "the_nether"]
    print("%d games; %d deaths, %d in the Nether" % (len(files), len(deaths), len(n)))
    for w in ("the_nether", "overworld"):
        c = sum(d["world"] == w for d in deaths)
        print("  %-10s %6.1f player hours, %3d deaths, %.2f an hour" % (w, hours[w] / 72000, c, c / max(hours[w] / 72000, .01)))
    ends = collections.Counter(t["ended"] for t in trips)
    print("trips in: %d, %s" % (len(trips), ", ".join("%s %d" % e for e in ends.most_common())))
    took = sorted(t["ticks"] / 1200 for t in trips if t["ended"] == "died")
    print("minutes from coming in to the death: a quarter within %.1f, half %.1f, three quarters %.1f" % tuple(took[int(len(took) * x)] for x in (.25, .5, .75)))
    print("before a first trip home: %d of %d; on the first trip ever: %d" % (sum(d["homes"] == 0 for d in n), len(n), sum(d["nth"] == 1 for d in n)))
    for w in ("the_nether", "overworld"):
        print("a step back to its own drops in the last minute, %s: %d" % (w, sum(d["world"] == w and d["recover"] == "yes" for d in deaths)))
    low = [d for d in n if d["health_then"] is not None and d["health_then"] <= 10 and d["food_then"] is not None and d["food_then"] < 18]
    kind = collections.Counter("went in at 10 health or less" if d["health_in"] not in ("", None) and d["health_in"] <= 10 else
                               "went in above that, no way to heal" if d["food_in"] != "" and d["food_in"] < 18 and d["none"] else "went in able to heal" for d in low)
    print("a minute before, at 10 health or less and food under 18: %d; %s" % (len(low), ", ".join("%s %d" % k for k in kind.most_common())))
    if a.csv:
        with open(a.csv, "w", newline="") as f:
            w = csv.DictWriter(f, n[0].keys())
            w.writeheader(), w.writerows(n)


if __name__ == "__main__":
    main()
