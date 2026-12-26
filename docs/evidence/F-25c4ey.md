# F-25c4ey — hurt with nothing to eat, a player walks out to look for animals and dies

Date: 2026-12-23
Agent / branch: Claude CENSUS 2 (`claude/f25c4ey-herds-1223`), at the lead's word; from [e40c14's deaths](eval/e40c14-7e487ea/visits-and-deaths.md)
Build read: e40c14, `7e487ead`; beside it e40c13, `2fc0e752`. Ten seeds each.
Build of the change: code head `a617bd5bb`. Its first counted head was `c00b7a8a2`, on [F-25c6k7b](F-25c6k7b.md)'s branch.

Status: in review. The change and its count come first; the read it came from follows.

## The change

- **It remembers where it saw animals.** Once a second, above ground in the Overworld, the animals it could eat that it sees go into its atlas as a place, never as the animal. They are kept with the atlas's save, so a restart keeps them (`Herds`).
- **Hurt and out of food, with none in sight and no fishing to be had, it goes back to the nearest such place within 256 blocks** before it looks anywhere (`PortalRunCampaign.toHerd`). With no place known it does as before.
- **None there now:** seen from within 16 blocks, at three looks a second apart, the place is struck off, and it looks elsewhere.
- **A place it cannot get to** is left for 2,400 ticks: three walks refused, no way to make, or no four blocks gained in 600 ticks (`HerdWalk`). The next place it knows is tried first; the only one may be tried again once the player is 32 blocks from where it gave up.
- **A walk broken off,** for a fight say, starts its count afresh from where the player then stands. Broken off six times with no four blocks gained on the nearest it ever was, the place is left as well.
- **In the air it waits to land** before it asks for a made way. No way is planned in mid-jump, and that must not be taken for none.
- **Land it may not work is left out,** by the chunk's claim, with no block read there. **A fence on unclaimed land isn't recognised:** animals someone has penned there count like any others.
- **The errand begins under 12 health,** where it was 10. This is a second change, apart from the memory. **From 10 to 12 it begins only with somewhere to go:** an animal in sight or seen in the last minute, water by it and a rod, or a place it saw animals at. With none it goes on with its work,
  and below ground it climbs only for such a place. Under 10 it is as on main. See [the narrower limit](#the-narrower-limit).

**Why 256.** 84 of e40c14's 91 errands set out within 200 blocks of a place the player had met an animal; 256 takes those in with a little over. It is the most it will walk, not a distance shown to be safe.

## The cases

`NativeHerdMemoryGameTests`, STAGED: two still cows in a walled paddock about 59 blocks off, out of sight. The player has seen them once; then it is put in the far corner with 6 health and food 10, and no food.
Criteria committed at `5007df3b`, before any run. Bars: the base fails (a) and (e) at least 7 of 10; the change passes each case at least 19 of 20.

| Case | Base (`623f1bb7`) | Change (`c00b7a8a2`) |
| --- | --- | --- |
| (a) Herder: it goes back and eats | **fails 10 of 10** | **20 of 20**, eaten at 268 to 273 ticks |
| (b) Mistaken: the cows are gone; struck off, and it looks elsewhere | fails 10 of 10 | **20 of 20**, struck off at 183 to 201 |
| (c) Returner: a restart between | fails 10 of 10 | **20 of 20**, 268 to 273 |
| (d) Stranger, guard: it never met them, and looks as before | passes 10 of 10 | **20 of 20** |
| (e) Eleven: at 11 health | **fails 10 of 10** | **20 of 20**, 266 to 274 |
| (f) Shutout: a place it cannot get to | fails 10 of 10 | **20 of 20**, left at 188 to 195 |
| (g) Stepper: the herd up a ledge three high, steps of its own to make | **fails 9 of 10** | **20 of 20**, 424 to 464 |

The base passed (g) once, by looking about at random: it ate at 1,034 of 1,200 ticks.

- **Changed before any count:** the player's goal is stopped before it is moved to the far corner, since in one trial a walk begun beside the cows went on after the move, and case (f) was added (`a63328830`). Case (g)'s criteria are at `35272e32`, before any run of it; its paddock's gap
  was then put on the far side, since through the near one the player saw the cows from below and an older rule took it up to them. No criterion changed.
- **Counted twice.** The first count, of (a) to (f) on `f7e89b99f`, was 20 of 20 on each. The lead then found two holes in that head: a walk drawn back each time never ended, and the first step up of a made way left the place for good. Case (g) shows the second: that head failed it in 2 of 3
  uncounted runs. Both were mended and all seven counted from zero. Before that, a first read of `d2fc9ad8e` had found four other faults, mended in `f7e89b99f`.
- **What the cases do not show:** flat ground, no mobs, animals that stand still.

**Going back may not work as often as the numbers below suggest.** The player has often eaten the animal it met, and it may simply have been near good land. The next batch says.

## The narrower limit

**What was wrong.** The head before, `7288e82a6`, let the errand begin anywhere under 12. Its gate, read by hand after three runs a side, had one scene of the change's own doing: `e40a20-79a9aad-707-echo-80020`, stuck 3 of 3 on the branch and 0 of 3 on main. At 10.6 health with no animals about,
the player left its iron and looked for 3,600 ticks. A look for animals has no end when it finds none. It was one scene and no trend: where the raised limit acted, 25 scenes, 13 runs failed on either side; and deaths within 200 ticks of an errand's start were 17, 13 and 16 on the branch,
16, 19 and 19 on main. That gate, 51289911687, was cancelled, since its code won't land.

**The mend** (`a617bd5bb`, the case and its criterion first in `27cff7542`). Case (h), Nowhere, STAGED: 11 health, food 5, no place known, a trunk of three logs 12 off. A log is in the bag within 312 ticks, with no step of the errand before it.

| | The rule before (`7288e82a6`'s), ten | The narrower limit, forty |
| --- | --- | --- |
| (h) Nowhere | **0**, no log in 1,200 ticks | **40**, at 120 to 203 |
| (e) Eleven | 10 | **40**, at 267 to 273 |
| The scene 80020, alone, ten a side | main: 9 | 10 |

- The other six cases were played in the same forty runs and passed every one. Their earlier counts stand by the lead's ruling: each sets its player to 6 health and nothing heals it, so the changed part of the rule isn't reached.
- **Its line:** the errand's start is said in new words only when it began at 10 or over, or goes back to a place. Else it is main's line word for word, so a read of this change's own lines finds its acts alone.

**Does the errand under 10 want an end too?** Not on these figures. Of e40c14's 157 stuck spells 4 were in a look for animals and 1 in a climb for food, 3%; of e40c13's 103, 2.

## Tests

- **Unit:** companion-core's `HerdsTest` and `HerdWalkTest`, and companion-server-adapter 209 tests, 0 failures, at `c00b7a8a2`.
- **Related classes ×3** at `f7e89b99f`, and once more at `c00b7a8a2`: 28 classes, 179 of 179 cases each time (the atlas, hunting, herds, food, fishing, climbs, relocating, the portal campaign, nights, shelters, territory, factions, the hungry crossing, the furnace).
- **Related classes ×3 on the narrower limit** (`6cd939f88`, code `a617bd5bb`): 187 of 187 cases each time, the class of this row's own cases among them. With main merged in after that (train 70 and #947), 13 of 13 of its own, the hunt's drop and the hungry crossing once.
- **After main was merged in** (train 66, `3e5bfac10`): main had the same `inTheAir` check, so this branch's own copy was dropped; nothing else of its Java changed. The seven cases once more: 7 of 7.
- **The corpus gate: passed,** 51412665425 on `416bda7a1`. All scenes: 133.7 failing a run on the branch, 133.3 on main, p 0.500; no death kind near its line. Of the 13 scenes run alone, ten a side, the most uneven was `e40c14-7e487ea-606-kindred-84922`, 9 and 5 (p 0.07): no line of this change in any of its 26 plays.
  51259423201 was cancelled unread when the head changed; 51289911687 was read by hand and cancelled, as above.

## The rule as it is

`PortalRunCampaign`: in the Overworld, by day, under 10 health, with nothing edible in the bag and the food bar under 18, a player does this before anything else but a fight or a hole-up. It climbs to the surface if it is below,
hunts an animal in sight, else fishes, else explores for animals. There is no limit on how far or how long, and nothing in it asks what it wears, how hurt it is, or whether it knows of an animal. At night it does not start.

MODES has why the bag is empty (F-25c4ej), which comes before this. This is what to do once it is.

## How many, and how they end

An errand is a run of "hurt and out of food" goals, a pause of up to 1,200 ticks let stand; those of 20 ticks or less, or within 60 ticks of a death, left out. "Died" is a death within it or in the 1,200 ticks after. So the 23 here are
not quite the 21 on the deaths' page, which goes by the last errand before each death.

| | e40c13 | e40c14 |
| --- | --- | --- |
| Errands | 70 | 91 |
| **Died** | 12 (17%) | **23 (25%)** |
| Ate | 22 | 31 |
| Went on to something else, unfed | 21 | 23 |
| Dusk came | 9 | 10 |
| The run ended | 6 | 4 |
| Median length, ticks | 4,559 | 4,938 |

## What told them apart, e40c14

| | Errands | Died | Ate |
| --- | --- | --- | --- |
| **It came on an animal** | 26 | **2** | **22** |
| **It never did** | 65 | **21** | 9 |
| No armour | 45 | 16 | 15 |
| Armour | 44 | 7 | 16 |
| Set out at dawn | 43 | 12 | 17 |
| Set out by day | 33 | 7 | 9 |
| Set out in the afternoon | 15 | 4 | 5 |
| Below Y 50 | 45 | 11 | 10 |
| At Y 50 or up | 46 | 12 | 21 |

- **Coming on an animal is what feeds it, and none knew of one when it set out.** An earlier version of this page said "an animal known is the whole difference"; that was wrong. All 26 found theirs on the way,
  253 ticks at the soonest, the median 3,355. On e40c13, 2 of the 17 had one within 100 ticks. So these rows say what finding one is worth, not what knowing of one beforehand would be.
- **Armour halves it.** e40c13: 10 of 44 without, 2 of 26 with.
- **The hour does not matter much.** The rule starts none at night. 22 of the 23 died by day.

## The 23 who died

- **By:** skeletons 6, creepers 4, zombies 3 (and a zombie villager), falls 4, spiders 2, an enderman, a witch, a wall. A stone sword was the last weapon in hand for 19.
- **When:** from 108 to 12,279 ticks after setting out, the median 3,407. **How far:** 8 to 308 blocks, the median 73.
- **Since the death before:** 1,675 ticks at the shortest, the median about 43,000. Two were first lives. Most had been alive half an hour or more and had tools to lose, but 16 had no armour.
- **Health at the death's own replay** is no guide to the start, and no line gives health as an errand begins. That is not known.

## What else was there at that moment

| | Of the 21 with a replay | |
| --- | --- | --- |
| Blocks enough to wall itself in (12 or more) | **20** | |
| The makings of a fishing rod | 6 | one errand of the 91 fished |
| Bread's three wheat | 0 | |
| A spider eye | 3 | not edible as the rule counts it |

- **A teammate with food was never there.** In none of the 23 was a teammate within 48 blocks with a point of food in the bag, going by each one's last bag line. In the 91 it was so once.
- **Food in a furnace** was not counted.

## What a person would do

At food under 18 nothing heals, so waiting alone does not help either: walled in with an empty bag it is safe and stays hurt. A person would go for an animal they know of, by the shortest way, and come back; with none known they would first
fish or make bread, and only then look, near home, giving every mob a wide berth. Dying to be healed is not a way: the lead's rule.

## How far is enough

The lead's question, for a limit on distance and time. **The numbers are against a short limit near home:** that is where a player finds least for its time.

e40c14, the time before an animal is found, by how far the player is from where it set out (e40c13 in brackets):

| Blocks from the start | Hours | Animals found | Died, none found | Found an hour | Died an hour |
| --- | --- | --- | --- | --- | --- |
| 0 to 31 | 2.64 (2.56) | 4 (3) | 9 (5) | 1.5 (1.2) | 3.4 (2.0) |
| 32 to 63 | 1.45 (1.14) | 7 (2) | 4 (3) | 4.8 (1.8) | 2.8 (2.6) |
| 64 to 95 | 0.72 (0.56) | 5 (2) | 4 (1) | 6.9 (3.6) | 5.6 (1.8) |
| 96 to 127 | 0.56 (0.46) | 1 (3) | 2 (0) | 1.8 (6.5) | 3.6 (0) |
| 128 to 191 | 0.58 (0.32) | 6 (5) | 1 (0) | 10.3 (15.6) | 1.7 (0) |
| 192 and more | 0.49 (0.33) | 3 (2) | 1 (1) | 6.1 (6.1) | 2.0 (3.0) |

- **The first animal** was 7 to 214 blocks off, the median 76. A limit of 64 blocks would have kept 11 of the 26, one of 128 blocks 17.
- **The chance of dying does not climb with time:** 5.9 an hour in the first 600 ticks, then between 2 and 4.5 to the end. Nor does the chance of finding one fall off before about 9,000 ticks.
- **"Near the start" is also where the climb is,** so the first row is partly time under ground, where there is nothing to find.
- **The 9 who ate with no animal** did not find one: five ate rotten flesh they came by, one a carrot, one an apple, one was given or picked up meat, one ate something already in hand. They say nothing on distance.

**Under ground is a cause of its own.** Of the 23, 9 died still under ground on "Climb toward the surface for food", at Y -19 to 49. The climb takes about half of all the time (3.9 of 7.6 hours).

## Why did nobody know of an animal? It had met them, and forgets in a minute

The lead's question. A player remembers an animal it saw for 1,200 ticks (`GAME_MEMORY`), and its atlas keeps no animals at all: its kinds are ores, lava, water, trees, villages, fortresses and strongholds.

| Of the errands | e40c14, 91 | e40c13, 70 |
| --- | --- | --- |
| **It had walked up to an animal before, within 200 blocks of where it set out** | **84** | 59 |
| ... within 100 | 74 | 48 |
| The nearest such place, median | 31 blocks | 56 |
| The last such meeting, median, ticks before | 50,639 | 68,332 |
| Of those who died | **23 of 23** | 8 of 12 |
| A meeting within 200 that gave it no meat, so the animal may still live | 67 | not counted |

**Looking near such a place pays.** Time looking above ground until an animal is found, by how far the player is from the nearest place it had met one more than a minute before (both batches together):

| Blocks to the nearest old meeting | Hours looking, above ground | Found | An hour |
| --- | --- | --- | --- |
| Under 64 | 2.53 | 31 | **12.3** |
| 64 to 143 | 1.29 | 5 | **3.9** |
| 144 and more | 0.16 | 5 | too little time to say |

- 22 of e40c14's 26 finds were within 67 blocks of an old meeting. The players were not going there on purpose.
- **What this does not show:** that going back would find one as often. A player may be near old meetings because the land there is good for animals, and it has often eaten the one it met. A meeting here is an "Approach" or "Hunt" goal, so animals
  merely seen in passing are not counted, and the true number is higher.

## The nine who died climbing out

| | What happened | Its own stair, or a cave |
| --- | --- | --- |
| 404 Kindred 147829 | walked back the way it came, a zombie at the top; 836 ticks | cave |
| 707 Echo 168106 | a cave spider and a creeper on it as it set out; 108 ticks | cave |
| 8675309 Kindred 243100 | a spider on it from the fight before; fell backing off; 188 ticks | cave |
| 8675309 Sol 149934 | no weapon, two zombies, walked back and forth; 584 ticks | cave |
| 707 Sol 229341 | a zombie villager, while it had gone back to digging gravel; 1,708 ticks | cave |
| 31102026 Sol 266874 | a skeleton on its stair at 33, 27 below the way in; 3,407 ticks | its own stair, 37 steps |
| 404 Kindred 270960 | a creeper beside it, one step up; 12,013 ticks | its own stair, 31 steps by hand and pick |
| 707 Sol 98491 | a spider, just after it broke through a block; 2,498 ticks | its own stair, 33 steps |
| 707 Kindred 32232 | smothered by gravel it was digging; no mob | neither |

- **Walling in the way behind it would touch 3 at most, and perhaps 1.** Only 31102026 Sol's skeleton looks to have come up from below: the fight took it two down. The creeper and the spider seem to have been beside or above. The log does not say for certain.
- **Five were in a cave with a mob already on them.** They were hurt by it, and the errand began in the middle of that. That is the fight and the hole-up's ground (F-25c4dh, F-25c4ee), not the climb's.

## Fishing

| Of the 91 | | Of the 23 who died |
| --- | --- | --- |
| Surface water within 64 blocks across, read from the finished world | 79 | 21 |
| ... within 32; within 12, as far as `fish` looks | 64; 41 | 16; 9 |
| Two string picked up in that life, or a rod made | 22 | 5 |
| **Water within 64 and the string** | **13** | **4** |

**Water is nearly always there; the string is not.** Whether the player had seen the water is not known: the world was read after the run. String counts what was picked up less what a bow took, so it is a little high.

## A teammate with food, anywhere in the Overworld

In **14 of the 91** some teammate in the Overworld had 4 points or more in the bag by its last line, at 4 to 277 blocks, most of them past 80. In **2 of the 23** who died. So a call for food would have an answer about one time in seven
today. MODES's work on the bags would raise that.

## The new line

`<player> sets out hurt and out of food at ...: health, food, armour, sword tier; an animal in sight, seen lately; water; a rod; its first step (F-25c4ey)`, once an errand, log only, in #902. It closes the gaps above: health at the start, and whether water was
known. Food in a furnace is still not in it.

## Remaining

1. **The next ten-seed batch with this in it.** Of the errands, how many go back to a place, find an animal there, eat, and die, against 91, 31 ate and 23 died on e40c14. Those that begin at 10 to 12 health are counted apart, since they are new.
2. **Break off and wall in when a mob is seen on the way** (the lead's point 3), on its own.
3. **Fishing** (the lead's point 4), on its own: string kept for a rod, the rod made as soon as it can be, and water it knows of within 64 blocks.
4. The memory for any other search for food above ground: MODES's F-25c4ej may ask `toHerd` too.

Scripts: `eval/e40c14-7e487ea/visits-and-deaths/ey.py` and `eystat.py`.
