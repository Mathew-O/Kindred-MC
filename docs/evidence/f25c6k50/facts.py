"""Every death of a run of whole games: what had begun it, the player then, what it was doing, and which rows' own conditions held. facts.load(RUN)"""
import bisect, collections, glob, json, os, re, sys
NAMES = ("Kindred", "Sol", "Echo")
THREAT = re.compile(r"fight back|hurt fast|A hostile mob is attacking|fight starts with|fight: |badly hurt|Take cover|[Bb]ack off|hole-up")
FB = re.compile(r"fight back|Take cover|[Bb]ack off|outmatched|Run from|heal before")
EDIBLE = re.compile(r"beef|porkchop|mutton|chicken|rabbit$|bread|apple|cod|salmon|potato|carrot|melon|berries|cookie|stew|kelp")
BLOCK = re.compile(r"cobble|^dirt|granite|diorite|andesite|tuff|netherrack|^stone$|deepslate|planks|gravel|blackstone|basalt")
GEAR = re.compile(r"_(sword|axe|pickaxe|helmet|chestplate|leggings|boots)$|^shield$")

def read(path):
    L = [re.sub(r"^\[[\d:]+\] \[[^\]]*\]:? ?(\(\w+\) )?", "", l.rstrip("\n")) for l in open(path, errors="replace")]
    at, tk = [], []
    for i, l in enumerate(L):
        m = re.search(r"asked again at tick (\d+)", l) or re.search(r" died at .*\(tick (\d+)", l)
        if m and (not tk or int(m[1]) >= tk[-1]): at.append(i); tk.append(int(m[1]))
    def tick(i):
        k = bisect.bisect(at, i)
        if k == 0: return tk[0]
        if k == len(at): return tk[-1]
        return int(tk[k-1] + (tk[k]-tk[k-1]) * (i-at[k-1]) / max(1, at[k]-at[k-1]))
    return L, tick

def hp(l):
    m = re.search(r"\bhealth ([\d.]+)", l) or re.search(r"\bat ([\d.]+) health", l) or re.search(r"\(([\d.]+) health\)", l)
    return float(m[1]) if m else None
def food(l):
    m = re.search(r"\bfood (\d+)\b", l); return int(m[1]) if m else None
def near(ls):
    return max([sum(map(int, re.findall(r"=(\d+)", x))) for l in ls for x in re.findall(r"(?:mobs within 8|sees) \{(.*?)\}", l)], default=0)

def load(run):
    out = []
    for f in sorted(glob.glob(run + "/*/console.txt")):
        s = f.split("/")[-2]; L, tick = read(f)
        for p in NAMES:
            own = [(tick(i), L[i]) for i in range(len(L)) if re.search(r"\b%s\b" % p, L[i][:70])]
            prev, trip, a0, life = 0, None, 0, 0; lastgear = None
            for a, (t, l) in enumerate(own):
                m = re.search(p + r" steps through the portal from (\w+): (.*)", l)
                if m: trip = dict(t=t, line=m[2]) if m[1] == "overworld" else None
                m = re.match(p + r" died at (-?\d+), (-?\d+), (-?\d+): (.*?) \(tick (\d+), (.*)", l)
                if not m: continue
                T = int(m[5]); sp = own[a0:a+1]
                th = [t for t, x in sp if THREAT.search(x) and t >= T-6000]; st = th[-1] if th else T
                for x in reversed(th):
                    if st-x > 300: break
                    st = x
                # a reading of no health just after a death is the last life's; one over a minute old says nothing of now: then the first in the trouble, with what the blow took put back
                h = [(t, hp(x) + (float(k[1]) if (k := re.search(r"hurt fast: ([\d.]+) in", x)) and t > st else 0), food(x)) for t, x in sp if hp(x) is not None and not (hp(x) < 1 and prev and t <= prev+60)]
                pre = [x for x in h if st-1200 <= x[0] <= st+5] or [x for x in h if x[0] > st+5][:1] or [x for x in h if x[0] <= st+5]
                goals = [(t, (int(g[1]), int(g[2]), int(g[3])), g[4]) for t, x in sp for g in [re.match(p + r" goal at (-?\d+) (-?\d+) (-?\d+): (.*)", x)] if g]
                work = [g for g in goals if g[0] <= st and not FB.search(g[2])] or [g for g in goals if not FB.search(g[2])]
                rp = "%s/%s/replays/world/%s-%d/replay.json" % (run, s, p, T); j = json.load(open(rp)) if os.path.exists(rp) else {}
                inv = j.get("inventory", []); inv = json.loads(inv) if isinstance(inv, str) else inv
                inv = [(e["stack"]["id"][10:], e["stack"].get("count", 1), e.get("slot")) for e in inv]
                out.append(dict(run=run, s=s, p=p, T=T, pos=(int(m[1]), int(m[2]), int(m[3])), cause=re.sub(r"^\w+ (was )?", "", m[4]), info=m[6], start=st, hp=pre[-1][1] if pre else None, hpago=st-pre[-1][0] if pre else None,
                    food=next((x[2] for x in reversed(pre) if x[2] is not None), None), hunger=int(re.search(r"hunger (\d+)", m[6])[1]), armour=int(re.search(r"armour (\d+)", m[6])[1]), shield="a shield" in m[6], cover="under cover" in m[6],
                    work=work[-1][2] if work else "", goals=goals, sp=sp, trip=trip, prev=prev, life=life, inv=inv, rec=bool(j), dim=(j.get("dimension") or ("minecraft:the_nether" if trip else "minecraft:overworld"))[10:], lastgear=lastgear,
                    doing=(re.search(r'doing "(.*?)"', m[6]) or [0, ""])[1]))
                lastgear = [x for x in inv if GEAR.search(x[0])] if j else None
                prev, trip, a0, life = T, None, a+1, life+1
    return out
def cnt(r, pat): return sum(c for n, c, _ in r["inv"] if re.search(pat, n))
def edible(r): return sum(c for n, c, _ in r["inv"] if EDIBLE.search(n)) if r["rec"] else None
def key(r): return "%s %s %d" % (r["s"], r["p"], r["T"])
