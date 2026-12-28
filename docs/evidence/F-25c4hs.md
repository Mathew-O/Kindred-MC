# F-25c4hs: obsidian over the lava dug with the bare hand

Date: 2026-12-28
Agent / branch: Claude, CI SPEED (claude/f25c4hp-frame-again-1227), at the lead's word; from [e40c18's slow work](eval/slow-work/e40c18.md)
Build: F-25c4hp's head `067a12d54` with F-25c4hq's and this row's change
Status: in progress (built, tried twenty times a case; its code with the lead; not counted)

## What was wrong

For its next bucket the cast opens the rock over the lava beside the place it filled the last one at. The break wants nothing collected, so it isn't refused for want of a tool, and with none it goes on with the bare hand. 303 Echo in e40c18 held stone pickaxes only, and its own water had made that rock obsidian: 5,000 ticks a block. Each break's claim ran out after 20 real seconds, "nothing was broken", and the next of the same three blocks was begun. 21 stuck minutes, one player of forty games.

**What it had besides:** other lava. It left the pocket at 22:57:45 for want of progress and filled its next bucket elsewhere 70 seconds later, by the batch's clock.

## What it does now

The rock over a source is opened only where something it holds harvests it, as its tunnel asks already. Asked at both places that open it: the pocket followed from where it last filled (`followPocket`), and the source beside it that the fill was refused for (`besideItsLava`). Else the next cell over that lava is opened; with none, the cast looks for lava as when it knows of none. One line a block: "F-25c4hs: ... leaves the obsidian over the lava at ...".

## Tried, twenty plays a case, not counted

STAGED in `NativeLavaUnderObsidianGameTests`: seven of ten cast, an open source in the floor and one on either side of it under rock, 1,200 ticks.

| Case | With it | Without (`067a12d54`) |
|---|---|---|
| OBSIDIAN: the nearer under obsidian, the farther under stone; two more cast | 20 of 20, at tick 252 to 328 | red 20 of 20: it digs at the obsidian |
| STONE (guard): both under stone | 20 of 20, at 245 to 307 | 5 of 5, at 278 to 288 |
| BOTH (guard): both under obsidian; the open lava cast, neither dug at | 20 of 20 | red 3 of 3 |

**Two rounds before these don't count for anything:** in 7 plays of 60 each the player didn't come to its lava in time, for it had to find it first. Echo knew its pocket. The scene had to tell it so, and what a goal is told before its first step it forgets. In none of those 120 was obsidian dug at.

## The count, its rules set before its first play

OBSIDIAN, STONE and BOTH 40 plays each, 40 of 40. Without it OBSIDIAN 20, at least 14 red. The classes with F-25c4hq's.

## The mark, the lead's, for its first ten full games

Obsidian dug by hand: 0 done, any = back.
