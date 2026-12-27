"""Fights below ground, a spell each: what came first, whether the player stood by its own dig, how far it went, and whether it died.
usage: spells.py BATCH=DIR ...   (DIR/SEED/SEED/console.txt)
A spell: from a fight's or a defence step's first line to 200 ticks with none. Below ground: the light 0 to 7 or "under cover", and Y under 56. By its dig: a step of digging
within 5 blocks of where it began, in the 600 ticks before. Ticks between two known ones are reckoned by lines. Died: in the spell or 200 ticks after it."""
import bisect, collections, glob, re, sys
NAMES = ("Kindred", "Sol", "Echo")
def lines(path):
    L = [re.sub(r"^\[[\d:]+\] \[[^\]]*\]:? ?(\(\w+\) )?", "", l.rstrip("\n")) for l in open(path, errors="replace")]
    at, tk = [], []
    for i, l in enumerate(L):
        m = re.search(r"asked again at tick (\d+)", l) or re.search(r"\(tick (\d+)[,)]", l)
        if m and (not tk or tk[-1] <= int(m[1]) < tk[-1] + 20000): at.append(i); tk.append(int(m[1]))
    def tick(i):
        k = bisect.bisect(at, i)
        if k == 0: return tk[0]
        if k == len(at): return tk[-1]
        return int(tk[k-1] + (tk[k]-tk[k-1]) * (i-at[k-1]) / max(1, at[k]-at[k-1]))
    return L, tick
DIG = re.compile(r" - (Tunnel|Dig |Dig down|Branch mine|Climb|Mine |Cut |Make a way|Clear|Stair)|: (clear|step down|step up|dig) ")
BACK = re.compile(r"fight back|outmatched")
def spells(batch, seed, path):
    L, tick = lines(path); out = []
    for p in NAMES:
        cur = None; pos = None; digs = []; under = False
        for i, l in enumerate(L):
            if not re.match(rf"({p}\b|F-25c6k35: {p}\b)", l): continue
            t = tick(i)
            g = re.match(p + r" goal at (-?\d+) (-?\d+) (-?\d+): (.*)", l)
            if g:
                pos = tuple(map(int, g.groups()[:3]))
                if DIG.search(g[4]) and not BACK.search(g[4]): digs.append((t, pos))
            f = re.match(p + r" fight starts with (\w+): health ([\d.]+), food (\d+).*?armour (\d+), weapon ([^;]*); mobs within 8 (.*?); light (\d+) at Y (-?\d+)", l)
            if f: under = int(f[7]) <= 7 and int(f[8]) < 56
            died = re.match(p + r" died at (-?\d+), (-?\d+), (-?\d+): (.*?) \(tick", l)
            if cur and (t - cur["last"] > 200):
                out.append(cur); cur = None
            if f or g and BACK.search(g[4]):
                if cur is None and pos:
                    cur = dict(batch=batch, seed=seed, p=p, t=t, at=pos, last=t, first=None, h=None, far=0, low=0, died=None, lines=0, kinds=collections.Counter(), under=False, how=None, when=None, doing="other", gave=None, gdown=0,
                               dig=any(t-T <= 600 and sum((a-b)**2 for a, b in zip(q, pos)) <= 25 for T, q in digs[-60:]))
                if cur:
                    cur["last"] = t
                    k = f[1] if f else (re.search(r"(?:from|against|Fight|Close in on|the) (?:the )?(\w+)", g[4].split(" - ")[-1]) or [None, None])[1]
                    if k and k not in ("passage", "wall", "its", "middle"):
                        cur["kinds"][k] += 1; cur["first"] = cur["first"] or k
                    if f and cur["h"] is None: cur["h"] = float(f[2]); cur["weapon"] = f[5]; cur["armour"] = int(f[4])
                    if f: cur["under"] |= under
            if cur and pos:
                cur["far"] = max(cur["far"], sum((a-b)**2 for a, b in zip(pos, cur["at"]))**.5); cur["low"] = max(cur["low"], cur["at"][1]-pos[1])
                if g:
                    if cur["how"] is None and cur["at"][1]-pos[1] >= 3: cur["how"] = cur["doing"]; cur["when"] = t - cur["t"]
                    a = g[4].split(" - ")[-1]
                    cur["doing"] = "chasing" if a.startswith(("Fight", "Close in", "Hold the")) else "giving way" if a.startswith(("Back off", "Take cover", "Run from", "Hole up")) else "other"
                    if cur["doing"] == "giving way" and not cur["gave"]: cur["gave"] = pos; cur["gave_t"] = t
                    if cur["gave"] and cur["doing"] == "giving way": cur["gdown"] = max(cur["gdown"], cur["gave"][1]-pos[1])
            if cur and "F-25c6k35" in l: cur["lines"] += 1
            if cur and (m := re.search(r"health ([\d.]+)", l)) and cur["h"] is None: cur["h"] = float(m[1])
            if died:
                if cur: cur["died"] = died[4]; cur["dt"] = t; out.append(cur); cur = None
                elif out and out[-1]["p"] == p and out[-1]["died"] is None and t - out[-1]["last"] <= 200: out[-1]["died"] = died[4]; out[-1]["dt"] = t
                digs = []
        if cur: out.append(cur)
    return out
if __name__ == "__main__":
    A = [x for a in sys.argv[1:] for b, d in [a.split("=")] for f in sorted(glob.glob(d + "/*/*/console.txt")) for x in spells(b, f.split("/")[-2], f)]
    U = [s for s in A if s["under"] and s["h"] is not None and s["h"] >= 14]
    print("spells", len(A), "; below ground at 14 health or more", len(U), ", died", sum(bool(s["died"]) for s in U))
    SHOOT = {"skeleton", "stray", "bogged", "witch"}; FOOT = {"zombie", "husk", "drowned", "spider", "cave", "zombie_villager"}
    def kind(k): return "a shooter" if k in SHOOT else "a creeper" if k == "creeper" else "on foot" if k in FOOT else "other"
    def row(name, S):
        c = [("3 or less", lambda s: s["far"] <= 3), ("3 to 8", lambda s: 3 < s["far"] <= 8), ("8 to 16", lambda s: 8 < s["far"] <= 16), ("over 16", lambda s: s["far"] > 16)]
        print(f"{name:42}", " | ".join(f"{n}: {sum(bool(s['died']) for s in S if q(s))} of {sum(map(bool, (q(s) for s in S)))}" for n, q in c), "| all", sum(bool(s["died"]) for s in S), "of", len(S))
    for first in ("a shooter", "on foot", "a creeper"):
        S = [s for s in U if kind(s["first"]) == first]
        row("first " + first, S); row("   by its dig", [s for s in S if s["dig"]]); row("   not by its dig", [s for s in S if not s["dig"]])
        row("   by its dig, two kinds or more", [s for s in S if s["dig"] and len(s["kinds"]) > 1])
    n = lambda S: f"{sum(bool(s['died']) for s in S)} of {len(S)}"; length = lambda s: s["last"] - s["t"]
    print("\ndown three blocks or more:", n([s for s in U if s["low"] >= 3]), "; not:", n([s for s in U if s["low"] < 3]))
    for a, b in ((0, 100), (100, 200), (200, 400), (400, 800), (800, 10**9)):
        T = [s for s in U if a <= length(s) < b]; print(f"   lasting {a} to {b} ticks: down", n([s for s in T if s["low"] >= 3]), "; not", n([s for s in T if s["low"] < 3]))
    for how in ("chasing", "giving way", "other"): print("   first three down while", how, ":", n([s for s in U if s["how"] == how]))
    G = [s for s in U if s["gave"]]
    print("\ngave way at all:", n(G), "; three blocks or more down while it did, from where it first did:", n([s for s in G if s["gdown"] >= 3]), "; not:", n([s for s in G if s["gdown"] < 3]))
    for a, b in ((0, 200), (200, 400), (400, 10**9)):
        T = [s for s in G if a <= length(s) < b]; print(f"   lasting {a} to {b}: down", n([s for s in T if s["gdown"] >= 3]), "; not", n([s for s in T if s["gdown"] < 3]))
