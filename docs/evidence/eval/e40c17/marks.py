"""The counts of e40c17's card that no other script gives: marks.py RUN ...      a RUN holds SEED/console.txt

- F-25c4gn: casts refused ("It could not cast onto the water") against fish caught (native_fish COMPLETED).
- F-25c4gw: breaks for a bed's room refused, and the longest spell of them: one player's, no more than 200 ticks apart.
- F-25c4ea1: trips into the Nether begun under 18 food with nothing to eat, and how many ended in death there.
- F-25c4gg: chestplates made at Prepare after a death with its line "passes its ... over till day" in the 12,000 ticks before.
- Blocked players: "requires reconciliation", and the ticks to the game's end (F-22c228)."""
import re
import sys
from pathlib import Path

sys.dont_write_bytecode = True
EVAL = Path(__file__).resolve().parents[1]
sys.path[:0] = [str(EVAL / "deaths-reached" / "scripts"), str(EVAL / "nether-deaths" / "scripts")]
import figures
from facts import NAMES, read


def main():
    for run in sys.argv[1:]:
        fish = refused = rooms = longest = 0
        hungry, plates, lost = [], [], []
        for f in sorted(Path(run).glob("*/console.txt")):
            seed, (log, tick) = f.parent.name, read(str(f))
            end = tick(len(log) - 1)
            hungry += [(seed, t["player"], t["began"], t["food_in"], t["ended"]) for t in figures.read(seed, str(f))[1] if t["none"] and t["food_in"] < 18]
            for p in NAMES:
                spell, last, dead, stage, night = 0, None, False, "", None
                for i, x in enumerate(log):
                    if p not in x[:90]:
                        continue
                    if re.match(p + r" native_fish COMPLETED", x):
                        fish += 1
                    elif re.match(p + r" native_fish BLOCKED: It could not cast", x):
                        refused += 1
                    elif re.match(p + r" native_break refused: .*Room for its bed", x):
                        rooms += 1
                        spell = spell + 1 if last is not None and tick(i) - last <= 200 else 1
                        last, longest = tick(i), max(longest, spell)
                    elif re.match(p + r" died at ", x):
                        dead, night = True, None
                    elif "F-25c4gg: %s at" % p in x and "passes its" in x:
                        night = tick(i)
                    elif re.match(p + r": leaves the player list by its own body \(detached: .*reconciliation", x):
                        lost.append((seed, p, tick(i), end - tick(i)))
                    else:
                        m = re.match(p + r" goal at -?\d+ -?\d+ -?\d+: (.*)", x)
                        if m and "chestplate" in m[1]:
                            stage = m[1]
                        if dead and stage.startswith("End: Prepare") and re.match(p + r" native_craft COMPLETED \[Craft iron chestplate", x):
                            plates.append((seed, p, tick(i), night is not None and tick(i) - night <= 12000))
        print("%s\n  F-25c4gn: %d casts refused, %d fish caught" % (Path(run).name, refused, fish))
        print("  F-25c4gw: %d breaks for a bed's room refused, the longest spell %d" % (rooms, longest))
        print("  F-25c4ea1: %d trips begun under 18 food with nothing to eat, %d ended in death: %s" % (len(hungry), sum(h[4] == "died" for h in hungry), [h for h in hungry if h[4] == "died"]))
        print("  F-25c4gg: %d chestplates at Prepare after a death, %d with its line before: %s" % (len(plates), sum(q[3] for q in plates), plates))
        print("  blocked: %s" % lost)


if __name__ == "__main__":
    main()
