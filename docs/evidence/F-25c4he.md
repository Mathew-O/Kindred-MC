# F-25c4he — After a death the iron goes into the chestplate before boots

Date: 2026-12-27
Agent / branch: Claude, FACTIONS A (claude/f25c4gz-wood-errand-1227, with F-25c4gz), at the lead's word
Build: #1117's head `589c3182b` (F-25c4gy on train 81's main), main merged in after train 82, and this change
Status: in progress (code in, with the lead; nothing counted)

## The fault (the lead's read of arm B and arm A, ten games each)

`StrongholdRunPlanner.prepare` puts an iron sword (2 ingots), a helmet (5) and boots (4) before the kit after a death. Boots
are asked for while `armorPieces() < 3`, and that counts pieces worn or carried, whichever place they fill. So with one pair
on it makes a second, and a third.

| Later lives, ten games each | Arm B | Arm A |
|---|---|---|
| asked for a chestplate / made one | 39 / 17 | 41 / 9 |
| spent iron on other pieces first | 20 lives, 191 iron | 13 lives, 66 iron |
| three pairs of boots | 10 lives | 0 |
| two pairs | 2 | 3 |
| minutes from the first such piece to the chestplate or the life's end | 938 | 398 |

505 Echo in arm B made a sword, then boots at 08:16, 08:22 and 08:23, and never a chestplate. In a first life the code does the
same: a chestplate on and four iron gives boots, and four more a second pair (`armorPieces()` 2, under 3).

## The rule (the lead's)

- **(a)** While the kit still wants a chestplate: a sword, a helmet and boots only from iron beyond its eight, and beyond one
  more while a shield is wanted.
- **(b)** In every life: no piece for a place it already has one as good for (iron or better), worn or carried.
- **One line a life,** only when it holds iron back: `F-25c4he: <name> holds <n> iron for its chestplate ...`.

## Criteria, committed before any counted run

- **JUnit** for the planner, `StrongholdRunPlannerTest` (or its own class):
  - with the kit wanting the chestplate, four or seven ingots make no sword, helmet or boots, and eight make the
    chestplate's step;
  - with a shield wanted as well, nine are kept;
  - beyond the reserve, the pieces as before;
  - boots never for a pair worn or carried, a helmet never for one worn or carried, in any life;
  - with the places unknown (the snapshot's older makers), as before.
- **`NativePlateFirstGameTests` (new, STAGED):** killed and respawned on the plot. In its pack: an iron sword, a shield, a
  stone pickaxe, a crafting table, a furnace, coal, and four iron ingots; the other four iron ore set in sight on the plot,
  known.
  - **PLATE:** met when an iron chestplate is made before any iron helmet or boots, within the watch. Main at least 7 of 10
    with boots and no chestplate; the change 40 of 40.
  - **WORN (guard):** as PLATE, with an iron chestplate worn. Met when there is never more than one pair of iron boots, worn
    or carried. 40 of 40.
- **The classes:** one class round for this row and F-25c4gz together (the Prepare, kit and armour classes, named on the
  page with their times).
- **The gate:** one short gate for the branch.

## The mark (the lead's), the first ten full games with it

A chestplate in at least 60% of later lives that ask for one (arm B 44%), and no life with two pairs of boots = done; 48% or
less = comes back.

## Results

- The code: `StrongholdRunPlanner.ironKept` (8 ingots, 9 with a shield wanted, while the kit wants an iron chestplate;
  no iron sword, helmet or boots from them), `StrongholdRunSnapshot.armorSlots` and `freeFor` (which places are held,
  iron or better, worn or carried; no piece for one already held), and `StrongholdLeg`'s line once a life.
- JUnit: `ChestplateFirstTest` 4 of 4; the core and adapter suites, 1,878 tests, 0 failures.
- The fixture and the counts: to come, after the lead has read the code.

## Remaining

- `NativePlateFirstGameTests` on the branch; the counts (main red, the change 19 of 20 then 40 of 40); one class round
  with F-25c4gz; one short gate.
