"""Does the food floor feed a player when it is asked? floor.py RUN ... : a spell begins when it is asked at the surface, by day, unhurt, before going below, with under 12 points in the bag, and ends as the
player is next under Y 50 for 100 ticks, dies, is through the portal, or the game ends. Fed: 12 points or more (FoodStock.LOW) in the bag then; "at some time": in between."""
import sys, collections, statistics
sys.dont_write_bytecode = True; sys.path.insert(0, __file__.rsplit("/", 1)[0] + "/../deaths-reached/scripts")
from facts import *
LOW = 12; S = []
for run in sys.argv[1:]:
    for f in sorted(glob.glob(run + "/*/console.txt")):
        s = f.split("/")[-2]; L, tick = read(f)
        for p in NAMES:
            bag = 0; sp = None; under = None; lives = 0
            def close(t, why):
                global sp
                sp.update(end=t, why=why, bag=bag); S.append(sp); sp = None
            for i, l in enumerate(L):
                if p not in l[:70]: continue
                t = tick(i)
                m = re.match(p + r" food in the bag: (\d+) points", l)
                if m:
                    bag = int(m[1])
                    if sp: sp["most"] = max(sp["most"], bag); sp["fed"] = t if sp["fed"] is None and bag >= LOW else sp["fed"]
                m = re.match(p + r" food floor: \d+ of \d+ edible, before going below; (.*?); holds (\d+) of", l)
                if m:
                    if not sp and int(m[2]) < LOW: sp = dict(run=run.split("/")[-1], s=s, p=p, start=t, first=int(m[2]), most=int(m[2]), fed=None, what=collections.Counter(), life=lives, asked=0, last=t); under = None
                    if sp: sp["asked"] += 1; sp["last"] = t; sp["what"]["look" if m[1].startswith("Explore") else "none" if m[1].startswith("nothing") else "water" if re.search("[Ff]ish|water", m[1]) else "game"] += 1
                if sp and re.match(p + r" food stock: \d+ of \d+ points.*; (Approach|Hunt|Pick)", l): sp["what"]["game"] += 1
                if sp and re.search(r"\[(Fish for food|To the water to fish)\]", l): sp["what"]["water"] += 1
                m = re.match(p + r" goal at -?\d+ (-?\d+) ", l)
                if sp and m:
                    if int(m[1]) < 50: under = t if under is None else under
                    else: under = None
                if sp and under is not None and t-under >= 100: close(under, "went down")
                elif sp and "steps through the portal from overworld" in l: close(t, "through")
                if re.match(p + r" died at", l):
                    if sp: close(t, "died")
                    bag = 0; lives += 1
            if sp: close(tick(len(L)-1), "end")
def kind(x): return "game" if x["what"]["game"] else "water" if x["what"]["water"] else "neither"
med = lambda x: "%.1f" % statistics.median(x) if x else "-"
def row(name, X):
    if not X: return
    fed = [x for x in X if x["bag"] >= LOW]; ever = [x for x in X if x["fed"] is not None]; zero = [x for x in X if x["bag"] == 0]
    print("| %s | %d | %d (%.0f %%) | %d | %d | %s | %s |" % (name, len(X), len(fed), 100*len(fed)/len(X), len(ever), len(zero), med([(x["fed"]-x["start"])/1200 for x in ever]), med([(x["end"]-x["start"])/1200 for x in X])))
print("| Spells | n | 12 or more as it went down | at some time | empty as it went down | minutes to 12 | minutes to going down |\n|" + " --- |"*7)
W = [x for x in S if x["why"] == "went down"]; print(len(S), collections.Counter(x["why"] for x in S))
row("all that went down", W); [row(k, [x for x in W if kind(x) == k]) for k in ("game", "water", "neither")]
row("begun with an empty bag", [x for x in W if x["first"] == 0]); [row("... " + k, [x for x in W if x["first"] == 0 and kind(x) == k]) for k in ("game", "water", "neither")]
row("first lives", [x for x in W if x["life"] == 0]); row("later lives", [x for x in W if x["life"]])
for r in sorted({x["run"] for x in W}): row(r, [x for x in W if x["run"] == r])
row("every spell, whatever ended it", S)
print("points as it went down:", sorted(x["bag"] for x in W)); print("asked once only:", sum(x["asked"] == 1 for x in W), "| gone down within 1,200 ticks of the last asking:", sum(x["end"]-x["last"] <= 1200 for x in W))
