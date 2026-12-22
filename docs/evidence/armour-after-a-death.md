# What a player wears when it goes back to the Nether after a death

Date: 2026-12-22
Agent / branch: Claude CENSUS 2 (`claude/f25c6n10-below-deck-1222`), at the lead's word. A read of consoles; no code.
Builds: e40c12r, main `6927f5d8`, ten seeds, **without** F-25c6k7. e40c13, main `2fc0e752`, **with** it, the four seeds done by 22:00 UTC: 202,
404, 20261030, 31102026. The other seeds were still running, so e40c13's numbers here are part of a batch.

## In short

- **e40c12r: a player that had never died always crossed at armour 6 or more, an iron chestplate's, 16 of 16. After a death 21 of 24 crossed with no armour.**
- **They had no iron at all.** Of those 21, 19 had picked up none since their respawn. One had 2 and made a shield, one had 4.
- **On e40c13 F-25c6k7 asked for the kit in ten lives that had a lit portal, and none of the ten ever got it,** neither shield nor chestplate.
- **Nobody on those four seeds has crossed again after a death.** On the same four in e40c12r there were 8 such crossings.
- **When a chestplate is made again it takes about 20,000 ticks from the respawn,** some 17 official minutes: 15,000 to 35,000.

## e40c12r: the crossings after a death

- **Armour:** the first reading in the visit; for three, the last one before it. 0 in 21; 6 in three (31102026 Sol, 8675309 Kindred, 505 Echo).
- **303 and 202:** all 13 crossings after a death were at 0, the 12 that knew of a fortress among them. So the lead's 11 of 12 is 12 of 12.
- **How long after the respawn,** the 21 bare ones: median 19,046 ticks, from 4,626 to 91,373. The bare crossing itself is not quick.
- 202 Sol went through, came straight back and went again; counted once.

## e40c13: what F-25c6k7 gave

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
