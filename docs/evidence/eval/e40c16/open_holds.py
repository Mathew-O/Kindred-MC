"""F-25c4gt's trial: the holds still on at the game's end, and the chestplates made at Prepare. open_holds.py RUN      a RUN holds SEED/console.txt

Missing: what the life has neither made nor picked up since its death. Iron: rebuilt from pickups and crafts (deaths-reached/scripts/kit.py), ingots and raw together, what lies in a furnace with it.
Step: the goal of the last 6,000 ticks, by the time it held; and the kit's own steps of the whole hold, by their time."""
import collections
import re
import sys
from pathlib import Path

sys.dont_write_bytecode = True
sys.path[:0] = [str(Path(__file__).resolve().parent), str(Path(__file__).resolve().parents[1] / "deaths-reached" / "scripts")]
from kit import iron, lives

HAVE = {"shield": r"COMPLETED \[Craft shield\]|picked up \d+ minecraft:shield\b", "chestplate": r"COMPLETED \[Craft iron chestplate\]|picked up \d+ minecraft:iron_chestplate\b"}


ALL = collections.Counter()


def times(goals, a, b, cut, add=None):
    c = collections.Counter()
    for (t, g), (u, _) in zip(goals, goals[1:] + [(b, "")]):
        if u > a:
            c[cut(g)] += min(u, b) - max(t, a)
    if add is not None:
        add.update(c)
    total = max(1, sum(c.values()))
    return ["%s %.0f%%" % (k, 100 * n / total) for k, n in c.most_common(4)]


def main():
    plain = lambda g: re.sub(r":? ?(clear|dig|step (up|down)|advance|walk on|to the wall|back the way it came|its own way back).*", "", re.sub(r"-?\d+(, | |$)", "", re.sub(r" \(tried elsewhere.*", "", re.sub(r"^\w+: (End: )?", "", g)))).replace("The Nether trip's kit: ", "").strip(" -:")[:110]
    def kind(g):
        for k, name in ((r"for logs|Mine logs|Gather logs|to logs at|leaves|Craft \w+ planks", "logs"), (r"food|animals|Hunt|Fish|cow|pig|sheep|chicken|rabbit", "food"), (r"daylight|night|bed", "night"), (r"shield", "shield"), (r"iron chestplate|iron ore|coal|smelt|furnace", "iron and its fuel"), (r"fight back|outmatched|Back off|cover", "mobs"), (r"heal", "healing"), (r"out of the water|deep water", "getting out of water"), (r"feasible step|no way on|no progress", "no step, no way on")):
            if re.search(k, g, re.I):
                return name
        return "other"
    print("| Player | Held, min, since the clock ran out | since its death | Missing | Iron | The last five minutes | The whole hold |\n" + "| --- " * 7 + "|")
    plates = []
    for v in lives(sys.argv[1]):
        if v["n"]:
            stage = None
            for t, x in v["sp"]:
                m = re.search(r" goal at -?\d+ -?\d+ -?\d+: (.*)", x)
                if m and "chestplate" in m[1]:
                    stage = m[1]
                if "COMPLETED [Craft iron chestplate" in x and stage and stage.startswith("End: Prepare"):
                    plates.append((v["s"], v["p"], t, [u for u, y in v["sp"] if "F-25c4gg:" in y and "passes its" in y and t - 12000 <= u <= t], [u for u, y in v["sp"] if "F-25c6k7c" in y and t - 12000 <= u <= t], [u for u, y in v["sp"] if "would have crossed" in y]))
        would = next((t for t, x in v["sp"] if "F-25c4gt" in x and "would have crossed" in x), None)
        both = any("has both a shield and an iron chestplate" in x for _, x in v["sp"])
        if would is None or both or v["dead"]:
            continue
        goals = [(t, m[1]) for t, x in v["sp"] for m in [re.search(r" goal at -?\d+ -?\d+ -?\d+: (.*)", x)] if m]
        lack = [k for k, p in HAVE.items() if not any(re.search(p, x) for _, x in v["sp"])]
        n = iron(v)
        print("| %s %s | %.0f | %.0f | %s | %d (most %d) | %s | %s |" % (v["s"], v["p"], (v["end"] - would) / 1200, (v["end"] - v["born"]) / 1200, " and ".join(lack) or "had made or picked up both, not worn or lost", n[-1][1], max(k for _, k, _ in n),
              "; ".join(times(goals, v["end"] - 6000, v["end"], plain)[:2]), "; ".join(times(goals, would, v["end"], kind, ALL))))
    print("\nAll holds together, player minutes since the clock ran out: " + ", ".join("%s %.0f (%.0f%%)" % (k, n / 1200, 100 * n / sum(ALL.values())) for k, n in ALL.most_common()))
    print("\nChestplates made at Prepare after a death: %d" % len(plates))
    for s, p, t, gg, k7c, w in plates:
        print("  %s %s %d; F-25c4gg's line in the 12,000 ticks before: %s; F-25c6k7c's: %s; after the kit's clock had run out: %s" % (s, p, t, gg or "no", len(k7c) or "no", "yes" if w and w[0] < t else "no"))


if __name__ == "__main__":
    main()
