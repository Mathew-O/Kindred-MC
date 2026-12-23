# From knowing of a fortress to holding a blaze rod: where each player stopped, e40c12r

Date: 2026-12-22
Agent / branch: Claude CENSUS 2 (`claude/e40c12r-fortress-stops-1222`), at the lead's word
Build read: main `6927f5d8`, ten seeds, all ten consoles. A read of earned runs: no code, no test.

## In short

- **41 visits to the Nether; 18 knew of a fortress**, on four seeds: 303 has 13 of them, 101 and 202 two each, 31102026 one. This is
  nearly all one seed's fortress, and the counts by group should not be read as ten seeds' behaviour.
- **Of the 13 on 303, 8 stood on the fortress and none came within 80 blocks of a blaze spawner.** They were on its bricks 9% of the time
  after first coming near it.
- **Searching far under the fortress is not only 303's** (added 22:20 UTC, from each run's own kept Nether): it is most of the time near one
  for 31102026 Echo and 101 Echo too, and for the one player who came near a fortress on e40c13 so far. See "Measured on every seed".
- **A rod did drop, once.** 303 Echo, sixth visit: `Pick up blaze rod` given and cut short by the fire it was in; dead 56 ticks later. None was held.
- **606 never knew of a fortress.** Its stuck time there was spent looking for one, not at one.

## Where they stopped, the uncovered first

One group a visit, by what kept it from the blazes; what killed it in the end is in the table below.

| Group | Visits | Who | Covered by |
| --- | --- | --- | --- |
| **1. Far below the deck, still "at" the fortress.** It got under Y 60, the deck at 73, and searched there: 94,731 ticks, 46% of 303's time near it | 4 | 303 Kindred #1, #2, #3, Sol #3 | **nothing** as read; F-25c6n10 filed for it |
| **2. Knocked off its way by a blaze** before it got onto the fortress, burning, into a fall | 3 | 101 Sol, 303 Echo #3, 31102026 Echo | **nothing live**: F-25c6l3 and its children were tried and parked |
| 3. Turned back on the fortress 24 blocks from its first brick, then off its end, over and over | 4 | 303 Echo #2, #4, #5, #6 | F-25c6n6 (on main since train 59), and #849 for the walk itself |
| 4. Lava or fire beside its way | 5 | 303 Sol #1, Echo #1 (one cell); 303 Sol #2, #4 (one cell); 101 Echo | F-25c6n9 the first two; F-25c6n5d the next two; 101 Echo dug over lava, not shown to be either |
| 5. Driven off by piglins and hoglins, home hurt | 2 | 202 Echo #2, Sol #2 | F-25c6p4 (gold boots) for piglins; nothing for hoglins |

**Two things cut across the groups and are in no row I found:**
- **It stays though it is starving.** 303 Echo #6 was at food 6 or less from tick 10,057 of its visit at the latest and stayed 56,000 more. It met its last
  blaze at 9.5 health and food 0. Echo #5 fought at food 4, Sol #3 at 6; Kindred #3 turned for home only once badly hurt, at food 5. In the
  Nether the way home for food is a step only when hurt and unfed (`StrongholdRunPlanner.plan`, `nether && starving`; F-25c6i3a), on main
  too, and at that hunger it does not heal. MODES's food design may take this up.
- **Every blaze fight was with no armour,** a stone sword and no shield. F-25c6k7 (on main) asks for a shield on a re-crossing; the armour it can waive.

## Group 1: why nothing covers it

- **How it got there.** Three of the four by the search's own steps: Kindred #2 and #3 went down the same bank, "Explore east for
  blazes" and "Make a way east for blazes", from 78, 65, -125 to 86, 57, -124; Kindred #1 the same way at 131, 62, -101. Sol #3 went for gold ore at 127, 55, -84.
- **Why it stays.** "At the fortress" is within 24 blocks of a brick in any direction, straight up included. So it is never sent back, and looks
  for blazes in the rock below.
- **#849 as I read its code (`7b3ce5ce`), not tried:** its walk along and its way up each want a brick the player sees room over. From
  well under the deck it sees none, and the search ends in the same `explore(body, "blazes")`. Its Under case starts 2 below the deck.

**The next step is F-25c6n10:** a STAGED player 20 below a deck it knows, no brick's top in sight, on main and on #849 each: does it get back up?

## The stuck minutes, by group

REFACTOR's list of the official stuck spells at a fortress or blazes, 3 minutes each, set against the visits by player and tick.

| Group | Spells | Minutes | Which |
| --- | --- | --- | --- |
| **1. Far below the deck** | 6 | **18** | 303 Kindred #1 at 114,840, 141,060 and 156,160; Sol #3 at 202,720, 208,280 and 212,020 |
| 2. (before the blaze reached it) | 2 | 6 | 303 Echo #3 at 125,600, "Look round for a way on"; 31102026 Echo at 166,760, "Make a way onto the fortress" |
| 3. Turned back | 2 | 6 | 303 Echo #2 at 102,740, Echo #6 at 278,400 |
| On its way there | 1 | 3 | 303 Echo #2 at 97,540, making a way elsewhere |
| Looking for a fortress, none known | 5 | 15 | 606 Echo, three; 20261030 Sol, two |
| Not in the Nether at the time | 1 | 3 | 31102026 Sol at 199,080, Y -53 |

So of 303's 30 minutes, 18 are group 1's.

## Each visit that knew of a fortress

Ticks count from the crossing. "Knew": it saw one, or remembered one (r). "Near": within 24 of a brick it had named. "Stood": first on a
fortress brick, then ticks on brick in all; how, below. "Blaze steps": ticks its step was about a blaze, fighting or behind cover;
sight itself is not logged, so this is a floor.

| Seed | Player | Lasted | Knew | Near | Stood (total) | Nearest spawner | Armour | Blaze steps | Fights: kills | How it ended |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 101 | Sol #1 | 4,590 | 2,984 | no (29) | — | — | 6, shield | 39 | 0 | burning, off its own bridge, into lava; a blaze's |
| 101 | Echo #1 | 5,380 | 2,031 | 3,212 | never | 33 | 6 | 0 | 0 | lava, a magma cube on it; hunger 1 |
| 202 | Echo #2 | 3,056 | 148 | no (49) | — | — | 0 | 0 | 0 | home for food |
| 202 | Sol #2 | 1,386 | 187 | no (78) | — | — | 0 | 0 | 0 | home for food |
| 303 | Sol #1 | 2,195 | 247 | 1,932 | never | 141 | 6, shield | 0 | 0 | lava, 96, 68, -80 |
| 303 | Echo #1 | 1,772 | 216 | 933 | never | 141 | 6, shield | 0 | 0 | lava, the same cell |
| 303 | Echo #2 | 10,588 | r | 6,137 | 6,377 (486) | 114 | 0 | 0 | 0 | a piglin; held for piglins with no gold worn before it |
| 303 | Kindred #1 | 61,272 | 236 | 859 | 979 (337) | 88 | 6, shield | 0 | 0 | a piglin, Y 50 |
| 303 | Echo #3 | 6,702 | r | 1,219 | never | 138 | 0 | 234 | 1: 0 | knocked off in the fight, Y 65 to 44 |
| 303 | Echo #4 | 10,685 | r | 1,736 | 3,700 (2,088) | 111 | 0 | 62 | 1: 1 | fell off its own stairs, Y 70 to 34 |
| 303 | Sol #2 | 1,117 | r | 915 | never | 146 | 0 | 0 | 0 | fire, 107, 67, -83 |
| 303 | Sol #3 | 20,036 | r | 878 | 1,249 (354) | 103 | 0 | 3,999 | 2: 1 | a piglin, Y 43 |
| 303 | Echo #5 | 16,355 | r | 856 | 1,031 (3,424) | 84 | 0 | 327 | 1: 0 | the blaze's fire, on the fortress |
| 303 | Kindred #2 | 12,703 | r | 1,396 | 1,396 (787) | 80 | 0 | 3,217 | 3: 0 | a blaze's, off its cover at Y 49 into a fall |
| 303 | Echo #6 | 66,406 | r | 739 | 3,017 (10,705) | 110 | 0 | 93 | 1: 1, a rod dropped | its fire, on the fortress, the rod not picked up |
| 303 | Kindred #3 | 20,752 | r | 1,153 | 19,159 (689), on its way home | 80 | 0 | 0 | 0 | a piglin, on its way home for food |
| 303 | Sol #4 | 1,235 | r | 975 | never | 146 | 0 | 0 | 0 | fire, the same cell as #2 |
| 31102026 | Echo #1 | 12,861 | 1,654 | 3,736 | 5,605 (119) | 30 | 6, shield | 0 | 0 | burning, off its stand, Y 40 to 27; a blaze's |

**The nine blaze fights:** three kills, each of three hits. In the other six it was hit until it broke off (four, one of those knocked off its
ledge) or was badly hurt (two). After the first two kills no rod is spoken of; a blaze drops one about half the time.

**What it was given near the fortress, and how that ended** (all 18): the steps mostly end COMPLETED, so they are not refused; they lead elsewhere. The refusals:
"Cut through ... for blazes" with no walkable route 29 times, "Explore ... for blazes" the same 13 times; `Withdraw out of the blaze's sight` and
`Keep behind cover from blaze` cut short by the player's own fire 30 times. "Walk along the fortress for blazes" was given 44 times in all.

## The loop in group 3

303 Echo #6 went on and off the fortress 54 times, about every 500 ticks. On the bridge at 60, 73, going north, it reached z -112 to -114, 24 from
its first brick at 61, 65, -88. Its step became "Make a way to the fortress"; it went back south, off the bridge's end at z -85, down to Y 65, and round
again. The nearer spawner is at z -225. That turn back is what F-25c6n6 took out.

## How this was measured

- **From the consoles:** `fortress-stops/rod.py`. A visit runs from "steps through the portal from overworld" to a death, a return or the end. Positions
  are the player's own on its goal lines. Ticks between lines that carry one are interpolated.
- **On brick or not, and the spawners, on 303 only:** `mca.py` and `on303.py` read a Nether region kept from an older batch of the same seed
  (`corpus-data-e40c3-1112`, `r.0.-1.mca`): 95,431 bricks, spawners at 72, 70, -225 and 149, 70, -276. Offline, for diagnosis; no player saw it.
  It is that world as generated, not this run's own changes to it.
- **On every seed,** from the run's own Nether as it stood at its end (`fort.py`, `onany.py`): the next section. For 303 it agrees with the older region.

## Measured on every seed

RUNNER 2 pointed to the Nether regions both batches keep (`e40-world-<seed>-1`; they expire on 5 January). "Under by 13 or more": the player's feet that far below the
highest brick within 24 blocks across. Only visits that came within 24 of a brick, and time spent so.

| Batch, seed | Player | Ticks within 24 | Under by 13 or more | On brick | Nearest spawner |
| --- | --- | --- | --- | --- | --- |
| e40c12r 303 | Kindred #1 | 60,272 | **98%** | 337 | 88 |
| e40c12r 303 | Kindred #3 | 19,171 | **87%** | 689 | 80 |
| e40c12r 303 | Kindred #2 | 11,912 | **77%** | 931 | 80 |
| e40c12r 303 | Sol #3 | 15,499 | **72%** | 354 | 103 |
| e40c12r 31102026 | Echo #1 | 9,125 | **99%** | 119 | 30 |
| e40c12r 101 | Echo #1 | 2,195 | **82%** | 0 | 33 |
| e40c12r 202 | Echo #2 | 431 | 90%, a short look | 0 | 86 |
| e40c12r 303 | its other nine visits | 272 to 65,072 | under 1% each | 0 to 10,705 | 84 and over |
| **e40c13 31102026** | Kindred #1 | 13,570 | **100%** | 0 | 18 |

- **So it is seen on every seed where a player came near a fortress and stayed:** 303, 31102026 and 101. The groups above keep 31102026 Echo and 101
  Echo where they are, by what ended them; their searching was group 1's.
- **e40c13's build has F-25c6n6** (the 24-block turn back taken out), and its one visit so far spent all its time under the fortress, once 18 blocks from a spawner.
- 101 Sol and 202 Sol #2 saw a fortress and never came within 24 of a brick; nor did e40c13's 20261030 Echo.

## For e40c13

The same script runs on its consoles as they are. Its Nether regions are kept for each seed as it finishes, so `onany.py` runs on them too.
