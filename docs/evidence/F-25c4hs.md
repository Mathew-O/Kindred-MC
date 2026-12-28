# F-25c4hs: obsidian over the lava dug with the bare hand

Date: 2026-12-28
Agent / branch: Claude, CI SPEED (claude/f25c4hp-frame-again-1227), at the lead's word; from [e40c18's slow work](eval/slow-work/e40c18.md)
Build: F-25c4hp's head `067a12d54` with F-25c4hq's and this row's change
Status: in review. Counted, every bar met; the joint gate with F-25c4hk, hp, hq and hs passed ([F-25c4hk](F-25c4hk.md), at its end)

## What was wrong

For its next bucket the cast opens the rock over the lava beside the place it filled the last one at. The break wants nothing collected, so it isn't refused for want of a tool, and with none it goes on with the bare hand. 303 Echo in e40c18 held stone pickaxes only, and its own water had made that rock obsidian: 5,000 ticks a block. Each break's claim ran out after 20 real seconds, "nothing was broken", and the next of the same three blocks was begun. 21 stuck minutes, one player of forty games.

**What it had besides:** other lava. It left the pocket at 22:57:45 for want of progress and filled its next bucket elsewhere 70 seconds later, by the batch's clock.

## What it does now

The rock over a source is opened where something it holds harvests it, or where it is no harder than what a player digs by hand (`HAND_HARDNESS`, 3.5): the lead's change to the first build, which asked for a harvest alone. So stone and plain ore are opened as on main and obsidian is not. Asked at both places that open it: the pocket followed from where it last filled (`followPocket`), and the source beside it that the fill was refused for (`besideItsLava`). Else the next cell over that lava is opened; with none, the cast looks for lava as when it knows of none. One line a block: "F-25c4hs: ... leaves the obsidian over the lava at ...".

## Tried, twenty plays a case, not counted

STAGED in `NativeLavaUnderObsidianGameTests`: seven of ten cast, an open source in the floor and one on either side of it under rock, 1,200 ticks.

| Case | With it | Without (`067a12d54`) |
|---|---|---|
| OBSIDIAN: the nearer under obsidian, the farther under stone; two more cast | 20 of 20, at tick 252 to 328 | red 20 of 20: it digs at the obsidian |
| STONE (guard): both under stone | 20 of 20, at 245 to 307 | 5 of 5, at 278 to 288 |
| BOTH (guard): both under obsidian; the open lava cast, neither dug at | 20 of 20 | red 3 of 3 |
| GOLD ORE (guard, new with the lead's change): both under gold ore, which a stone pickaxe doesn't harvest; two more cast | 20 of 20, at 539 to 597 | 20 of 20, at 561 to 640 |

The first three were played on the first build, `6bc87a8ac`; with the change each twice more, all as meant.

**The lead asked for NO PICKAXE, both under stone and none in the bag. It can't be played:** without a pickaxe the plan always goes for one first (`PortalRunPlanner`, `pickaxeTier() <= 0`), so the cast is never reached. Four plays on each side went for wood, none to the lava. GOLD ORE stands in its place: it is the block for which the change makes the difference. The first build would have left it.

**Two rounds before these don't count for anything:** in 7 plays of 60 each the player didn't come to its lava in time, for it had to find it first. Echo knew its pocket. The scene had to tell it so, and what a goal is told before its first step it forgets. In none of those 120 was obsidian dug at.

## The count, its rules set before its first play

OBSIDIAN, STONE, BOTH and GOLD ORE 40 plays each, 40 of 40. Without it OBSIDIAN 20, at least 14 red, and GOLD ORE 20, at least 18 as meant. The classes with F-25c4hq's.

## The count, 28 December, at `411bbb0fb`: every bar met

| Case | With it | Without (`067a12d54`) |
|---|---|---|
| OBSIDIAN | **40 of 40**, at tick 292 to 335 | red 20 of 20 |
| STONE (guard) | **40 of 40**, at 251 to 309 | |
| BOTH (guard) | **40 of 40** | |
| GOLD ORE (guard) | **40 of 40**, at 294 to 606 | 20 of 20, at 295 to 601 |

**The classes:** 179 of 179 once before the counts and twice after. One head for all of it, `411bbb0fb`; no build and no other game beside them, log reading and git only.

## The mark, the lead's, for its first ten full games

Obsidian dug by hand: 0 done, any = back.
