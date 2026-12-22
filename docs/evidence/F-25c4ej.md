# F-25c4ej: food in the bag before work (design)

Date: 2026-12-22
Agent / branch: Claude (MODES on MOVEMENT), `claude/movement-1222-food-design`, at the lead's word
Status: design for the lead's ruling. No code, no fixture yet.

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

## Questions for the lead

1. **The cap before the first work below: 3 minutes, or 2?** I lean to 2, for the cost line.
2. **Slice order:** 1, 2, 3 as above, or 2 first because eight of the fifteen started with no meat?
