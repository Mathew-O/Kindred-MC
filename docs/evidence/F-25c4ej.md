# F-25c4ej: food in the bag before work (design)

Date: 2026-12-22
Agent / branch: Claude (MODES on MOVEMENT), `claude/movement-1222-food-design`, at the lead's word
Status: design approved by the lead with the rulings at the end, 2026-12-22. Fixtures and criteria for A and B written; no code yet. Where a ruling differs from the text above it, the ruling holds.

**The proposal in one line:** take 24 food points while it is cheap, don't start work below with under 12, look for game properly when there is none in sight, and start back up while one meal is still in the bag.

## What the consoles show

Read: e40c12's 101, 202, 303 and 20261030 (main `6927f5d8`) and e40c12r's 20261030, the same build on a GitHub runner. 15 players, each up to its first death unless said. The two 20261030 runs share a seed. Minutes are game minutes.

**1. Most players had almost no food to begin with.**

| Start | Players | Raw meat picked up before the first iron work below Y 50 |
|---|---|---|
| Animals at spawn (101, 202) | 6 | 3 to 6 pieces, within the first 12 minutes |
| 303 | 3 | 6 (Echo, a cow 18 off); 0 (Sol); Kindred did no such work before its first death and had 0 in its first 20 minutes |
| 20261030, both runs | 6 | **0, all six** |

**2. On the poor starts there was game, but farther than anyone looked.** The first animal each of those seven players went for was 87 to 182 blocks from its start, 26 to 209 minutes in.

**3. "One look" is about four seconds.** Of 161 looks in these runs the median lasted 3.8 s and went 13 blocks. 35 were logged as ended with none found, and then nothing more is tried until the player holds more food: "its one look spent" is the commonest thing the floor says when active (about 4,100 lines).

**4. Food goes at about 3 to 4 minutes a point.** From readings at least 2 minutes apart with no meal between: 144 points in 583 minutes, 4.0 a point overall; median 2.9 where two or more points went. The fastest was 0.5, in a long fight. Idle time is in these, so 2.9 is used below.

**5. A climb out takes about a minute for each 10 blocks** (19 climbs of 15 blocks or more, median 0.93). The longest were 11 to 17 minutes.

**6. The climb for food starts too late to work.** Today's condition: health under 10, nothing edible in the bag, food under 18, in the Overworld, by day. Health only comes back at food 18 or more, so it starts once the player can no longer heal.

| Group A player | Where its first climb for food began | Last health / food reading before it |
|---|---|---|
| 202 Echo | Y -49 | 9.5 / 7 |
| 303 Kindred | Y 94, under cover | 14.7 / 0 (0.7 min earlier) |
| 20261030 Sol | Y 100, then Y 19 | none logged |
| 20261030 Echo | Y 39 | 8.1 / 6 |
| 20261030 Kindred | Y 78 | 1.8 / 4 (6 min earlier) |
| r Sol | Y -50 | 12.6 / 3 (4 min earlier) |
| r Echo | never: it stayed over 10 health until its last fight | 15.3 / 2 |
| r Kindred | Y 14 | 9.0 / 15 (9 min earlier) |

## The design

### Unit: food points, not items

Three items can be 6 points (raw mutton) or 24 (steak). The bag is counted in the points its food gives as it is. Raw meat counts raw; cooking it is then a gain, not an assumption.

### A. Stock up while it is cheap

- **When:** on the surface, by day, 12 health or more, not casting, and game in sight.
- **How much: 24 points.** A half-hour trip below uses about 10 (30 ÷ 2.9). Healing 10 health costs about 15 more (6 exhaustion a health point in vanilla, 4 to a food point). That is 25, rounded to 24: 8 raw beef, or 3 steaks.
- **The herd in one stop:** it goes on to the next animal in sight until it has the 24, for at most 90 s, leaving two adults of a kind when it can see at least three. Today it normally stops at 6 items.
- **Then cook** where the plan already cooks: at a furnace with fuel. No new stop.

### B. A floor of 12 points before work below or a crossing

- **12 is half the stock:** a short trip, or one small heal. Today's floor is 3 items.
- Under it, on the surface by day, it looks for game before going down.
- **A real look:** up to 160 blocks out, on up to two headings, away from ground it has already walked. 160 because the first game on poor starts was at 87 to 182. A straight 160 blocks at a sprint is about 30 s; allow a minute a heading on real ground.

### C. When there is no game

In this order, each only if it is there already:
1. **Fish,** as today: a rod or its makings in hand, and water within 12 blocks.
2. **Keep rotten flesh** while the bag is under the floor, up to 4, instead of dropping it as surplus. It is already eaten as a last resort. Small: 3 drops completed in these runs.
3. **A second look,** the next time it is on the surface by day and at least 20 minutes after the last.

Bread is left out: the goal has no step that harvests a crop or takes hay, and that would be a feature of its own.

**It never waits for ever.** Before its first work below, A and B together take **at most 3 minutes**. After that it goes down with what it has, and says so in one line. Later looks: at most 2 minutes in any 20.

### D. Start back up with one meal left

- **When:** in the Overworld, below ground, the bag at 4 points or less, and food at 18 or less. Health does not matter.
- **Why there:** a median climb of 50 blocks costs about 5 minutes, or 2 points. Leaving at 18 with one meal, it can eat on the way and still be near 18 on top. Leaving with an empty bag it can't, which is Group A.
- **Not started by night,** as today: it goes on with its work and starts at dawn.
- **Bounded:** once every 20 minutes at most, and not when B's looks have found no game near this place. Without that, a player on a seed like 20261030 would go up and down for nothing.
- **Today's climb** (under 10 health) stays as the last resort.

### After a death

A respawned player has full hunger and an empty bag, so B's floor holds it before its next work below. That is meant to cover CENSUS 2's hungry-and-hurt repeat deaths too (6). **Not yet checked against those six:** I have asked CENSUS 2 for the list.

## What it must not break

| Thing | How |
|---|---|
| The cast at its own water (127500) | Nothing in A to D while a frame is being cast, as F-25c4ea has it. 127500 is in the gate. |
| The crossing hold (F-25c6j1) | Untouched. B gives nothing at a crossing the hold has, as today. |
| The night, and hurt players | A and B are not offered at night or under 12 health, as today. |
| CENSUS 2's change to the look | It lands first; this is built on it. |

## What it costs

- **The bar:** first iron pickaxe, median 20.7 minutes (the lead's figure for e40c12) against 30. The 3-minute cap keeps the worst case under 24 at that median.
- **F-25c4ea's cost line applies:** median pickaxe over 30, or more than 5 minutes over e40c10's 18.8 (23.8); portal lit under 7 of 10. **3 minutes on 20.7 is 23.7, right at that second line.** If that is too tight, the cap should be 2 minutes, which still allows one full look.

## What this would and wouldn't have changed

Of the 11 first deaths with no food:
- **Likely helped by stocking up (A):** 202 Echo and 202 Sol, with sheep at spawn, which took 4 to 6 pieces; and 303 Kindred, which had a sheep 27 blocks off at the start and took none in its first 20 minutes.
- **Helped only if a look reaches game (B):** the six on 20261030.
- **Partly:** 101 Sol, which died in a crowd fight.
- **Not:** 202 Kindred, which was stuck in water.

So on the poorest seed it all rests on B's look, and that is the part I am least sure of. This is one build, 15 players and 5 runs, and none of it shows that a fed player would have lived.

## Slices, in order

1. **A and the point count.** Fixture: a herd at spawn. Main goes below with under 12 points; the branch has 24.
2. **B's look and its caps,** with C's flesh. Fixtures: game 120 blocks off, out of sight; and no game at all, where it must go down within the cap.
3. **D.** Fixture: 50 below, one meal left, food 18, health full, game on top. Main works on; the branch comes up and arrives able to heal. Guard: the same with no game known, where it must not go up twice.

Each gets its own criteria first, its own runs and its own gate. Slice 1 is the cheapest and helps the most common start; slice 2 matters most on the poor ones.

## The lead's rulings (2026-12-22)

1. **The cap is 2 minutes** for A and B together before the first iron pickaxe. The first time a player that has its pickaxe is on the surface by day with under 12 points, B may look for up to 5 minutes, on both headings. After that, 2 minutes in any 20.
2. **Order: A, then B with C, then D.** B's main runs start with A's.
3. **A shared herd:** with a teammate in sight who is under 12 points, a player stops at 12 and leaves the rest. Leaving two adults applies only once its own 12 is met.
4. **D also:** never during a fight, never out of a dug-in shelter at night; and when B's looks found nothing near, it logs that it stays down and why.
5. **A player with nothing** (settled with CENSUS 2, F-25c6k11): hurt and out of food first; then arming itself, at most 6,000 ticks of daylight; then the rest, this row's stocking up included. While arming it still takes game in sight at food 14 or less. So A and B start once it has a weapon or that time is up.

**CENSUS 2's F-25c6k10 lands first.** It changes `floorLook`; B is built on it. The hungry-and-hurt repeat deaths are this row's now. Read against the design, the six:

| Death | Stage | Hunger | Weapon |
|---|---|---|---|
| 202 Kindred #2 | Iron | 17 | stone sword, crossbow |
| 20261030 Sol #2 (fell) | End: Nether | 2 | iron sword, bow |
| 20261030 Echo #2 | End: Nether | 3 | iron sword, bow |
| r Kindred #3 | End: Nether | 10 | stone sword |
| r Kindred #6 | End: Prepare | 10 | none |
| r Echo #6 (a phantom; borderline) | End: Prepare | 8 | stone sword |

Five of the six were past the portal, so **B's floor has to hold in the End's stages as well as before the iron.** Kindred #6 had no weapon, so F-25c6k11 comes first for it. Whether food would have saved any of them is not known.

## What is measured live

Committed before any batch has the change. Read on **e40c14**, with e40c13 as the "before". e40c12's numbers (main `6927f5d8`, its four container seeds, 12 players):

| Measure | e40c12 |
|---|---|
| Share of play with no food at all (by ticks) | 23.2% (withdrawn, below) |
| The same, Sol / Echo / Kindred | 101: 0 / 5 / 11%. 202: 17 / 2 / 31%. 303: 37 / 4 / 27%. 20261030: 50 / 40 / 54% |
| Food points at the first descent below Y 50 (picked up by then, meals not taken off, so an upper bound) | 101: 9 / 18 / 9. 202: 8 / 12 / 10. 303: 0 / 15 / 19. 20261030: 0 / 0 / 0 |
| Food at the first descent after the iron pickaxe (the floor's last reading, in items: points were not logged) | 101: Sol 0. 202: Sol 0, Kindred 2. 303: Sol 0, Echo 1. 20261030: 0 / 0 / 0. No reading for the other four |
| Deaths with an empty bag in the 2 minutes before | 6 of 41, an undercount: the line shows only when the floor is considered |
| Median minutes to an iron pickaxe | 20.7 (the lead's figure) |

**If the share with no food does not at least halve (26.0% or less, corrected below), it has not worked, whatever the deaths do.** The floor's line keeps its item count, so the share is read the same way on both sides; the points go beside it. F-25c4ea's cost line applies too: a median pickaxe over 23.8 minutes, or the portal lit in under 7 of 10.

**Corrected 2026-12-23: the 23.2% is withdrawn as the "before", and the 11.6% with it.** It counted only the time between two readings of the food line at most 60 ticks apart, which sees about a quarter of play (26%), and it was e40c12's, not e40c13's. Carrying each reading forward until the next covers all of it:

| Batch | Readings close together (the withdrawn way) | Each carried to the next | Share of readings |
|---|---|---|---|
| e40c12, its four seeds | 23.2% | 52.0% | 26.2% |
| e40c12r | 31.1% | 63.4% | 35.0% |
| e40c13, the "before" | 31.0% | **52.0%** | 36.3% |

**The bar on e40c14 is 26.0% or less, read by carrying each reading forward, against e40c13's 52.0%.** The rule is as it was, at least half, and it was set before e40c14 exists (the lead, 2026-12-22). RUNNER 2 ran the same script on all three batches and got the same figures. The script is `tools/corpus/food_share.py`, which comes in with #873.

## The fixtures for A and B (STAGED), and their bars

`NativeFoodStockGameTests`; the staging is in its class comment. Every player in them holds a stone sword, so ruling 5's arming is behind it.

| Case | Slice | It fails if | Main ×10 | Branch ×20 |
|---|---|---|---|---|
| Herd: one player, 8 cows within 20 | A | it leaves getting food with under 24 points, or takes 1,800 ticks or more, or dies | fails at least 7 | passes at least 19 |
| Shared: two teammates, the same 8 cows | A | either leaves with under 12, or either holds 24 or more while the other is under 12, or one dies | fails at least 7 | passes at least 19 |
| Far: the iron's kit, no food, cows 100 off down a walled strip | B | its iron's work begins with under 12 points, or it dies | fails at least 7 | passes at least 19 |
| None: Far without the cows | B, a guard | its iron's work has not begun in 2,640 ticks, or it dies | passes at least 9 | passes at least 19 |

- **NOT TESTED** (the judged step never came in 6,000 ticks) counts against the branch and does not count as a failure of main.
- **The strip is walled close behind the player,** and main's look went that way in the one local trial: 6 blocks, then blocked. So Far does not show how far main's look goes on open ground; the consoles do (median 13 blocks). For the branch, a heading with no ground to walk is not one of its two.
- **None says nothing about main's cap:** main goes to work at once. It is there to hold the branch to its cap.
- One local trial on main, not counted: Herd left at 70 ticks with 9 points; Shared at 108 and 69 with 9 each; Far went to work at 32 ticks with 0; None passed.

## Slice A: what was built, and its runs

`FoodStock` (pure: how much, how long, which animals are left), `PortalRunCampaign.stockFood`, asked by day after a drop close by and before valuables, detours and the plan's own steps; `PlayerRuntime` tells it whether a teammate it can see is short. Its details beyond the design:
- **After a stop that ran its 90 s out, no new one for 5 minutes** (6,000 ticks), so an animal it cannot reach does not hold it.
- **It goes only for what is in sight.** The walk back to where game was last seen stays with the plan's own small stock.
- **"Armed" is a sword or an axe on the hotbar.** Unarmed, the plan's own stock (3 items) is as it was. F-25c6k11's daylight clock is to be joined on when it lands.
- **Its lines:** "food stock: N of 24 points; <step>" at most once a second, "food stock: ends at N points: <why>" once a stop, and "food in the bag: N points, M items, at Y y" when the bag changes, for the live measures.

Counted runs on GitHub runners:

| Case | Main ×10 (`7d893a0c`, run 51113585190) | Slice A ×20 (`e0698b70`, run 51114473193) |
|---|---|---|
| Herd | fails 10/10 (left with 9 to 15 points) | passes 20/20 (24 or 27 points, at 188 to 193 ticks, 4 cows of 8 left) |
| Shared | fails 9/10 | passes 20/20 (12 to 18 points each, 2 cows of 8 left) |
| Far (slice B's) | fails 10/10 | not judged for A |
| None (slice B's guard) | passes 10/10 | passes 20/20 |

So at a herd it takes about 6 to 10 s to get there. These are still cows on a flat field: live ones run, and cost more.

### What ends a stop

| What | The check |
|---|---|
| A fight | The plan asks `defend` before `stockFood` on every decision, and a step already running is cut by `PortalRunCampaign.stopFor`, as any goal step is |
| Dusk | `stockFood` is asked only while `night(world)` is false. A step already running is one strike or one walk of 24 blocks at most, and it finishes |
| A teammate's call | **Only some of them.** Supplies it was asked to bring (`deliveryCandidates`), a hand-over it promised and its match's fight are chosen before the goal is asked at all. A shared team task scores 68 against the goal's 70, so it does not end a stop, nor any other goal step. That was so before this change. A stop lasts 90 s at most |

### The animals it leaves

- **Herd, 4 of 8 left:** neither rule nor luck about the herd. It had its 24 points after four cows.
- **Shared, 2 of 8 left:** by rule. From 12 points it leaves the last two of a kind in sight, and 32 of the stops ended with "the last two left".
- **The rule does not protect a herd in general.** It holds in this stop only. Under 12 points a player takes the last two. So do the plan's own hunts, which spare none: with a stone pickaxe the plan wants 6 *items*, so a player that stops at 4 raw beef (12 points) hunts on into the last two. And "in sight" is 24 blocks, counted by each player for itself. Filed as F-25c4en.

### Slice A: related classes and the gate

**Related classes ×3** (18 classes with farm animals in them, `e0698b70`, run 51114473193): 187 of 188 tests passed all three. `goalExploresACaveAndMinesIronItCouldNotSeeAtFirst` failed 1 of 3: the player dug a branch mine instead of walking round the corner. It held 25 points and logged no stock line. Compared ×20 a side (run 51121404947): main fails it 1 of 20 the same way, slice A 0 of 20. Not slice A's.

**The gate** (run 51116571208, `e0698b70`): its verdict is **"fails"**, on two confirmed scenes.

| Confirmed scene | Branch failed | Main failed | Slice A's stock lines in it |
|---|---|---|---|
| e40a15-dbf4e5c-8675309-kindred-69308 | 2 of 3 | 0 of 3 | none, in the gate's three runs or the confirms |
| e40a20-79a9aad-505-kindred-8833 | 2 of 3 | 1 of 3 | none, in the gate's three runs or the confirms |

**Slice A acted in 2 of the 472 scenes, 4 scene-runs of 1,416, and in none of them did it hunt an animal.** Each time it was a piece of food lying close by, never above 2 points.

| The two scenes it acted in | Slice A, 3 runs | Main, 6 runs |
|---|---|---|
| Deaths | 0 of 6 | 0 of 12 |
| Stuck | 3 of 6 | 6 of 12 |

So the gate shows neither harm nor good from stocking up. The corpus hardly has the case: about 3 of 469 players a run take any hunting step, on main and on slice A alike. What it does show is that the change stays quiet where there is no game.

Deaths by kind, the mean of the three runs (`death_count.py`, actual), all within their caps:

| Kind | Runs 1/2/3 | Mean | Cap |
|---|---|---|---|
| zombie | 36/33/33 | 34 | 42 |
| skeleton | 22/17/18 | 19 | 22 |
| drowned | 10/10/10 | 10 | 10 |
| lava | 6/6/7 | 6.3 | 7.0 |
| spider | 2/2/6 | 3.3 | 8 |
| creeper | 3/5/4 | 4 | 5 |
| warden, witch | 1 each | 1 | 1 |
| fall | 1/0/0 | 0.3 | 2 |

**The lead cleared both scenes (2026-12-22), because slice A never acted in them.** That rests on "no stock line" meaning "it did not act", so the changed code was read for a path that can change a choice and print nothing:

| Changed code | Does it always print? |
|---|---|
| `stockFood` gives a step | Yes: the first step of a stop always has its line, or one within the second before, and the stop's end has its own |
| `hunt`, split into `foodDrops` and `gameInSight` | Same boxes, same tests, same order as before: no change of choice |
| `mateShort`, `FoodStock` | Read by `stockFood` only |
| **`stockFood` asks `hunt`, then gives no step** | **No.** `hunt` may note where it saw an animal, start a drop's settle wait or set a drop aside, and if its step is one already set aside, nothing is given and nothing said. A later hunt could then choose differently |

**The last now has a line** (`a94bba7c`, log only, after the gate, by the lead's word): "food stock: asked for a hunt at N points, its step set aside, none given", so in later batches no line means it did not act.

The last needs an animal or a piece of food in sight, by day, armed, at 12 health or more. **Neither blocking scene can reach it:** e40a15-…-69308 starts at time 21308 and runs 1,200 ticks, all night, when `stockFood` is not asked; e40a20-…-8833 has no farm animal and no dropped item in its recorded box.

**The corpus does not test slice A.** Its marker fired in 2 of 472 scenes, and it hunted an animal in none. Its evidence is its fixtures, and e40c14 is its first real test.

### Slice A at the crossing: a defect found after its gate, and its fix

**The design says the crossing hold (F-25c6j1) is untouched. It was not.** Hungry at its portal with nothing to eat, the trip's own hold hunts, goes back to where it last saw game, and gives up on its own clock. Slice A's stop came first and took the hunt over, in all nine runs read (slices A and B, and F-25c4en's). It lets go once the animal is out of sight. In one of F-25c4en's three related runs the cow got away and the player went through unfed: `NativeHungryCrossingGameTests.hungryWithAnAnimalUpItsStairItEatsBeforeGoingThrough` failed. My related runs had passed it 3 of 3 for A and for B, and I had read no further.

**The fix:** `stockFood` gives nothing on the End's trip in the Overworld with food at 6 or less and nothing to eat. A first version (`6ea5286d`, never run) also asked that the trip be at its crossing. But the plan asks `stockFood` before the trip's own `next`, which sets the stage (`StrongholdLeg`, `stage = StrongholdRunPlanner.stage(...)`), so the first decision at the crossing would have gone by the stage before. Without that question it cannot be stale. Before the crossing, the trip's own "Out of food; hunt an animal in sight" comes first at that hunger, as on main.

**Its silent path is off there too.** That path is `stockFood` asking `hunt` and then giving no step. The new test stands before `hunt` is asked, in the same `if` as "below ground" and "in a pit", and returns. What runs before it (`FoodStock.verdict`, `rest`) is read by `stockFood` only. So at the crossing, hungry with nothing to eat, nothing of slice A's changes a choice. **The gate stands by that argument** (the lead's ruling: no new gate): the fix only gives main's answer back in that one situation, and neither of the gate's two scenes where slice A acted was in it.

**What is run, and the bar (written before the runs):** the crossing class ×20 on main (`3d40d341`), on slice A as gated, and with the fix. With the fix, no "food for the work ahead" step may be given at the crossing in any run, every test in the class passes at least 19 of 20, and the one above fails no more often than on main (one-sided Fisher p < 0.10 holds it).

**Result** (run 51158553504, ×20 a side):

| | Main `3d40d341` | Slice A as gated `25b1b0c8` | With the fix `afc017e7` |
|---|---|---|---|
| Runs with a "food for the work ahead" step at the crossing | 0 of 20 | **20 of 20** (107 steps) | **0 of 20** |
| `hungryWithAnAnimalUpItsStairItEatsBeforeGoingThrough` | passes 19 | passes 20 | passes 20 |
| The class's other three tests | pass 20 each | pass 20 each | pass 20 each |

Every bar is met. **A correction:** the one failure that led here is not shown to be slice A's doing. As gated it passed this test 20 of 20, and main failed it once. What is shown is that it took the hold's place in every run, against the design, and that with the fix it does not.

**The fix is a code change, so slice A's own cases are run again** (the lead's word), on the fix with train 59 merged in (`48132000`), written before the runs: Herd, Shared and None, and every test of the crossing class, ×20, at least 19 of 20 each. Slice B, with the same fix and train 59 (`f7cf6235`), the same way: its Far, None, Herd, Shared, Flesh and Fleshfed, F-25c6k10's three cases, and the crossing class.

**Far was not in slice A's suite.** It is slice B's case, and slice A alone fails it by design, 20 of 20 below. Its test comes in with slice B, on the staging and bars above; in the runs named here it was in the class.

**Result, slice A** (run 51161797463, `48132000`, ×20): every bar met. Herd, Shared, None and the crossing class's four tests pass 20 of 20 each, with no "food for the work ahead" step by any player of the crossing class in any run. The code merged is the same; only Far's test was taken out after.

## Slice D: parked until e40c14 (the lead's ruling, 2026-12-22)

Written, never counted, and left as it is on `claude/movement-1222-food-climb` (`4b7cb4c6f`): `MealClimb`, `PortalRunCampaign.mealClimb`, `NativeMealClimbGameTests`, and a longer account in this file there.

**1. The approved trigger could not do what it was for.** It asked for 4 points or less in the bag *and* food at 18 or less. A player eats a raw beef as soon as food is down to 18, so the climb would begin only once the bag was empty. Suggested instead: 4 points or less, and either something still in the bag or food at 18 or less.

**2. As written it would cost about 24% of player time,** against the lead's bar of about 5%. `tools/corpus/meal_climb_cost.py` replayed it over e40c12's four container seeds and e40c12r's 20261030, 15 players of 240 minutes:

| Rule | Climbs | Share of play | 101 / 202 / 303 / 20261030 / r20261030 |
|---|---|---|---|
| Either half, once in 20 min, any depth | 79 | **23.8%** | 11.2 / 37.8 / 6.3 / 14.5 / 49.1% |
| Only with its last meal in the bag | 11 | 2.3% | 1.3 / 8.5 / 0.4 / 0.0 / 1.0% |
| Only with an empty bag, at food 18 | 74 | 22.8% | 11.0 / 33.5 / 5.9 / 14.5 / 49.1% |
| Either, once in 40 min, at most 40 blocks down | 36 | 4.4% | 4.0 / 4.9 / 2.2 / 3.6 / 7.2% |
| Today's climb, hurt and out of food (measured) | | 4.4% | 0.0 / 0.9 / 2.3 / 6.9 / 12.0% |

The estimate's two limits pull opposite ways: no climb is credited with the food it brings, on bags neither A nor B had filled (too high); and the looking on top is not counted (too low).

**Why it waits:** the bags are empty mainly because players never fill them, which A and B are for. At 40 blocks it would also leave out the two first deaths at Y -49 and -50.

**What brings it back:** run the same tool on e40c14's consoles, once A and B are both in that batch. If players still run out below ground often enough that a climb would save more minutes, or deaths, than it costs, it returns, starting with "only with its last meal in the bag".

**Any later version keeps to these:**
- The lead's guards: never in a fight, never at night, not where a look has just found nothing.
- The portal's stages and End: Prepare only; the crossing is F-25c6j1's.
- Never once a dig down to a portal has begun. The border, agreed with REFACTOR (F-25c6k6) on 2026-12-22 and worded alike in both rows: "While the dig down to the portal is open (`StrongholdLeg.descentOpen()`), no climb for food starts; before it begins, the food floor comes first; eating what is held and today's climb when hurt and unfed are as on main." `descentOpen()` comes with F-25c6k6. The dig begins only at the crossing, but it can be left part-way (the night, a death, hurt and unfed); the player is not digging then, and a climb may start.
- Only if it can get back up: a pickaxe with uses enough for the height, or its own way it can walk (F-25c6k16). Not built or tested.

## Slice B: F-25c6k10's guard, changed

**Before:** an undisturbed look goes to one target, is walked to its end once, and no other target is ever set. **Now:** one whole look goes along up to two headings, then stops. The design's look has two headings, so the old expectation no longer described the right behaviour (the lead's ruling, 2026-12-22). F-25c6k10's own change keeps the old one.

`NativeFoodLookEndGameTests`, case (c), was committed at `e4a63b3e` and then run once on each of five builds of slice B broken on purpose, and once on slice B itself, all local:

| Build | Result |
|---|---|
| Slice B | passes |
| The look is never spent: it looks again and again | fails: "A new look 1 ticks after the last ended" |
| The same, with no end line and no time limit | fails: "A third heading" |
| Three headings, the way back allowed | fails: "A third heading" |
| The second heading taken 12 blocks into the first | fails: "A second heading … before the first was walked out" |
| It stands with its look unfinished, no time limit | fails: "Still looking past its cap" |

A first try at the three-heading build passed: with both ways back ruled out it had no third way to go, so it never took one. The player here has no iron pickaxe, so the guard holds it to 2 minutes. The 5 minutes for the first look with the pickaxe is held by `FoodStockTest` only.

### Slice B's counted runs: what is run, and the bars

Written before the runs. B is on F-25c6k10 at `95419f21` (#834), whose own Java is the same as what B was written on.
- **×20:** Far and None at the bars above (19 of 20 each); Herd and Shared again (19 of 20 each); F-25c6k10's three cases, (c) as changed here, at 19 of 20 each.
- **×3:** the classes with farm animals in them, as for slice A, all to pass; a failure is read, and compared with main if B could have reached it.
- Main's ×10 for Far and None is from `7d893a0c`, before train 58.

**Results** (run 51122500000, `242b9082`): every bar met.

| Case | Main ×10 (`7d893a0c`) | Slice B ×20 |
|---|---|---|
| Far | fails 10/10, with 0 points at 31 to 75 ticks | passes 20/20: 21 or 24 points, 102 blocks out, at work by 507 to 550 ticks |
| None | passes 10/10 | passes 20/20: at work by 468 to 473 ticks, after going 109 blocks out |
| Herd, Shared | fail 10/10, 9/10 | pass 20/20 each |
| F-25c6k10's death and fight cases, and the changed guard (c) | not run here | pass 20/20 each |

The related classes ×3: 188 of 188 pass. If the game is not there, the look costs about 22 s here: 109 blocks on a flat walled strip, only one heading long enough to count. On open ground it can take its full 2 minutes.

### C's rotten flesh: the fixture and its bars (written before its counted runs)

C's fishing is as on main and its second look is held by `FoodStockTest`'s times; the flesh rule had no fixture. Two cases in `NativeFoodStockGameTests`, STAGED: a full pack whose only surplus is 10 rotten flesh.

| Case | It passes if its fewest over 300 ticks is | Main ×10 | Branch ×20 |
|---|---|---|---|
| Flesh: nothing else to eat | exactly 4: it drops some and keeps some | fails at least 7 | passes at least 19 |
| Fleshfed, a guard: 16 raw beef held | none: it makes room as before | passes at least 9 | passes at least 19 |

One local trial each, not counted: the branch passes both; with the rule switched off, Flesh fails (none left) and Fleshfed passes.

**Results** (run 51141380701, main side `41fb37d8`, slice B `54fb128a`): both bars met. Flesh fails 10 of 10 on main and passes 20 of 20 on slice B; Fleshfed passes 10 of 10 and 20 of 20.

### Slice B: the gate (run 51140225049, `242b9082`)

**Verdict "fails", on two confirmed scenes. The change acted in 39 of 472 scenes, 94 scene-runs.** In those: 90 passed, 1 died, 3 stuck, against 88.2, 2.5 and 3.3 expected from main's six earlier runs. So no harm shown there, and no benefit big enough to call. All 94 were in the portal's stages at hunger over 6; none was at a crossing.

The one death (e40a15-dbf4e5c-505-kindred-5689, by a spider): its look pointed north and was broken off by a zombie within the same second, before the player had moved. It died some 15 blocks to the south-east, after running from a creeper, with four spiders within 8 blocks at its first fight. The look did not walk it to the spider. Main opens with the same look in 1 of 6 runs.

Deaths by kind, three-run means (`death_count.py`, actual): zombie 35.3, skeleton 17.3, drowned 10, lava 6.0, creeper 3.3, spider 2.3, witch 1, warden, fall and slime 0.3 each, all within their caps. **"Other" is over, 1.33 against 1,** and cleared by the lead: two by a husk and two by a warden's shriek, none within 10 s of a line of this change.

**The two scenes**

| Alone | f29e-on-1530142077-echo-83228 | factions-e40a16seeds-b7b4bec-707-kindred-88286 |
|---|---|---|
| Branch failed, gate and confirm | 2 of 3, 2 of 3 | 3 of 3, 3 of 3 |
| Main failed, confirm | 1 of 3 | 0 of 3 |
| Main in earlier gates' confirms (`tools/corpus/scene_history.py`) | about 61% | about 22% |
| 20 a side at the merge base, alternating, local | not run | branch 7, main 8 (one-sided p = 0.74) |

Six in a row on 88286 was a failed bar, and the 20 a side could have held slice B but not cleared it (the lead). What clears it is that no changed line acts in either scene:

**Every changed line, and what it does there.** Line numbers are `PortalRunCampaign`'s at `242b9082` unless said. The counts are from a build that counts each time a changed line is asked and each time its answer differs from main's, 10 runs of each scene (3 of 10 died in each).

| Changed line | In 88286 (night, 6.0 health, food 8, nothing to eat) | In 83228 (day, 1.8 health, nothing to eat) |
|---|---|---|
| The floor's condition, points for items: `PortalRunPlanner` 293, `StrongholdRunPlanner` | same answer as main in 2,461 plans: no points and no items | same in 2,604 |
| `stockFood`, 3647 to 3648 | reached 708 times and **not asked: `if (!night)`**, `night` from 3562 | asked 57 times, **no each time: under 12 health**, 6244, before it asks the hunt |
| The food floor past its guard, 6062, and all of the new look behind it (6093, 6987) | never asked: no such step was reached | never asked |
| Its look broken off (13064) or ended by a death (1331) | broken off 15 times with no look on: `if (floorLook == null) return`, 6279 | 5 times, the same |
| The floor held again, 6289 | returns at once: `floorOn` is set only past the guard (6087) | the same |
| Rotten flesh kept, 4331 | room asked 2,376 times, no flesh held, 0 kept | 2,600 times, 0 kept |
| `explore` with ways left out, 6987 | not asked | asked 1,069 times as main asks it, with none left out |
| `hunt` split into `foodDrops` and `gameInSight`, 13564 and 13587 | the same boxes (24, 8, 24 less 16, 4, 16 is 8, 4, 8), the same tests in the same order | the same |
| `mateShort`, 797; the points in the snapshots | read only by the lines above | the same |
| Lines printed: food in the bag, 3280; the refused step's name | print only | print only |

**Answers that differ from main's: 0 in all 20 runs,** and no line of this change in the gate's three runs or the three confirms of either scene.

**The first step that differs in 88286.** The first decision is "Hunt chicken" or "Fight zombie", by whether the zombie is on the player yet. Over the 20 a side it was the fight in 7 of main's runs and 9 of the branch's; slice A's three gate runs all began with the fight and lived. Both sides take both, and both live and die by either. Six failures together look like chance.

These runs were before the crossing's fix and the flesh line. The fix only takes a step away, at a crossing; the line only prints.

### Slice B on the crossing's fix and train 59

**Result** (run 51161797463, `f7cf6235`, ×20): every bar met. Far, None, Herd, Shared, Flesh, Fleshfed, F-25c6k10's three cases and the crossing class's four tests pass 20 of 20 each, with no "food for the work ahead" step by any player of the crossing class in any run. The code merged is the same.
