# e40c22: the three steps that lost the most time

2027-01-02 · Simulation · read only, nothing run or changed
Run 52355177573, ten three-player games, 288,000 ticks each, goal the dragon.

**Measures.** *Stuck* is the official figure: each counted spell is the 3,600 ticks before it, and time latched after a spell. Each of those ticks is given to the step the player's goal line named then. *Instant repeats* is [instant_repeats.py](../../../tools/eval/README.md), in game time.

**Instant repeats: 0 of 432,000 player-seconds**, in all ten. So all three are by the stuck figure. Its 739.8 minutes are all accounted for.

| | The step | Minutes | Share | Where |
| --- | --- | --- | --- | --- |
| 1 | At the portal: "Look for food before going through" | **144.0** | 19% | 7 of 10 games; most by 20261030 Kindred 17.7, 505 Kindred 17.4, 606 Kindred 12.9 |
| 2 | Preparing: "waiting for a feasible step" | **143.6** | 19% | 4 games, but 138.6 of it is **Echo in 20261030** |
| 3 | In the Nether: "waiting for a feasible step" | **42.8** | 6% | **Echo in 202**, and 32.2 more there under "climb away from here: step aside" |

Together 330 of 740 minutes, 45%. The next is 25.6, waiting for daylight in a sealed shelter.

## What the console says of each

1. **Nothing to eat, and waiting.** The crossing is held for want of food, and the step given is a one-second wait, again and again. In the two games read closely the player was mostly below ground or it was night, and it dug its way up in between. This is the only one of the three spread over many games.
2. **One player, one spot, from tick 120,526 to the end**, 58% of the game. Echo stands at -121, 20, 43, hurt and with nothing to eat. It wants a shield and a chestplate; the one way offered to iron is refused, "no walkable route", 139 times.
3. **One player, one spot, high in the Nether.** Echo is at -11, 123, -148 with no pickaxe, 160 blocks from its portal, and every route toward it is given up as gaining nothing. Gold isn't offered without a pickaxe. Its "step aside" is done 4,640 times.

**Echo's "step aside" is a slow repeat that the instant measure misses.** For about 1,500 seconds it ended twice or more a second of game time, a quarter of the rate that counts. Nothing is lost by that here, as the stuck figure has the time. The rate wasn't changed to catch it.

## What refused each, and could that have changed while it waited?

Asked by Engineering for World & Social's design of one rule: a refused step isn't asked again until what refused it changes.

| The step | What refused it | Could it change by itself? |
| --- | --- | --- |
| 1. Look for food, at the portal | Of the 131 minutes inside counted spells, the last reason told was **night** for 110, **hurt** for 18, below ground for 3 | **Yes.** Morning comes, and it heals if it can eat |
| 2. Echo, 20261030 | It stands in a hole at Y 20. Every route out is refused, its own way back too (given up after two tries), and no wall beside it can be broken from where it stands, with two pickaxes in hand. Nothing else is on offer: hunt, look for food, and both crafts give no task | **No.** It is the ground. Only a dig of another kind, or help, changes it |
| 3. Echo, 202 | The block over its head at Y 125 is "one it may not dig", so it steps aside, and the next one is the same: two cells by turns, 2,313 and 2,312 times. At that height it is most likely the Nether's bedrock roof; the line doesn't name it. No route, no pickaxe | **No.** But it had a way out of its own, below |
| Eight-player games: the walk to fallen food | Nothing refuses it: it ends where the player already stands, the food most likely in its pack | **It had changed already**, and wasn't looked at |
| Eight-player games: Echo's pillar | Another faction's land, or a safe zone | Only if the land changes hands |
| Eight-player games: Sol's walk off its site | No walkable route to one place | Not traced |

**For the rule: it fits the eight-player faults and would give little time back here.** In 2 and 3 the player had nothing else on offer, so asking less often leaves it standing just the same. What they lacked is a way out. In 1 the wait is for morning, and the rule would only ask again at the right time. In the eight-player games the repeat itself held the player for up to 65 minutes, and there a rule that looks at what changed would have let go.

## What is already built for the first two

Checked against the pages in [#1314](https://github.com/Mathew-O/Kindred-MC/pull/1314), by tick and place, at Engineering's word. **Both only aim at these minutes until a batch shows it.**

| Row | Repair | Aims at | Why not more |
| --- | --- | --- | --- |
| 1 | The night climb, F-25c4ea5 | **about 78 of 144 minutes**, in 6 of the 7 games | It acts only by night, and only more than 8 blocks under the open sky. 78.1 minutes were by night below Y 50. 43.9 by night were at Y 55 to 116, near the surface or on it: mostly out of its reach. 17.9 were told as hurt, 4.0 as below ground by day |
| 2 | The vine, F-25c4ig | **138.6 of 143.6** | The same player, spot and ticks as its page: Echo at -121, 20, 43, from about 120,300 to the end. The rest is two other players |

**Together about 217 of the 740 minutes.** Y 50 stands in for "more than 8 under the sky", which the console doesn't say. Of the hurt minutes 14.9 were deep as well; whether it was night then isn't told.

## Echo in 202, under the Nether's roof

Filed as F-25c4im for Intelligence. Ticks are the console's. Stuck time there: 75 minutes, to the game's end.

**It has happened before.** [e40c21's notes](e40c21/notes.md) tell of two players taken up to the roof the same way, by the same step, 316 minutes. So **about 391 minutes in the last twenty games,** by one fault, and no row was open for it. F-25c4hg built the pillar; its last check asks whether the next block overhead can be dug, not where the climb ends.

**How it got there**
- It crossed at 155,372 with two stone pickaxes, **one with 5 uses left and one with 131**. It had dropped its habit of a spare pickaxe at 151,926, by its own lesson: "three days without a broken last pickaxe".
- At 156,230 it set its crafting table down at Y 40 to make a gold ingot. No line says it ever took the table along again, and it isn't in its bag later.
- By 161,844 it had no pickaxe. It was then about 108 blocks from its portal. From 166,000 to 192,000 it went back and forth about Y 40, six spells.
- At 192,619 the watchdog's "climb away from here" began at -11, 38, -148. It cleared the block over its head by hand and set one of its own under its feet, **at every height from Y 40 to 124**. At 201,232 it met a block it may not dig, at Y 125.

**What it held,** from the run's own kept moment `Echo-206740`, at the roof: **full health, full food,** six cooked mutton, **15 sticks, 144 cobbled deepslate,** 87 netherrack, an iron sword, a shield, a bucket of water. No pickaxe, no crafting table, no wood.

**What was round it,** from the same moment: bedrock over its head, and **netherrack on nearly every side and under its feet**. That breaks by hand in about two seconds.

**What held it there:** the climb still gave its step aside, 4,637 times, between two cells under the same roof. Every route to the portal, 160 blocks off, was given up as gaining nothing. Nothing offered a dig by hand, sideways or down.

**What a person would do**
- **From the roof:** dig by hand, a stair down toward the portal, its own blocks set over any gap or lava. It had just dug 85 blocks of that rock by hand.
- **Better, before the climb:** it stood in a crimson forest. The kept moments of its spells at Y 40 hold 142, 69 and 26 crimson stems within 16 blocks, the nearest 1.0, 3.2 and 2.3 off. One stem by hand makes a table, and with its sticks and deepslate **seven stone pickaxes**. F-25c6n24 already makes a pickaxe in the Nether when the makings are there; a table from a Nether stem is what it lacked.
- **Better still:** take the table along, and turn for home when the last pickaxe breaks.

**Not known:** why no dig was offered from the roof. The last moment before the climb and the one at the roof are kept in [echo-202-moments.tar.gz](e40c22-lost-time/echo-202-moments.tar.gz); the run's own copy expires on 27 January.

## Limits

A step's share is the time its goal line stood, not proof that it was the cause. Only 20261030 and 505 were read closely for the first. One batch: how often 2 and 3 come back isn't known.
