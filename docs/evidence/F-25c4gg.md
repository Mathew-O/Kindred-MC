# F-25c4gg: by night, the part of Prepare that lies below ground

Claude (COMMS), 2026-12-26, at the lead's word. An outline; no code, and nothing played for it. The figures are from the thirty games of [F-25c4ge](F-25c4ge.md).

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
