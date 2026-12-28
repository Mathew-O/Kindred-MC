"""Who was with whom in the Nether, over whole games. company.play(RUN/SEED/console.txt) gives a game's trips, deaths and places.

Places are the feet the log gives with each new goal, with a hurt and with a death; between two readings under 1,200 ticks apart they are
drawn straight, else the older one stands. A trip is as nether-deaths/scripts/figures.py has it: read by its own reader, not again here."""
import bisect, glob, json, math, os, re, sys
sys.dont_write_bytecode = True
H = os.path.dirname(os.path.abspath(__file__))
sys.path[:0] = [H + "/../nether-deaths/scripts"]
import figures
WHO = ("Kindred", "Sol", "Echo")
HOUR, STEP, NEAR = 72000, 20, 32
OWN = re.compile(r"^(?:F-[\w-]+: )?(Kindred|Sol|Echo)\b(.*)")
PLACE = re.compile(r"^ goal at (-?\d+) (-?\d+) (-?\d+):|^ died at (-?\d+), (-?\d+), (-?\d+):|^ hurt fast: .*? at (-?\d+), (-?\d+), (-?\d+) in ")


class Game:
    def __init__(self, path):
        self.path, self.seed = path, path.split("/")[-2]
        self.log, self.tick = figures.load(path)
        self.hours, self.trips, self.deaths = figures.read(self.seed, path)
        self.end = self.tick(len(self.log) - 1)
        self.at = {w: [] for w in WHO}
        self.own = {w: [] for w in WHO}
        for i, x in enumerate(self.log):
            m = OWN.match(x)
            if not m: continue
            t = self.tick(i)
            self.own[m[1]].append((t, m[2], i))
            p = PLACE.match(m[2])
            if p:
                d = re.search(r"\(tick (\d+),", m[2]) if p[4] else None
                self.at[m[1]].append((int(d[1]) if d else t, tuple(int(v) for v in p.groups() if v is not None)))
        for w in WHO: self.at[w].sort(key=lambda r: r[0])
        self.keys = {w: [r[0] for r in self.at[w]] for w in WHO}
        for t in self.trips: t["end"] = t["began"] + t["ticks"]

    def trip(self, who, t):
        return next((x for x in self.trips if x["player"] == who and x["began"] <= t < x["end"]), None)

    def place(self, who, t, trip=None):
        """Where it was at a tick, and how old the reading is. In a trip, only that trip's readings."""
        k = bisect.bisect_right(self.keys[who], t); a = self.at[who]
        lo, hi = (trip["began"], trip["end"]) if trip else (-1, self.end + 1)
        p = a[k-1] if k and a[k-1][0] >= lo else None
        n = a[k] if k < len(a) and a[k][0] <= hi else None
        if p is None: return (n[1], n[0] - t) if n else (None, None)
        if n and n[0] - p[0] <= 1200 and n[0] > p[0]:
            f = (t - p[0]) / (n[0] - p[0])
            return tuple(u + (v - u) * f for u, v in zip(p[1], n[1])), min(t - p[0], n[0] - t)
        return p[1], t - p[0]

    def mates(self, who, t):
        """The others in the Nether then: how far off each, None where no place is known."""
        me = self.place(who, t, self.trip(who, t))[0]; out = []
        for w in WHO:
            x = w != who and self.trip(w, t)
            if x:
                p = self.place(w, t, x)[0]
                out.append((math.dist(me, p) if me and p else None, w))
        return sorted(out, key=lambda r: (r[0] is None, r[0] or 0))


def games(runs): return [Game(f) for r in runs for f in sorted(glob.glob(r + "/*/*/console.txt") or glob.glob(r + "/*/console.txt"))]
def fewer(d1, d, share):
    """One-sided: so few or fewer of the d deaths in the part with that share of the hours."""
    return sum(math.comb(d, i) * share**i * (1-share)**(d-i) for i in range(d1 + 1))


if __name__ == "__main__":
    G = games(sys.argv[1:])
    print(len(G), "games", sum(len(g.trips) for g in G), "trips", sum(g.hours["the_nether"] for g in G) / HOUR, "hours", sum(d["world"] == "the_nether" for g in G for d in g.deaths), "deaths in the Nether")
    print("trips' ends", {k: sum(t["ended"] == k for g in G for t in g.trips) for k in ("died", "home", "run's end")})
    # how right a place is, against the recordings made in the Nether
    err, age = [], []
    for g in G:
        for f in glob.glob(os.path.dirname(g.path) + "/replays/world/*/replay.json"):
            j = json.load(open(f))
            if j["dimension"] != "minecraft:the_nether" or j["kind"] == "respawn": continue
            t = g.trip(j["player"], j["tick"] - 1)
            if not t: continue
            p, a = g.place(j["player"], j["tick"] - 1, t)
            if p: err.append(math.dist(p, [o + v for o, v in zip(j["origin"], j["at"])])); age.append((err[-1], a, j["kind"]))
    err.sort(); print("place against recordings:", len(err), "median", round(err[len(err)//2], 1), "nine in ten", round(err[int(len(err)*.9)], 1), "over 16:", sum(e > 16 for e in err), "worst", [(round(e), a, k) for e, a, k in sorted(age, reverse=True)[:6]])
