"""First lives at the cast's work below ground: hours and Overworld deaths by what the bag held. cast.py LAG RUN ... (LAG: the bag as it was so many ticks before)   (RUN/SEED/console.txt; reads as deaths-reached/scripts/facts.py)"""
import sys, collections, math
sys.dont_write_bytecode = True; sys.path.insert(0, __file__.rsplit("/", 1)[0] + "/../deaths-reached/scripts")
from facts import *
def tail(k, n, p): return sum(math.comb(n, i)*p**i*(1-p)**(n-i) for i in range(k, n+1))
H = collections.defaultdict(lambda: [0, 0]); per = collections.defaultdict(lambda: collections.defaultdict(lambda: [0, 0])); who = collections.defaultdict(set); names = []
LAG = int(sys.argv[1]); sys.argv[1:2] = []
for run in sys.argv[1:]:
    for f in sorted(glob.glob(run + "/*/console.txt")):
        s = f.split("/")[-2]; L, tick = read(f)
        for p in NAMES:
            bags = []; bag = None; bar = None; y = 99; cast = False; neth = False; last = None; dead = None
            for i, l in enumerate(L):
                if p not in l[:70]: continue
                t = tick(i)
                while len(bags) > 1 and bags[1][0] <= t-LAG: bags.pop(0)
                bag = bags[0][1] if bags and bags[0][0] <= t-LAG else None
                key = ("empty" if bag == 0 else "some", "under 18" if bar is not None and bar < 18 else "18 or more", "cast" if cast else "other")
                if last is not None and not neth and y < 50 and bag is not None: H[key][0] += min(t-last, 1200); per[run][key][0] += min(t-last, 1200); who[key].add((run, s, p))
                last = t
                m = re.match(p + r" food in the bag: (\d+) points", l)
                if m: bags.append((t, int(m[1])))
                v = food(l)
                if v is not None: bar = v
                m = re.match(p + r" goal at (-?\d+) (-?\d+) (-?\d+): (.*)", l)
                if m:
                    y = int(m[2])
                    if not re.search(r"fight back|outmatched|light the way|inventory full|heal before|hurt and out|shelter|out of the water|stuck in|no way on|no progress", m[4]): cast = "Cast the portal frame" in m[4]
                m = re.search(r"steps through the portal from (\w+)", l)
                if m: neth = m[1] == "overworld"
                if re.match(p + r" died at", l):
                    if not neth and y < 50 and bag is not None: H[key][1] += 1; per[run][key][1] += 1; names.append((run.split("/")[-1], s, p, t, key))
                    break
def show(name, f, src=H):
    a = [sum(v[0] for k, v in src.items() if f(k) and k[0] == b)/72000 for b in ("some", "empty")]; d = [sum(v[1] for k, v in src.items() if f(k) and k[0] == b) for b in ("some", "empty")]
    if not a[0] or not a[1]: return
    print("%-34s with food %5.1f h %3d deaths %.2f | empty %5.1f h %3d deaths %.2f | p %.4f" % (name, a[0], d[0], d[0]/a[0], a[1], d[1], d[1]/a[1], tail(d[1], sum(d), a[1]/sum(a))))
show("the cast's work", lambda k: k[2] == "cast"); show("other work", lambda k: k[2] == "other"); show("all below", lambda k: True)
for r in per: show(r.split("/")[-1] + ", cast", lambda k: k[2] == "cast", per[r])
e = [v for k, v in H.items() if k[0] == "empty" and k[2] == "cast"]; print("cast, empty, by bar:", {k[1]: (round(v[0]/72000, 1), v[1]) for k, v in H.items() if k[0] == "empty" and k[2] == "cast"}, "players' games with such time", len(set().union(*[who[k] for k in H if k[0] == "empty" and k[2] == "cast"])))
for n in names:
    if n[4][0] == "empty" and n[4][2] == "cast": print("  ", *n)
