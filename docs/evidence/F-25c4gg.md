# F-25c4gg: by night, the part of Prepare that lies below ground

**Closed 2026-12-27: taken out (the lead).** In e40c17 its line came 13 times in six games and no chestplate followed; its mark was "1 or fewer: out". Its code came back out on `claude/f25c4gz-wood-errand-1227`, as a commit of its own, with `NativeKitOrderGameTests`; `PortalRunCampaign.stepToward` stays, for F-25c4gz. What follows is the page as it stood.

Claude (COMMS), 2026-12-26, at the lead's word. Built, on `claude/f25c4gg-kit-order-1226`; **counted, 40 of 40 in all seven cases; its gate: not reached, the rule never acted in it.** The figures are from the thirty games of [F-25c4ge](F-25c4ge.md).

## What there is to win

At "End: Prepare" the thirty games wait 1,472 player minutes for daylight. In **584 of them, 128 waits in 25 games,** the player had made a stone pickaxe or better since its last death, and not yet both the shield and the iron chestplate ([gg.py](F-25c4gg-scripts/gg.py)).

| Those 584 minutes | |
| --- | --- |
| Waiting above Y 60 | 478 |
| between Y 30 and 60 | 106 |
| Iron picked up since its last death: none | 102 |
| 1 to 8 | 453 |
| 9 or more, enough for both | 30 |
| In the three seeds with next to no sheep (31102026, 404, 707) | 190 |

So at most some 195 minutes in ten games. A pickaxe worn out since still counts as had.

**The 567 minutes with no pickaxe at all** ([nopick.py](F-25c4gg-scripts/nopick.py)): in 25 the player had picked up wood for a pickaxe and a table since its death, in 4 for a pickaxe only, in 66 some but too little, and in 473 none. What it had used since is not taken off. **So there is next to nothing to do by night for these:** they need logs, by day.

## What would be too dear, said beforehand

Fights begun, and deaths, for each player hour of work in the Overworld ([below.py](F-25c4gg-scripts/below.py); below is under Y 50):

| | Hours | Fights an hour | Deaths an hour |
| --- | --- | --- | --- |
| Work below, by day | 88.3 | 15.4 | 0.78 |
| **Work below, by night** | 46.0 | **12.2** | **0.61** |
| Work above, by day | 103.6 | 5.7 | 0.63 |
| Work above, by night | 11.3 | 5.7 | 1.06 |
| Shut in or digging in above, by night | 23.0 | 6.7 | 0.70 |

- **Below, the night is no worse than the day:** more fights an hour by night in 12 games, fewer in 18.
- **Against waiting,** which is what it would replace: twice the fights an hour, and no more deaths (28 in 46 hours, 16 in 23). These are not the same players in the same state, so it is a hint and no more.
- **Too dear is therefore:** more deaths than the waiting it replaces. The bar is below.

## Why it waits today

- The portal's goal has this rule. By night with logs next, `PortalRunPlanner.withoutWood` gives "Mine iron ore while the night passes". It asks for a pickaxe that mines iron, and to be below ground already, not in a shelter dug that night.
- Prepare has nothing of the kind. Its next need is logs or an animal, that waits for day, and so does the player.
- 478 of the 584 minutes are above Y 60, in shelters most likely dug that night. So the rule as it stands would not reach them either: it must be allowed on down from the shelter.

## Outline

1. **When:** by night, at Prepare, the next need leads above ground (logs, food, wool), the player holds a stone pickaxe or better, and the kit still wants iron it has not got.
2. **What:** the kit's own next step below, by the chain it has (`kitStep`: mine, smelt, make): down from where it is by its own stair, one wide, the way in above it shut behind it.
3. **What the gate of F-25c6k36 taught:**
   - **Room first.** It sets down its table and furnace, and makes what it can, before it shuts itself in.
   - **What is under way and gains goes on.** A cast, a smelt or a mine with its way open is not stopped for the night. This rule only fills a wait: it acts where the player would otherwise stand and wait for day, and nowhere else.
4. **Who does not:** under 10 health, or with no food in the bag and too hungry to heal: it stays shut in as now. 85 of the 584 minutes are known to be under 10; for 426 a first count found no health within 6,000 ticks; the mark below has it.
5. **The way back:** by day it goes on with what it needed above, up its own stair.
6. **With a bed in the pack or a teammate asleep** the bed comes first, as now: the night ends for all.
7. **Its line** when it goes down instead of waiting, once a night, and what it had by dawn.

## Cases proposed (STAGED)

| Case | Main, expected | With it |
| --- | --- | --- |
| Night, Prepare, dug in, a stone pickaxe, logs next, iron it knows twelve below | waits | iron in the pack before dawn, its way in shut |
| The same with a table and furnace in the pack and raw iron | waits | a shield or chestplate's iron smelted by dawn |
| The same at 8 health | waits | waits (guard) |
| The same with no pickaxe | waits | waits (guard) |
| The same with a bed | sleeps | sleeps (guard) |
| By day, the same need | goes for logs | goes for logs (guard) |

Bars as usual: red on main in 7 of 10, 40 of 40 with it, the neighbours 20 of 20, one paired gate. **And for "too dear":** in the gate, of the scenes where its line is spoken, no more deaths than main's in the same scenes beyond chance (p 0.05, one side).

## The mark: health and known iron

The lead's mark, set before the count: at least 180 of the 584 minutes with health at 10 or more **and** iron known within reach, or raw iron in the bag. **Met: 253** ([known_strict.py](F-25c4gg-scripts/known_strict.py)).

| | Minutes |
| --- | --- |
| Health at 10 or more | 407 |
| under 10, or under 12 and no nearer known | 163 |
| not known | 14 |
| Raw iron in the bag | 206 |
| else iron ore known within 32 blocks | 78 |
| within 64 | 114 |
| farther | 186 |
| **Both: health, and raw iron or ore within 64** | **253** |
| the same, ore within 32 only | 176 |

- Health is by the last line that gives it, or by the food floor's own word ("hurt" is under 12). The first count found none for 426 minutes; it did not read that word.
- Ore is known from the log's naming it, until it is forgotten or mined. Ore whose last walk was refused is left out; counted in, the two sums are 269 and 197.
- "Within reach" as 64 blocks is my reading. By 32 blocks and nothing refused it is 176, just under the mark.
- Raw iron is what was picked up since the last death and not loaded into a furnace since.

## The look on main: the outline's reason was wrong

On main `567aef3e7`, one play each, 6,000 ticks, by [this fixture](F-25c4gg-scripts/NativeNightBelowGameTests.java.txt). STAGED: back from a death, its lit portal nine off, two stone pickaxes, twelve beef, stone and torches, no wood; night from 13,800 on. The iron is in the end wall of a cave with its mouth 14 or 4 blocks off, and known.

| Case | Iron | Then | Waited for day |
| --- | --- | --- | --- |
| Night, the cave 14 off | raw iron at 557 | nothing more | 4,958 ticks |
| Night, the cave 4 off | raw iron at 546 | nothing more | 2,047 |
| Night, nine raw iron, coal, a table and a furnace in the pack | an ingot at 609, two in all | nothing more | 5,258 |
| Day, the cave 14 off | raw iron at 255 | nothing more; toward coal | 0 |

**Main does go for the iron by night,** from the shelter it dug: "Why it waits today" above is wrong in saying Prepare has nothing of the kind. **What stops it is the order of the kit.** The shield comes first. It takes one iron, and then planks, so logs, so day. The chestplate, eight iron and no wood at all, comes after it and is not begun while the shield waits.

A first staging had the ore buried whole, which no player could have seen; by day it was not reached either. It is not counted.

**How much of the 584 minutes that is** ([plate.py](F-25c4gg-scripts/plate.py), [order2.py](F-25c4gg-scripts/order2.py)): in 547 the chestplate was not made.

| | Minutes | with health 10 or more, and raw iron or ore within 64 |
| --- | --- | --- |
| Chestplate still wanted | 195 | 111 |
| given up by its own clock | 352 | 134 |

The games are from before F-25c6k7c, which starts that clock only once the shield is there. It is on main now, so more of the second line should move to the first. How much is not known.

## The outline, made smaller

**By night, when the kit's first item needs something above ground, the kit's next item has the turn,** if its own next step lies below or where the player stands. By day the order is as now.

- One rule where Prepare's makings are chosen (`StrongholdLeg.prepareMakings`). No new digging, no new shelter rule: the walk to the iron, the closing and the coming back are main's.
- Points 3 to 6 of the first outline stand as they are met already: the table and furnace go down where it stands; nothing under way is stopped; hurt, hungry and with a bed it does as now.
- Its line once a night: the item passed over, and why.

Cases: the first and third above, red on main by "no chestplate by dawn with the iron for it known or held"; by day, with the shield made, and at 8 health as on main.

## Built, by the lead's two terms

Code `634f08555` on main `567aef3e7`. Nothing below is a count.

- **When:** by night, at 10 health or more, the next step of the kit's shield, or of the iron sword Prepare asks for before it, waits for day; the chestplate is still wanted; and its own next step does not wait. A step waits for day if it is logs near the surface, or if the night's own hold would turn it into a wait: a walk out under the sky, or a break of tonight's seal.
- **The shield's one iron stays by:** the chestplate is made only with nine in all, or the ninth is mined for. By day the shield comes first, as before.
- **The iron sword's two are not kept.** With them the nine in the third case would never make a chestplate, and the player has a stone sword.
- **It stays passed over that night while it lacks the same thing.** This is wider than "keeps its turn if it has any step it can do now". Without it, a search for coal waited near the way out and went on again farther in: the player walked between its iron and the way out, and had 6 of 9 iron by dawn.
- **The shield's 36,000 tick clock stands** while it is passed over (F-25c6k7c); a unit test holds that. Helmet, boots, spare pickaxe and stone sword are as before.
- **Its line** once a night: what is passed over, what that lacked, and the chestplate's step.

**Changed in the fixture before any count:** the vein in the cave is two deep, eighteen ore for nine. With nine ore for nine iron, one play ended at eight with one left in the wall. The first case now also asks that the shield's iron is left, in the pack or the furnace.

First plays, one each, base with the fixture only:

| Case | Main | With it |
| --- | --- | --- |
| Everything in the pack: a chestplate within 5,000 ticks, an iron left | red: two iron out, 4,256 ticks waited | made at 2,173 |
| The cave 14 off: nine iron by dawn | red: one iron, 8,326 ticks waited | nine at 1,983 |
| By day | shield first | the same |
| At 8 health | stays in | stays in |
| With a bed | asleep at 392 | asleep at 389 |
| Eight iron in all | no chestplate; two of the eight made into ingots | no chestplate, all eight kept |

- **"Its way in shut" is not asked for in the cave case.** The walk from its shelter to the cave goes over the ground on main too: 388 ticks under the sky there, 432 with it. The cave's mouth stays open on both sides.
- **What it may cost:** short of iron it digs for more through the night. In one early play that wore out both stone pickaxes.
- **Neighbours, once each: 63 of 63,** in twenty classes (trip kit, furnaces, weapon, shelters, beds, night walks, Prepare's makings).
- Merged by git with train 76's head (`088d5b164`, F-25c6p8's gold in it) without a conflict; not yet played on it.

**Bars for the count,** from zero on a head with train 76 in it: main red in at least 7 of 10 in the first two cases; 40 of 40 with it in all six; neighbours 20 of 20; one paired gate, with "too dear" as above.

## The lead's review: yes to both, and two changes before the count

At `9cea398e5`:

- **Passed over, the first item's own task is not made.** Only the planner's step is asked, to see that it lacks the same. So no climb for logs is held beside the digging for iron, and the night's hold keeps its single answer as on main. If the chestplate's step waits for day too, it is not asked again for 200 ticks.
- **The clock:** a death clears what was passed over before it, and one gap between two passes counts for at most 1,200 ticks. A unit case for each.
- **The iron sword's two are not kept, agreed:** `toward` never fetches iron for a sword, so the worst is a stone sword in place of an iron one.
- One play of the six cases: all pass; the chestplate at 2,178, nine iron from the cave at 2,711.

**To be read in the gate as well, a side:** how often Prepare ends with no iron sword, and pickaxes worn out. One more pickaxe a play lost with the rule, or worse, goes to the lead before any PR.

## The first count stopped, and the rule it added

The first count from zero, on `31722cb65` (main `4e1099641`, train 76 in it), **failed its first cave play with the rule:** one iron by dawn, its line said, 7,728 ticks waited.

- **Why:** with one iron in its bag the shield lacks coal, and none is known. The search for it was a step it could do, so it kept its turn, and it led the player up out of the cave into a closed pocket of its own, above the iron. Only there did it wait for day. No walk led back down, and the branch mine from there was held for the night as well.
- **Added:** by night, with the shield short of coal, none known, and iron known, the chestplate has the turn at once. It wants the same coal after its iron, so the search is put off, not lost.
- **A look, not a count,** the cave alone, eight plays each: without it 7 of 8, nine iron at 1,109 to 2,456 ticks; with it 8 of 8, at 817 to 904.
- **Added at the lead's review:** when the chestplate lacks the same thing as the first item, nothing is passed over, and the search is the shield's as on main. A guard for it, NOCOAL: night, nine raw iron in the bag, no coal known. It must search for coal, and the line must not be said.
- When the chestplate has no step by night either, that is said once a night for each reason.

## The count

From zero on `7670d9841`, main `4e1099641`; main's side with the fixture only. STAGED.

| Case | Main, 10 | With the rule, 40 |
| --- | --- | --- |
| Everything in the pack | **0 of 10,** 4,252 to 4,273 ticks waited | **40 of 40,** the chestplate at 2,165 to 2,179, the shield's iron left |
| The cave 14 off | **0 of 10,** one iron each | **40 of 40,** nine iron at 817 to 908 |
| By day | 10 of 10 | 40 of 40 |
| At 8 health | 10 of 10 | 40 of 40 |
| With a bed | 10 of 10 | 40 of 40 |
| Eight iron in all | 10 of 10, two of them smelted | 40 of 40, all eight kept |
| No coal known | 10 of 10 | 40 of 40 |

**In the cave case it is under the sky at night no longer than main:** 84 to 175 ticks after it first had a roof, against 148 to 1,189.

**The classes, three times each, 21 of them: 206 of 207.** The one red is `NativePrepareSpareGameTests`, "with nothing to make it from it gives the spare up and goes through", once in its second round.

- In that play the player gave up its spare as it should, then walked for a lit portal ten blocks off, outside its plot, and not for its own. No route led there.
- The rule is not in it: its line is not said, and the item is a spare pickaxe, which the rule does not touch.
- Repeated: the class alone 9 of 9 on main and 7 of 7 with the rule (two more runs died of a full disk before any test, and are not counted); the whole group of seven classes twice a side, 64 of 64 on both. So main has not shown this red in 11 plays, and the branch 1 time in 12. Whose portal it was is not known.

## The gate: not reached

Run 52027784346, `7670d9841` against main `4e1099641`, six runs a side, 498 scenes. Its verdict is a pass, and for this rule that is no answer.

| | With the rule | Main |
| --- | --- | --- |
| Failing scenes a run | 115.5 | 112.0 (p 0.159, stops at 0.03) |
| Kinds of death over a threshold | none | |
| Scenes alone, 10 a side, over a threshold | none of six | |
| To read: factions-e40a16seeds-b7b4bec-101-kindred-87219 | 8 of 10 fail | 4 of 10 (p 0.085) |

- **None of the rule's lines was printed in the six runs.** The kit is wanted only after a death in that same run, and by night, with iron to work on; no scene plays that. So the pass says that the code at rest breaks nothing, and the scene to read is not the rule's doing.
- **"Too dear" can't be judged here,** nor pickaxes worn out, nor iron swords missing: they were to be read where the line is spoken, and it was spoken nowhere. They are open till whole games.

## Its marks, in the ten whole games that first have it in

Set by the lead on 2026-12-27, before any of them is played.

1. **Too dear:** of the player nights with its line, more dead before tick 3,000 of the next day than the base below, p 0.05, one side. Then the rule comes out. With fewer than 20 such nights: twenty games first.
2. **Pickaxes:** more than a quarter of those nights end at dawn with none that mines iron: to the lead, with the cause.
3. **What it is for,** F-25c6k7c's mark: five chestplates or more made at Prepare after a death, done; one or none, out; between, twenty games.
4. **Iron swords missing at the crossing:** counted and told, no bar.

**The base: 4 dead of 80 nights, 5.0 %** ([base.py](F-25c4gg-scripts/base.py), each night in [base.csv](F-25c4gg-scripts/base.csv)). From the 128 waits of the read above, main-t72c, main-t73 and main-t74:

| | Nights | Dead by tick 3,000 of the next day |
| --- | --- | --- |
| **Health 10 or more** | **80** | **4 (5.0 %)** |
| of them with raw iron in the bag, or ore known within 64 | 55 | 3 (5.5 %) |
| of them not slept through by anyone | 63 | 4 (6.3 %) |
| main-t72c, main-t73, main-t74 | 31, 21, 28 | 2, 2, 0 |

- A player's waits of one night are one night. 3 of the 128 waits were by day, 34 of the others under 10 health or not known to be above; 5 nights were cut off by the game's end and are left out.
- Counted from the first such wait of the night; any death counts, wherever it was.

| Nights with the line | 20 | 30 | 40 | 60 |
| --- | --- | --- | --- | --- |
| Too dear from this many deaths | 4 | 5 | 5 | 7 |

**The base is thin:** four deaths. The true share could be from about 1 to 12 %, and the test takes 5.0 % as if it were known. All four are seed 404's.
