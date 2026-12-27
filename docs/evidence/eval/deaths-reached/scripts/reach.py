"""The rows whose own condition held in each death, the shapes of the rest, what is left, and second deaths. reach.py OUT.csv RUN=BUILD[:ROW,ROW] ...; a ROW after the build was in it already and reaches nothing there."""
import collections, csv, math, statistics, sys
sys.dont_write_bytecode = True
sys.path.insert(0, __file__.rsplit("/", 1)[0])
from facts import *
FOOTED = re.compile(r"slain by (Zombie|Spider|Slime|Husk|Cave Spider)")
DUG = re.compile(r"native_break COMPLETED \[.*?(?:clear|dig|Dig|Mine).*?(-?\d+), (-?\d+), (-?\d+)")

def held(r):
    c, nether = {}, r["dim"] == "the_nether"
    def last(n): return [l for t, l in r["sp"] if t >= r["T"]-n]
    trouble = [l for t, l in r["sp"] if t >= r["start"]]
    # by its own dig, a mob on foot, two or more of them, under cover in the Overworld (#1049)
    if not nether and r["cover"] and FOOTED.search(r["cause"]) and near(trouble) >= 2:
        g = [x for x in r["goals"] if x[0] <= r["start"]+20][-1:]
        cells = [tuple(map(int, m.groups())) for t, l in r["sp"] if r["start"]-6000 <= t <= r["T"] for m in [DUG.search(l)] if m]
        if g and any(max(abs(g[0][1][0]-x), abs(g[0][1][2]-z)) <= 6 and abs(g[0][1][1]-y) <= 4 for x, y, z in cells): c["F-25c6k35"] = "own dig within 6"
    if nether:
        tr = r["trip"]
        if tr and "food held none" in tr["line"]: c["F-25c4ea1"] = "went in with nothing to eat"
        elif edible(r) == 0 and r["hunger"] < 18:
            # nothing to eat and too hungry to heal for ten seconds or more before the last trouble
            low = [t for t, l in r["sp"] if food(l) is not None and food(l) < 18]
            if low and low[0] <= r["start"]-200: c["F-25c4ea1"] = "ran out there, under 18"
        w = last(2400); n = sum("No walkable route" in l and re.search("portal for food|[Tt]o the portal", l) is not None for l in w)
        if n >= 5: c["F-25c6n24"] = "its walk to the portal refused %d times" % n
        if "floor was lava" in r["cause"] or any("saw magma_block under it" in l for l in last(300)): c["F-25c6n27"] = "magma under it"
        if any("expanded 1, standing false" in l and "nether_portal" in l for l in w): c["F-25c6n22"] = "no way out of its portal"
        if re.search("Blaze|burned|flames", r["cause"]) or any("Fight blaze" in l for l in last(200)):
            f = [(float(m[1]), m[2]) for t, l in r["sp"] if t >= r["T"]-1200 for m in [re.search(r"fight starts with blaze: health ([\d.]+).*?mobs within 8 (.*?);", l)] if m]
            if f and r["shield"] and any(h >= 12 and not re.search(r"blaze=[2-9]", x) for h, x in f): c["F-25c6i15"] = "a shield and a blaze fight begun at 12 or more"
            if any("blaze" in l and re.search(r"fight ends|no way|given up|out of reach|edge", l) for l in last(1200)) and any(re.search(r"fight: 0 hits", l) for l in last(1200)): c["F-25c6i18"] = "a blaze fight ended without a blow"
    if "Enderman" in r["cause"]: c["F-25c6i17a"] = "killed by one"
    # up 600 ticks or more, armed, the hoglin out of the feet's reach and within the arm's: from eyes 1.62 up to a box 1.4 wide and high
    for l in last(1200):
        m = re.search(r"treed spell over at .* after (\d+) ticks.*\(([\d.]+) across\), ([\d.]+) below.*out of strike reach; armed yes", l)
        if m and int(m[1]) >= 600 and math.hypot(max(0, float(m[2])-.7), max(0, 1.62+float(m[3])-1.4)) <= 3 and "Hoglin" in r["cause"]: c["F-25c6p14"] = "treed 600 ticks over a hoglin within the arm's reach"
    # a night's wait at Prepare in this life with a stone pickaxe or better and no iron chestplate, and none at its death
    if r["life"] and not (r["armour"] >= 5):
        pick = next((t for t, l in r["sp"] if re.search(r"native_craft COMPLETED \[Craft (a )?(stone|iron) pickaxe", l)), None)
        if pick is not None:
            wait = sum(b[0]-a[0] for a, b in zip(r["goals"], r["goals"][1:]) if a[0] > pick and "Prepare: nothing to do before daylight - Wait" in a[2])
            if wait >= 2175: c["F-25c4gg"] = "waited %d ticks of night at Prepare, a pickaxe made, no chestplate at its death" % wait
    # turns between the walk to the portal and the way made to it (on main with train 77)
    g = [bool(re.search("Make a way to the portal", x[2])) for x in r["goals"] if x[0] >= r["T"]-2400 and re.search("Make a way to the portal|Walk to the portal|Climb to find another way", x[2])]
    if sum(a != b for a, b in zip(g, g[1:])) >= 6: c["F-35c2"] = "its ways to the portal took turns"
    return c

def planned(r):
    """Rows read or resting with no code under way; counted apart."""
    c = {}; trouble = [l for t, l in r["sp"] if t >= r["start"]]
    if re.search("shot by", r["cause"]) and r["shield"] and re.search("[Bb]ack off|[Tt]ake cover", r["doing"]): c["F-25c6p11"] = 1
    if r["dim"] == "overworld" and "hurt and out of food" in r["work"]:
        if r["rec"] and not cnt(r, "pickaxe") and cnt(r, "cobble|blackstone") >= 3 and cnt(r, "planks|log|stick"): c["F-25c4gc"] = 1
        if (r["hp"] or 20) < 10 and near(trouble) <= 1 and cnt(r, BLOCK.pattern) >= 8 and r["info"].startswith("day") and not re.search("ground|high place", r["cause"]): c["F-25c4gh"] = 1
    return c

def shape(r):
    c, nether, h = r["cause"], r["dim"] == "the_nether", r["hp"]
    fall = re.search("ground too hard|high place|doomed to fall", c)
    if nether:
        for k in ("Wither Skeleton", "Skeleton", "Piglin", "Hoglin", "Magma Cube", "Blaze", "Ghast"):
            if k in c: return "Nether: " + k.lower()
        return "Nether: lava, fire or a fall"
    if h is not None and h < 10 and (edible(r) in (0, None)) and r["hunger"] < 18: return "Overworld: already under 10 health, nothing to eat, too hungry to heal"
    if fall and "Creeper" not in c: return "Overworld: a fall"
    if "Skeleton" in c: return "Overworld: a skeleton's arrows, not so hurt or able to heal"
    if re.search("Zombie|Spider|Slime", c): return "Overworld: zombies or spiders, not so hurt or able to heal"
    if "Creeper" in c: return "Overworld: a creeper"
    if re.search("Pillager", c): return "Overworld: a pillager"
    if re.search("Bear|Wolf|Golem|Phantom|Drowned", c): return "Overworld: a bear, wolf, golem, phantom or drowned"
    return "Overworld: a wall or lava"

def back(r):
    """Of the last life's tools, armour and shield, by kind, the share picked up again in this life; None where it is not known or it held none."""
    had = r["lastgear"]
    if not had: return None
    # The things lie as they were: a sword of its kind picked up near where it died counts, one crafted does not.
    kinds = {n for n, _, _ in had}
    got = {k for k in kinds for t, l in r["sp"] if re.search(r"picked up \d+ minecraft:%s\b" % k, l)}
    return len(got) / len(kinds)

if __name__ == "__main__":
    out = sys.argv[1]; R = []
    for a in sys.argv[2:]:
        run, name = a.split("="); name, _, had = name.partition(":")
        for r in load(run): r["b"], r["had"] = name, had.split(","); R.append(r)
    for r in R: r["c"], r["pl"] = {k: v for k, v in held(r).items() if k not in r["had"]}, planned(r); r["shape"] = shape(r); r["back"] = back(r)
    w = csv.writer(open(out, "w", newline=""), lineterminator="\n")
    w.writerow("batch seed player tick world x y z death life ticks_since_last_death ticks_of_trouble health_as_it_began seconds_before food_then food_at_death armour shield most_near eats_in_bag what_it_was_at last_step reached_by why planned shape_if_not_reached got_back".split())
    for r in R:
        w.writerow([r["b"], r["s"], r["p"], r["T"], "Nether" if r["dim"] == "the_nether" else "Overworld", *r["pos"], r["cause"], r["life"]+1, r["T"]-r["prev"] if r["life"] else "", r["T"]-r["start"], "" if r["hp"] is None else r["hp"], "" if r["hpago"] is None else max(0, r["hpago"]//20),
            "" if r["food"] is None else r["food"], r["hunger"], r["armour"], "yes" if r["shield"] else "", near([l for t, l in r["sp"] if t >= r["start"]]), "" if edible(r) is None else edible(r), re.sub(r"^End: ", "", r["work"])[:120], r["doing"][:60], " ".join(r["c"]), "; ".join(r["c"].values()), " ".join(r["pl"]), "" if r["c"] else r["shape"], "" if r["back"] is None else "%.0f%%" % (100*r["back"])])
    cover, only = collections.Counter(), collections.Counter()
    for r in R:
        for x in r["c"]: cover[r["b"], x] += 1; only[r["b"], x] += len(r["c"]) == 1
    B = list(dict.fromkeys(r["b"] for r in R))
    print("reached", {b: (sum(bool(r["c"]) for r in R if r["b"] == b), sum(r["b"] == b for r in R)) for b in B})
    for x in sorted({x for _, x in cover}, key=lambda x: -sum(cover[b, x] for b in B)): print("  %-12s" % x, *["%s %d (%d alone)" % (b, cover[b, x], only[b, x]) for b in B])
    print("planned, of those not reached:", collections.Counter(x for r in R if not r["c"] for x in r["pl"]))
    seeds = list(dict.fromkeys(r["s"] for r in R))
    for b in B:
        print(b); print("  seed deaths left half")
        T = [[], [], [], []]
        for s in seeds:
            q = [r for r in R if r["b"] == b and r["s"] == s]; a = (len(q), sum(not r["c"] for r in q), sum(.5**len(r["c"]) for r in q), sum(1 if not r["c"] else .5 for r in q)); print("  %-9s %d %d %.1f %.1f" % (s, *a))
            for i, v in enumerate(a): T[i].append(v)
        print("  mean", *["%.2f" % statistics.mean(v) for v in T], "median", *["%.1f" % statistics.median(v) for v in T], "at two or fewer", *[sum(x <= 2 for x in v) for v in T])
    for x in ("F-25c4gg", "F-25c4ea1"): print("without", x, {b: sum(not set(r["c"])-{x} for r in R if r["b"] == b)/10 for b in B})
    lost = [r for r in R if not r["c"] and not r["pl"]]; print("with the planned ones too", {b: sum(r["b"] == b for r in lost)/10 for b in B})
    print("shapes of what nothing reaches")
    sh = collections.defaultdict(list)
    for r in R:
        if not r["c"]: sh[r["shape"]].append(r)
    for k, q in sorted(sh.items(), key=lambda x: -len(x[1])):
        print(" ", len(q), k, dict(collections.Counter(r["b"] for r in q)), "no armour", sum(not r["armour"] for r in q), "within 12,000 of a death", sum(bool(r["life"]) and r["T"]-r["prev"] <= 12000 for r in q)); print("     ", "; ".join(r["b"][-3:]+" "+key(r) for r in q))
    sec = [r for r in R if r["life"] and r["T"]-r["prev"] <= 12000]
    print("second deaths", len(sec), {b: sum(r["b"] == b for r in sec) for b in B}, "reached", sum(bool(r["c"]) for r in sec))
    for r in sec: print("  ", r["b"], key(r), r["T"]-r["prev"], r["dim"][:4], r["cause"][:26], "back", r["back"], "had", [n for n, _, _ in r["lastgear"] or []] if r["lastgear"] is not None else "not known", "armour", r["armour"], "|", sum("Recover dropped items" in l and "goal at" in l for t, l in r["sp"]), "goals to them;", "|", r["shape"][:30], list(r["c"]))
