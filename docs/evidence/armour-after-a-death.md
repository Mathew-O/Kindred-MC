# What a player wears when it goes back to the Nether after a death

Date: 2026-12-22
Agent / branch: Claude CENSUS 2 (`claude/f25c6n10-below-deck-1222`), at the lead's word. A read of consoles; no code.
Builds: e40c12r, main `6927f5d8`, ten seeds, **without** F-25c6k7. e40c13, main `2fc0e752`, **with** it, the four seeds done by 22:00 UTC: 202,
404, 20261030, 31102026. **All ten seeds have finished since: their numbers are in "e40c13, all ten seeds" below and replace the four-seed ones.**

## In short

- **e40c12r: a player that had never died always crossed at armour 6 or more, an iron chestplate's, 16 of 16. After a death 21 of 24 crossed with no armour.**
- **They had no iron at all.** Of those 21, 19 had picked up none since their respawn. One had 2 and made a shield, one had 4.
- **On e40c13 F-25c6k7 asked for the kit in ten lives that had a lit portal, and none of the ten ever got it,** neither shield nor chestplate.
- **Nobody on those four seeds crossed again after a death; on all ten, 12 did.** On the same four in e40c12r there were 8 such crossings.
- **When a chestplate is made again it takes about 20,000 ticks from the respawn,** some 17 official minutes: 15,000 to 35,000.

## e40c12r: the crossings after a death

- **Armour:** the first reading in the visit; for three, the last one before it. 0 in 21; 6 in three (31102026 Sol, 8675309 Kindred, 505 Echo).
- **303 and 202:** all 13 crossings after a death were at 0, the 12 that knew of a fortress among them. So the lead's 11 of 12 is 12 of 12.
- **How long after the respawn,** the 21 bare ones: median 19,046 ticks, from 4,626 to 91,373. The bare crossing itself is not quick.
- 202 Sol went through, came straight back and went again; counted once.

## e40c13, all ten seeds

Added 2026-12-23. 77 lives began with a respawn; Prepare's gate opened in 66.

- **The kit:** a shield was already held in 8, and made while waiting in 2. No chestplate was made at the gate; it was given up in 40.
- **Iron left in the furnace (F-25c6k7b).** Of those 40 lives, 24 mined some iron. 18 loaded it into a furnace, 31 times, and took it out 4 times, in two lives:
  the only two that made a shield. The run counts what the furnace has smelted as iron in hand, so the player goes on to wood and a table without it.
- **At the 36,000 limit 36 lives went on without part of their kit.** 12 crossed again, 7 died first, 17 were still in the Overworld at the run's end.
  The 12 were on three seeds (303, 707, 8675309). Of the 24 that did not cross, 11 had more than 100,000 ticks left.
- **What held the longest of them was the way to their own portal.** Eleven were read, ten of those 11 and 404 Kindred with 63,000 left (the other, 31102026
  Sol, was held in Prepare for a sword); in all eleven "Walk to the portal" or
  "Walk into the portal" was refused over and over. In six of the eight whose place was looked up the player stood 65 to 114 blocks above a portal built
  down at the lava: 505 Kindred stood straight above its own, at Y 64 over Y -23, and was refused 290 times. Night, hunger and a wait "for a feasible step" took the rest.
- **Seven of the 24 had lost their last pickaxe and made no other,** six of them among the longest. The dig down to the portal was refused, twice, and given up.
  F-25c6k6 makes a pickaxe before that dig; it was not in this build.

Every one of the eleven has a row, so no new one was filed (the lead's table, from REFACTOR's read of e40c13's stuck minutes; 303 Kindred, 101 Kindred and 404 Echo matched to it here):

| Life | What held it | Row |
| --- | --- | --- |
| 404 Sol, 20261030 Sol, 303 Kindred, 101 Kindred | over the portal with no pickaxe, every dig refused | F-25c6k6 |
| 505 Sol | has a pickaxe; the walk to a deep portal gets no nearer | F-25c6k5 |
| 101 Sol, 606 Echo, 404 Echo | below ground or far from the portal, no pickaxe for part of it | F-25c6k16 |
| 505 Kindred, 606 Kindred (404 Echo at times) | over the portal in or by water, digs refused for liquid | F-25c6k4b |
| 404 Kindred | at the portal's level, its ways in spent | F-25c6k18 |

`stop.py`, `held.py` and `nopick.py` made this section's last three points; the refusals are counted over a whole run, the places read from one line each.

## e40c13: what F-25c6k7 gave, on the first four seeds

26 lives began with a respawn.

| | Lives | What came of it |
| --- | --- | --- |
| Chestplate given up at its gate, its iron stalled 12,000 ticks | 10 | no shield or chestplate made later in any |
| of those, the shield given up too, at 36,000 | 7 | no crossing after it |
| Food alone given up at 36,000 | 4 | they had made a shield and a chestplate on the way; no crossing after it |
| Chestplate made | 6 | all in lives that did the Iron stage again, with 19 to 24 raw iron |

**Why the iron stalled: they never got to look for it.** In the ten, raw iron picked up was 0 in six, 1 in two and 3 in two. Five of the ten made no
tool at all; their time went to looking for logs, waiting for daylight and food.

**What kept them from crossing once it was waived** (11 waivers):
- 6 were on the way to their portal: walking to it, climbing, holed up or "waiting for a feasible step", one for 143,000 ticks.
- 3, all on 31102026, were still held in Prepare for a sword, which has no limit on this build. #856 gives it one.
- 2 were hungry and hurt, or waiting for day.

So F-25c6k7 does not hold them for good; but its wait of up to 36,000 ticks bought nothing here.

## What it would cost to ask for more

- **Chestplate:** first raw iron to chestplate, median 6,500 ticks over 26 lives; most of the 20,000 is getting to the first iron: wood, a table, a stone pickaxe.
- **Boots too:** 4 more ingots on top of the shield's 1 and the chestplate's 8. No life made any, so there is no time to give.
- **It is the wood and the tool that are missing, not the wish for armour.** F-25c6k11 (#857) puts logs, a table and a stone sword first after a death. Until that
  has been seen live, a longer list at the gate would only be waited out.

## How it was counted

`fortress-stops/kit.py` (each life after a respawn), `gear.py` (iron since the respawn, at each crossing) and `chest.py` (what a chestplate took), over the consoles.
Iron taken from a chest is not logged as picked up and would be missed.
