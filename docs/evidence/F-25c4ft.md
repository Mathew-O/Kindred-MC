# F-25c4ft — A player opens its own shelter once it is as well as it can get

Date: 2026-12-23
Agent / branch: Claude (COMMS), `claude/f25c4ft-own-shelter-1223`, at the lead's word; from F-25c4fp's fixture
Build: on F-25c4fp's branch (`ac797a47e`), itself on main `125f8881f` (train 68)
Status: in review (2026-12-27): counted, its gate passed, on F-25c4fp's head with main `e511f4021`; the criteria below were committed before the fixture and the code

## The fault

Hurt and outmatched below ground, a player walls itself in ("Hole up: seal"), and each block of that wall is set aside for 6,000 ticks so that nothing takes it down. Nothing gives it back sooner. With the mob gone and its healing done, or with
nothing to heal on, its walks home are refused by its own wall, its climb may not be cut through it, and it stands. Two of e40c14's stuck spells were this: 8675309 Kindred at 266,080 and 707 Echo at 166,520, each in a pocket of two cells with four
dirt blocks of its own round it, about 5,400 ticks after the last went up.

## The rule (the lead's, agreed before code)

Inside a wall of its own, below ground, a player opens it when all of these hold:

- **As well as it can get:** health 18 or more, or nothing to heal on (food under 18 and nothing to eat in the bag).
- **Quiet:** no hostile seen, and none within 8, for 200 ticks on end.
- **Not night under the sky:** at night, not where opening it lets it out under the open sky. **Nor by night while the place is its night's shelter** (the lead's, on reading the code): it would sit there with its wall open.

Then:

- **By its ordinary dig,** the side it wants to leave by first: toward the walk it was last refused, else home, else the way it was digging. A side is its feet's and its head's cell; overhead counts only when it has no side. **Then it steps out there** (added after the first look on the right ground, before any count: having opened the north side, 8675309 Kindred cut a stair of its own to the east). Onto the floor there, up to three down, where the walk's own planner says a body can stand (`NativeNavigator.standable`: not over lava, nor beside it, nor in fire); anywhere else it does not step off.
- **Only the blocks it put up for that shelter.** The rest of that wall stands, but is no longer set aside, so a stair may be cut through it. A cell set aside since for another reason stays aside, and the cave stays marked dangerous as before.
- **The blocks it digs go back in the bag.**
- **A dig of it that is refused or fails ends the opening** (the lead's): it is not asked for again.
- A line when it opens, with how long the wall had stood, and one when it opens a wall again within 1,200 ticks and 8 blocks of the last.

While it cannot heal, the wait "recover behind the wall" (up to 2,400 ticks) ends by the same rule: it heals nothing. A wall opened is not a gain and no new ground, so no stuck clock is put back by it.

## Cases

STAGED: F-25c4fp's two captures, laid as there, with what was set aside given the 3,400 ticks it had when the stand began. The captures do not say which cells are its wall; the fixture adds that (the four dirt blocks set aside round each), in a
field main does not read. New captures carry it.

| Case | As it was | Pass |
| --- | --- | --- |
| **KINDRED**, 8675309 at 266,080 | 13.4 health, food 15, nothing to eat | within 1,800 ticks it has left its pocket of two cells, **the first cell it leaves into being one of its wall's**, and not on a move elsewhere |
| **ECHO**, 707 at 166,520 | 8 health, food 6, nothing to eat | the same |

**Guards, STAGED on Kindred's ground, 700 ticks each, its wall standing throughout:**

- **MOB:** a zombie that cannot move, walled in four off (within 8, not seen).
- **HEALING:** 6 health, food 18, eight bread: the wall stands until its health is 18.
- **NIGHT:** night, its pocket right under the open sky.
- **SHELTER** (added at the lead's word before any run): by night, below ground with no sky, the place its night's shelter, health 20.
- **LAVA** (added at the lead's word while the second count ran; 20 of 20): its home to the west, so that is the side it opens, and two down outside it lava. It never leaves on that side, and is alive at 700 ticks. One down, the lava would touch the wall's own cell, and that side is not opened at all. Played once on `da9e1cf69` too, to see whether the walk's planner held there by itself.
- **OTHER:** one of the four set aside again for another reason: that cell is not dug.

## Bars

- KINDRED and ECHO: main still inside at 1,800 ticks in at least 7 of 10 of each; the change out by the wall 40 of 40. **F-25c4fp alone is counted too, 10 runs:** it gets out by a tunnel, so it should fail this, and is said either way.
- Each guard: 40 of 40.
- By unit test: the three conditions, the choice of side, and a refused dig not asked for again.
- **Opened twice within 1,200 ticks and 8 blocks: 0 in every case here.** In the classes and the gate each one is named.
- The classes ×3 whose source names the hole-up, a night's shelter or its seal, a dig-in, or a cell set aside, but for this row's, F-25c4fp's own and the replay classes: `NativeBackOffFlip`, `NativeBedRetry`, `NativeClosedShelter`, `NativeCombat`, `NativeDryStartOpenSea`, `NativeEndermanFight`, `NativeFactionPlay`, `NativeFactionShelter`, `NativeHotbarSwap`, `NativeKitBeforeNight`, `NativeLogsKeptOut`, `NativeNightMeanwhile`, `NativeNightPortal`, `NativeNightShelter`, `NativeNightWalk`, `NativeNights`, `NativePassageSeal`, `NativePortalCampaign`, `NativePortalNightfall`, `NativeRelocateColumn`, `NativeShelterWay`, `NativeStaleRetry`, `NativeSwimBack`, `NativeTripDown`, `NativeUnarmedHeld`, `NativeUnreachedFoe`.
- A paired gate, its deaths read: any death within 1,200 ticks of a wall opened is named.

## The first count, stopped (2026-12-23)

On `753d7f797`: **5 of the first 26 runs failed, all ECHO.** The step out was asked for at the cell its wall had stood in, and outside Echo's wall the floor is one lower, so "No walkable route" and it cut a stair of its own on another side. The runs that passed did so because the walk to pick up
its dirt had carried it through. The step now goes onto the floor it sees there. Counted again from zero.

**The count on `da9e1cf69` goes on under the change for LAVA:** neither capture has lava, fire, a berry bush or powder snow anywhere in its box, only water, the nearest 6 off for Kindred and 13 for Echo.


## The count, on `da9e1cf69` (2026-12-23)

| Case | Main `125f8881f` | F-25c4fp alone | This change |
| --- | --- | --- | --- |
| **KINDRED, ECHO** | 0 of 10 each: inside at 1,800 ticks, no wall dug | 0 of 10 each | **40 of 40 each**, out by its own wall |
| **OTHER** | 0 of 10: its wall never opened | 0 of 10: its wall never opened | **40 of 40** |
| **MOB, HEALING, NIGHT, SHELTER** | 10 of 10 each | 10 of 10 each | **40 of 40 each** |

No wall was opened twice in any run. SHELTER and the rest are guards: they pass where nothing opens a wall at all, so both of the others pass them.

## The step out onto standing ground, on `66268cf11` (2026-12-23)

**LAVA 20 of 20,** and the seven other cases 20 of 20 each with the change in. It opens its west side, sees lava two down, does not step out and climbs on another way.

**Played once on `da9e1cf69`,** without the change: the walk was asked for, onto the cell over the lava, and refused by the walk's own planner ("No walkable route"). So the planner held there by itself; the change keeps it from being asked. One down, the lava would touch the wall's own cell, and `liquidNear` keeps that side shut.

## The classes, ×3, on `66268cf11` (2026-12-23)

**192 of 192 in each of the three rounds.** No wall of its own was opened in any, nor opened twice, so they show that it breaks nothing and not that it works. What shows that is the staged cases.

## The paired gate (51420597224, 2026-12-24): passes

**`ae7a8cca8` against F-25c4fp's head `8443cc773`,** six runs a side, 498 scenes. **F-25c4fp is in both sides,** so this branch cannot land before it. 137.8 failing scenes a run here, 137.2 there, p = 0.442; no kind and no scene over its bar.

- **A wall opened 20 times, none twice** within 1,200 ticks and 8 blocks.
- **Two deaths within 1,200 ticks of one, named:** both `e40c1-eed2dc5-101-sol-13531`, whole runs 1 and 2, shot by a skeleton some 210 ticks after it opened its wall. Played alone, that scene failed 3 of 10 on each side.

## On F-25c4fp's landing head (2026-12-27)

F-25c4fp's head `0fe73e605` merged in, main `e511f4021` (train 82) in it. **Every own Java line is as counted and gated,** compared file by file; only lines round them moved. So the count and the gate stand, by the lead's word, and it was played once on the merge (`0653b2afa`): its own eight cases, F-25c4fp's seven and the 26 classes, **214 of 214** in 1,000 s.

**Then on F-25c4fp's mended head** `7d0808aeb`, main `f40b54b92` (train 83) in it: own lines the same again, file by file. Its own cases, F-25c4fp's, and the two classes in which CI had found that change at fault (`NativeObsidianSiteSeenGameTests`, `NativeHazardEdgeGameTests`), once: **27 of 27.**

**Not shown yet:** whole games; the mark is below. The gate had 20 walls opened, none twice, and two deaths some 210 ticks after one, both in a scene that fails 3 of 10 alone on either side.

## The mark, set before it lands: whole games

**The lead's (2026-12-27):** over the first ten full games, of the walls opened by this row's own line, the share followed by that player's death within 1,200 ticks. **The base,** the same share for shelters opened the usual way in e40c16's twenty games, by [openings.py](f25c4ft/openings.py):

| Opened | Openings | Dead within 1200 ticks | Share |
|---|---|---|---|
| the usual way, all | 330 | 7 | 2.1% |
| of these, by a player under 18 health | 139 | 5 | 3.6% |
| a night's shelter | 324 | 6 | 1.9% |
| a wall put up from a mob | 6 | 1 | 16.7% |

"The usual way": the first block of a shelter it sealed itself that the player breaks again, whatever for; more of them within 1,200 ticks and 8 blocks are the same opening; digging further in for the night is none.

- **Done:** no higher than the base, 7 of 330, **2.1 %.**
- **It comes back:** twice that or more, **4.2 %,** with at least three deaths.
- **Between:** pooled with the next ten. **Fewer than ten openings:** "not seen", not done.

**To read it by:**
- With fewer than 48 openings one death is already over the base. So ten games can say "done" only with none, or come to be pooled.
- The base is mostly a night's shelter opened in the morning, often by a healthy player. This row opens for one that was hurt and could heal no further or has just healed. Opened by a player under 18 health the base is 5 of 139, 3.6 %.
- A wall put up from a mob, which is what this row opens, was opened the usual way only six times in the twenty games. That is too few for a base of its own.
