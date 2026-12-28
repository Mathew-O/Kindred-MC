"""How the players that went in with an empty bag to a fortress they knew came to be empty: empties.py RUN ...   Their visit before, and what they ate or struck since."""
import collections, sys
sys.dont_write_bytecode = True
sys.path[:0] = [__file__.rsplit("/", 1)[0] if "/" in __file__ else "."]
from again import *
C = collections.Counter(); T = []
for g, t, q, at, goals in all_of(sys.argv[1:]):
    r = row(g, t, q, at, goals)
    if r["points_in"]: continue
    w = t["player"]; b = [x for x in g.trips if x["player"] == w and x["end"] <= t["began"]]; last = b[-1] if b else None
    dead = max([d["tick"] for d in g.deaths if d["player"] == w and d["tick"] <= t["began"]] + [0]); since = max(dead, last["end"] if last else 0)
    own = [x for u, x, _ in g.own[w] if since < u <= t["began"]]
    how = "died since its last visit" if dead > (last["end"] if last else 0) and last and last["ended"] != "died" else "died on its last visit" if last and last["ended"] == "died" and dead <= last["end"]+200 else "died before, first visit" if dead and not last else "home hungry from its last" if last and last["ended"] == "home" else "first visit, first life"
    meat = sum(bool(re.search(r" picked up \d+ minecraft:(beef|porkchop|mutton|chicken|rabbit|cod|salmon|bread|apple|rotten_flesh|potato|carrot|sweet_berries|melon_slice)", x)) for x in own); rot = sum("picked up" in x and "rotten_flesh" in x for x in own)
    C[how] += 1; T.append((r["batch"], r["seed"], w, t["began"], how, "%.0f min since" % ((t["began"]-since)/1200), "food picked up %d times, %d of it rotten flesh" % (meat, rot), "meals %d" % sum("native_eat COMPLETED" in x for x in own), "food %s going in" % r["food_in"], r["furthest"], r["ended"]))
print(dict(C))
for x in T: print("  ", *x, sep=" | ")
