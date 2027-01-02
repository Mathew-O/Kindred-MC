"""F-25c4if: swims back to dry ground, what became of each, and the stays afloat with nothing to ask for: afloat.py RUN ... [-v]   RUN holds SEED/console.txt"""
import collections, glob, os, re, sys
sys.dont_write_bytecode = True
H = os.path.dirname(os.path.abspath(__file__)); sys.path[:0] = [H + "/../eval/nether-deaths/scripts"]
import figures
WHO = ("Kindred", "Sol", "Echo"); AFLOAT = re.compile(r"Get out of the water: up for air|waiting for a feasible step|try elsewhere, toward")


def games(runs):
    for r in runs:
        for f in sorted(glob.glob(r + "/*/console.txt")):
            log, tick = figures.load(f); L = {w: [] for w in WHO}
            for i, x in enumerate(log):
                m = re.search(r"\b(Kindred|Sol|Echo)\b", x[:90])
                if m: L[m[1]].append((i, x))
            for w in WHO: yield os.path.basename(r.rstrip("/")), f.split("/")[-2], w, L[w], tick


def main():
    C = collections.Counter(); stays = []; per = collections.Counter(); runs = [a for a in sys.argv[1:] if a[0] != "-"]
    for b, s, w, L, tick in games(runs):
        for k, (i, x) in enumerate(L):
            if "swim back set out" not in x: continue
            C["set out"] += 1; end = next((j for j in range(k+1, min(len(L), k+4000)) if re.search(r"native_goto \w+.*\[Get out of the water: back to dry ground", L[j][1]) or " died at" in L[j][1]), None)
            if end is None: C["no end in the log"] += 1; continue
            run = [y for _, y in L[k+1:end]]; goals = [y for y in run if " goal at " in y]
            waits = bool(goals) and "waiting for a feasible step" in goals[0]; moved = any("moves on toward" in y and "F-25c4fp" in y for y in run)
            C["its next plan: no step, the swim still on"] += waits; C["moves on (F-25c4fp) said while it swims"] += moved; C["got there" if "COMPLETED" in L[end][1] else "didn't: " + re.sub(r".*native_goto (\w+).*", r"\1", L[end][1])[:20]] += 1
            nxt = next((y for _, y in L[end+1:end+200] if re.search(r"native_\w+ (COMPLETED|BLOCKED|CANCELLED|FAILED)", y)), "")
            off = "try elsewhere" in nxt; C["the move elsewhere is the very next task"] += off; C["... and it swam there"] += off and "COMPLETED" in nxt
            if off: per[(b, s, w)] += 1
            if "-v" in sys.argv: print(b, s, w, tick(i), re.sub(r".*set out: ", "", x)[:60], "| waits", waits, "| moves on", moved, "|", L[end][1][:70], "| next:", re.sub(r".*native_", "", nxt)[:80])
        goals = [(tick(i), m[2], tuple(map(int, m[1].split()))) for i, x in L for m in [re.search(r" goal at (-?\d+ -?\d+ -?\d+): (.*)", x)] if m]; run = []
        for g in goals + [(goals[-1][0] if goals else 0, "end", (0, 0, 0))]:
            if AFLOAT.search(g[1]): run.append(g); continue
            ups = sum("up for air" in x[1] for x in run)
            if ups >= 5 and run[-1][0]-run[0][0] >= 1200: stays.append((b, s, w, run[0][0], round((run[-1][0]-run[0][0])/1200, 1), ups, run[0][2], run[-1][2]))
            run = []
    print("swims back to dry ground"); [print("  ", k, v) for k, v in C.items()]; print("   led off again:", dict(("/".join(k), v) for k, v in per.items()))
    print("stays afloat, up for air and waiting by turns, a minute or more"); [print("  ", *x) for x in stays]
    print("   minutes", {b: round(sum(x[4] for x in stays if x[0] == b), 1) for b in sorted({os.path.basename(r.rstrip('/')) for r in runs})}, "players", len({x[:3] for x in stays}))


main()
