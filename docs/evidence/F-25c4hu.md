# F-25c4hu: a move elsewhere that goes to and fro itself

Date: 2026-12-28
Agent / branch: Claude (COMMS), claude/f25c4hr-by-turns-1228, at the lead's word; found with [F-25c4hr](F-25c4hr.md)
Read: the consoles of e40c16 A and B, e40c17 and e40c18, forty full games. No code, nothing played
Status: **read. One cause is behind more than half; by the lead's mark it rests, for almost none of it is official stuck time**

## How much

A spell: 20 steps or more in 600 ticks or more, within 5 blocks, of three kinds at most taking turns, nothing gained, two in five of them or more the move's own.

| | Spells | Minutes to and fro | Official stuck minutes in them | Minutes from its first 600 ticks till out for good |
|---|---|---|---|---|
| e40c16 A | 5 | 5.6 | 0 | 13.8 |
| e40c16 B | 6 | 12.2 | 0 | 37.3 |
| e40c17 | 2 | 5.9 | 0.2 | 6.2 |
| e40c18 | 5 | 10.5 | 0.2 | 21.9 |
| **Forty games** | **18** | **34.2** | **0.4** | |

- Till out is counted for ten minutes a spell at most.
- **18 and not F-25c4hr's 13:** there both steps had to be ones that can undo each other, so a seal or a clear was left out.
- **Why it is not in the official figure:** the watchdog counts 3,600 ticks without progress, then begins the move and starts its clock anew. The move may take another 3,600, and ends about when the clock would count again. So each of these is a second three minutes after a counted three.
- **How they ended:** 14 of 18 when the move's time was up, some 3,800 ticks after the spell the watchdog had counted; the plan's next step then had the turn. Two sooner (606 Kindred of A, 8675309 Kindred of e40c18, at nightfall). For two (8675309 Kindred of B) the begin isn't in the list of spells. None began again in the 12,000 ticks after. One player died before it was out for good (31102026 Kindred of A): some 180 ticks after the move ended, suffocated in a wall.

## Which steps

| | Spells | Minutes | e40c18 |
|---|---|---|---|
| **Its tunnel, and a way made round** | **10** | **19.2** | 4 spells, 8.3 |
| Its tunnel, and a climb away | 1 | 2.1 | |
| Its tunnel opens the roof, the night's seal closes it | 3 | 5.9 | |
| A block dug and filled under the water: F-25c4gv | 2 | 3.6 | |
| Its tunnel, and "Hole up: back into the passage" | 1 | 2.1 | 1 spell, 2.1 |
| A climb away, and landing | 1 | 1.2 | |

## One cause behind eleven of the eighteen, 21.3 of 34.2 minutes

**The move asks its tunnel first at every step and forgets the way it has begun** (`relocateStep`):
1. At cell A the tunnel can go one block on, to B.
2. At B neither tunnel goes on. So a way is made round ("make a way elsewhere"), or a climb. Its first step leads back to A.
3. At A the tunnel is asked first again, and can go one block on, to B.

**In all eleven the two steps are each given at one cell, and the two cells are neighbours** ([cells.py](f25c4hu/cells.py)): 505 Sol's tunnel 125 of 125 times at 83, 20, -25 and its way round 123 of 124 at 84, 20, -25; 505 Echo's 187 of 205 and 185 of 186. So there is a way, and it is given up after its first step, every time.

**What stops the tunnel at B** is logged for two of them: a drop ahead (505 Sol of e40c18, 505 Kindred of B). For the other nine the console doesn't say.

## Outline, if it is wanted

- **A way made elsewhere, or a climb away, is kept to until it has ended:** walked to its end, refused, or no way given. Until then the tunnel isn't asked. One field, dropped with the move.
- **The time of the move stays as it is,** and so does everything else in it.
- **Case:** 505 Sol 181,985 of e40c18, if that moment was kept, else STAGED: a tunnel one block long that ends at a drop, a way round that begins behind it. Main to and fro in 14 of 20 or more; with the change 8 blocks nearer within a time set before the count, 40 of 40. **Guards:** a tunnel that goes on is dug as before; a made way refused at its first step gives the tunnel back.
- **Mark:** this kind in the first ten full games with it: none or one spell, done; three or more, back. (e40c18: 4. e40c17: 1. e40c16: 2 and 3.)

## By the lead's mark

**Under 8 stuck minutes in e40c18, it rests: it has 0.2 official.** To and fro it has 10.5, of which 8.3 are this cause. Over forty games the cause takes half a minute a game.

**What would bring it back,** proposed: ten full games with 15 minutes or more of it by [sorts.py](f25c4hu/sorts.py), or a death in one.

## What this can't tell

- Ticks are reckoned between console lines, to some tens.
- Whether the way round would have got anywhere: it was never walked past its first step.
