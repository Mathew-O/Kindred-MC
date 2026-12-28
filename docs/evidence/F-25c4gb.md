# F-25c4gb: to and fro in front of its frame, for a block it can't set

Date: 2026-12-27
Agent / branch: Claude, CI SPEED (claude/f25c4gb-mould-1227), at the lead's word; the row was REFACTOR's, never begun; from [F-25c4ga](F-25c4ga.md) and F-25c4hk's plays
Build: main `2ba6daad4` (train 85) with this branch's change; read on main `9b7b01b29`; the plays on train 84's head `fcb06d92c`
Status: in review. Counted, every bar met; **stopped by the gate, cleared by the lead because no scene in which it acted failed**

**The to and fro is what is seen. Beneath it lies a block behind the frame that the player wants and can't set, and no word on what to do then.**

## How the circle comes

1. A pour needs a face behind the cell, and one behind the cell above for its water: the mould. Where there is none, the player sets a block.
2. No stand in front lets it set that block. The cast tries the pour all the same: "No reachable face to pour against", from every stand but the outer one.
3. The step closer goes to that last stand. There the water's mould is out of reach, no other stand is left for it, and `within` falls to `backUp`, which is for a player off its stands. `alongTheFloor` counts as there only within 1 of the middle stand, so it walks back in. From there the step closer goes out again.

No walk fails, so nothing counts it. In eighty games' consoles (four cards of main-t72 to t76, e40c15, both arms of e40c16, e40c17) two players did it: 8675309 Sol on main-t72c, 856 turns, and 202 Sol in e40c17, 781.

## Which block, and why it can't be set

| Where | The block wanted | Why no stand sets it |
|---|---|---|
| 202 Sol, the kept moment (tick 102,320), none cast: 210 steps | behind the first bottom cell | the floor under it is missing: a hole one deep. Nothing to set it against |
| 202 Sol, from 13:48:38 on its console, **9 of 10 cast**: 188 steps | behind the water of the last cell | the floor of three of the front row's four stands is gone, and the place was refused from the others; not played again (below) |
| 202 Sol's first frame, given back in F-25c4hk's plays, 8 of 10 | behind the first top cell | the column of moulds under it is gone. The player took it out itself, right after giving the frame up: its next site stood across it |
| 8675309 Sol, main-t72c (tick 38,456), 8 of 10 | behind the first top cell's water, a cobweb | its middle is 4.37 from the eyes at the nearest stand, and what the player clears must be within 4.3. Its near face is 4.16 off, inside a player's own 4.5 |

So a stand counted as a stand would end the walking, and the player would stand still in its place.

## Outline

1. **On one of its frame's own stands, it isn't sent back to the middle one.** Only a player off all of them digs along. A mould's block that no stand can set is passed on to 2, not to the way back.
2. **Then it mends what is missing, a block at a time, from what it carries:** first the floor of a stand in the front row; then one block for the mould to be set against, if that can be set from a stand. At most four blocks a mould and eight a frame; each said once. It keeps four for a shelter and two for each obsidian still wanting. Never into a cell of the frame, its opening or the two rows in front, never into water or lava, and only from a stand it is on.
3. **Nothing to mend, or mended and still refused from every stand:** the frame is let go with its own words, "nothing to pour against at …", and what stands there. Until F-25c4hk is in, that is a give-up as any other.

**Not in it:** the moulds taken out by the next site belong to F-25c4hk: a frame set aside keeps its moulds as it keeps its obsidian.

## Cases, STAGED, with bars to be agreed

| Case | Ground | Passes when | Bar |
|---|---|---|---|
| HOLE | 202 Sol's moment as kept, tick 102,320 | one more obsidian in a frame of its own, alive, within 3,000 ticks | main red in at least 14 of 20; 40 of 40 |
| WEB | 8675309 Sol's kept moment on main-t72c, tick 51,080, eight of ten cast | one more obsidian in that same frame, alive, within 3,000 ticks | the same |
| FLOOR | a frame in an open hall, nine of ten cast, its moulds standing but the last one's water's; three of the front row's four floors dug out one deep, as 202 Sol had it at 13:48:38 | the tenth cast within 1,200 ticks | the same, if it qualifies |
| NOTHING (guard) | a frame in an open hall, nine of ten cast: behind the last one nothing in sight to set a block against | let go with its words within 1,200 ticks, at most four blocks set | 40 of 40 |
| ALONG (guard) | F-25c4bx2's and bx3's own cases | as they are | 40 of 40 |
| STANDS (guard) | 303 Kindred's, F-25c4ga's own case | as it is | 40 of 40 |

**Played on main first, ten times each, from the kept moments, 3,600 ticks:**

| Moment | Circles to the end | Else |
|---|---|---|
| HOLE | 9 | one let its frame go after 1,900 ticks and cast one in another |
| 202 Sol's at 118,560, nine of ten | **0** | the tenth cast in 10 of 10, by tick 74 |
| 8675309 Sol's cobweb | 2 | seven gave the frame up and cast elsewhere, one cast its ninth |

So 118,560 is no case and is only told, by the lead's word; FLOOR is staged in its place. A kept moment doesn't carry which stands were refused, and from a clean start the block goes in: what held it there was not seen again. **FLOOR qualifies** (the lead, before any of its plays) if seven or more of ten plays with everything but the floor's mend end without the tenth obsidian. Fewer, and that mend comes out.

**The cobweb** is out of the clearing's reach by 0.07, reckoned from the ground. For a mould's place alone, what stands there is now cleared at a player's own reach: its nearest point within 4.5 of the eyes and in sight.

## As built

- `alongTheFloor` counts the frame's own stands as there. `mendMould` is asked once a pour has been refused with its mould wanting; `letGoUnmoulded` once every stand has been refused and nothing can be mended.
- **A refused pour is counted against the stand, not the pour,** while such a mould is wanting. Three refusals set the pour aside for 1,200 ticks, and the player stood there with stands left to try. Once from any one place: refused there again, it counts as on main, so a pour asked again and again from beside the frame is set aside at its third.
- **A mend goes only against a face in the player's sight.** The first build set one against the back of its own obsidian and finished NOTHING's frame. `placeBlock` and `native_place` ask for reach alone, on main and for every block a player sets. That is not this row's; it is told to the lead.
- **Its lines,** each once a spell: "F-25c4gb stays", "F-25c4gb mends", "F-25c4gb lets go", the last with how many stands refused the pour and how many were only set aside just then and not asked. A frame let go leaves none of its refused places to the next.

## Tried at `be9e9354a`, before the lead's four changes, twenty plays a case, not counted

| Case | With it | Main `2ba6daad4` |
|---|---|---|
| HOLE | 20 of 20, one more cast at tick 1,109 to 1,397, the night's rest in it | red 20 of 20 |
| NOTHING | 20 of 20, let go at tick 193 to 196, no block set | not played |

**The cobweb with the rule, ten plays:** none circles; in ten of ten the frame is let go, eight obsidian in it, after 108 to 591 ticks. On main one of ten cast its ninth.

The 22 casting classes and this one, once: 142 of 142.

## The count, its rules set before its first play

40 plays each of HOLE, WEB, NOTHING and, if it qualifies, FLOOR, 40 of 40 each. The same proofs on main `2ba6daad4` 20 plays each, at least 14 red. The casting classes and this one once before it and twice after. A play lost to the machine is told and played again; any other red misses the bar.

## The count, 27 December, at `69581512b`: every bar met

FLOOR qualified first: with everything but the floor's mend, 10 of 10 let the frame go.

| Case | With it | Main `2ba6daad4` |
|---|---|---|
| HOLE | **40 of 40**, at tick 1,108 to 1,509 | red 20 of 20 |
| WEB | **40 of 40**, 39 of them by tick 32, one at 402 | red 18 of 20; two at 1,328 and 1,969 |
| FLOOR | **40 of 40**, at tick 48 to 51 | red 20 of 20 |
| NOTHING | **40 of 40**, let go at tick 191 to 197 | |

**The 22 casting classes and this one:** 144 of 144 three times, 419, 421 and 420 s; one before the count, two after. No other build or game ran beside any of it.

**Not played:** that a pour refused twice from the same place counts as on main (the first of the lead's four changes) is by the code alone.

## The gate, 28 December: stopped, and cleared by the lead

Run [52172456295](https://github.com/Mathew-O/Kindred-MC/actions/runs/52172456295), `fb2999497` against main `2ba6daad4`, six runs a side, 498 scenes. **Stopped by all scenes together: 118.0 failing a run on the branch, 109.0 on main, p = 0.003** (stops at 0.03). No death kind (all 1.000) and no scene alone (lowest 0.18) stops it.

**What the change could have done there** ([acted.py](F-25c4gb-scripts/acted.py), over the logs and results of all twelve runs). Each way it changes what a player does leaves a trace:

| The change | Its trace | Scenes with it, either side | Failures there, branch and main |
|---|---|---|---|
| Not sent back from its outer stand; a frame let go; a mend set | its own line; "Cast: mend" | **none** | |
| A mould's place cleared at a player's own reach | "for a mould" | 5, on both sides alike | 0 and 0 |
| A refused pour counted by the stand | "No reachable face to pour against" | 4, on both sides alike | 0 and 0 |
| **All of it** | | **7 of 498** | **0 and 0** |

Every scene in which a player is at work on its frame at all, 37 of them: **29 failures on the branch, 29 on main.** The excess is 54 failures over the six runs, and all of it is in scenes where no line of the change runs. Why it is so large isn't known; chance alone would give it 3 times in 1,000.

By `docs/validation.md` an alarm is cleared by showing that the scenes where the change acted cannot account for the excess. The lead repeated the reading on separate copies of the twelve runs and cleared it. Not sent again: this gate says next to nothing for or against the change, and what speaks for it is its count.

**Told, and not the reason:** four other gates played this same main build (52170101782, 52169858314, 52173770902, 52184180365). By the lead's count it fails 115.7 a run over their 15 main runs, 107 to 120, against 109.0, 100 to 122, here: this main side was a low one.

## Another fault, not in it

e40c16 arm A's 404 Echo, from 07:35: no circle. It had filled its bucket 280 blocks from its frame, on the frame's own level, and dug a tunnel straight back, 179 steps of it done when the last one on its console ends, at 07:36:32. Above the frame's floor the dig along begins only within 8 blocks; on its level there is no such limit. The same in 202 Echo on main-t73 (156 blocks) and 202 Kindred on main-t74 (157).

## The mark, the lead's, for its first thirty full games

Players with the pair by turns over 50 times: none, done; one, read; two or more, back. The tunnel above doesn't count: it is F-25c4hl.
