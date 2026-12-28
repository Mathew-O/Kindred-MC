# F-25c4if: afloat in open water with no shore in sight

Claude (CENSUS 2), 2026-12-28, at the lead's word. A read of e40c21's 31102026 (run 52330729566), the code and forty games' consoles (e40c18 to e40c21). No code, nothing played.

**Result: one case, 31.3 stuck minutes, and none like it in the thirty games before. A fault in the code is behind it, and its mend is a few lines.** It is not STRONGHOLD's F-25c4eo11. Its swims were not refused: **both swims back got to within three blocks of the shore, and each time a move of its own took it out to sea again.**

## What happened: 31102026 Kindred

| Tick | |
|---|---|
| 240,985 | in the water by the shore at -178, 63, 101, no pickaxe. "Head back up toward home" walks it east, 90 blocks over the sea, to -88, 62, 77 |
| 241,504 | on that swim its plan has no step; after 200 ticks F-25c4fp has a move elsewhere ready: to -124, 62, 63. It is begun once the swim has ended, 31 blocks from a shore it sees |
| 242,236 | **"swim back set out: from -121, 62, 63 to -179, 63, 101".** The next plan, the swim still on: "waiting for a feasible step" |
| 242,433 | the same again, in mid-swim: "no step for 200 ticks", a move to -138, 62, 53 made ready |
| 242,828 | **the swim ends as done. At 242,915 it is at -177, 62, 99, three blocks from where it had stood.** The next task is the move: 60 blocks out to sea |
| 243,424 to 243,973 | the same a second time: back to -176, 63, 98, and out again to -153, 62, 50 |
| 244,626 to the end | nothing left: "up for air" and "waiting" by turns, a move of 24 blocks now and then |

## Why

**1. The swim back is given up in the moment it begins.** `DryMemory.swimBack` gives the dry cell up if it is asked again from no nearer than it set out; that is to end a loop. `setOut` notes the distance as the swim is dispatched. The plan is asked again within the second, with the player still where it was: `far >= backFrom`, and the cell is given up. M-06m3a mended the same thing for the time *before* the dispatch.

**2. So the plan is empty while the player swims,** and F-25c4fp counts it as standing with no step. It asks for ground under the player and for no step in the plan, not whether a task is under way.

**3. The move waits for the swim to end, and then has the turn before the way out.** That is why the shore three blocks off isn't taken.

**4. After it the dry cell stays given up** until it stands dry on another. At the end the nearest shore it had seen was some 40 blocks off, over the 32 it looks.

**The same test stands in `SeenShore.choose`** for the shore it swims for: asked again from no nearer, given up. It did nothing here: **not one swim to a shore it saw was ever begun by this player.** The 66 "swims for the shore seen" lines are offers, made while another swim ran.

## The questions

- **Is it F-25c4eo11's fault out in the open?** No. There a walk is refused at a bank, over and over. Here no swim was refused. The bank was reached twice.
- **What did it know and no longer ask for?** The dry ground it had stood on, 57 blocks off at the end, given up as above. The shores it saw were not given up: they were out of sight. `SeenShore` keeps only what it gave up, not what it saw.
- **How long is a shore given up?** Until it stands dry, dies or respawns, or 16 others have been given up since. The dry cell: until it stands on another, dies or leaves the world. Neither has a time.
- **What would a person do?** Climb out at the shore three blocks off. And later swim back the way they came.

## How often

Forty games ([afloat.py](f25c4if/afloat.py), [early.py](f25c4if/early.py)):

| | |
|---|---|
| Swims back to dry ground set out | 57 |
| got there | 47 |
| blocked; cut for a mob | 9; 1 |
| F-25c4fp's move said while such a swim was on | **2,** both here |
| the move elsewhere the very next task after it | 3: these two, and e40c20's 31102026 Sol, whose dry cell was a block or three from it in its pit |
| **Afloat with nothing to ask for, by turns "up for air" and "waiting", a minute or more** | **37.2 minutes here; none other at sea** |

- e40c20's 31102026 Sol has the same two lines for 165 minutes at 276, 19, 310, in a pit under ground. That is one of the six long stands of e40c20, not this.
- **F-25c4fp's 183 moves in the forty games: 5 were said with another task still under way,** 3 of them here. So the rule is right nearly always, and the hole is narrow.
- That the empty plan follows so seldom from a swim back (4 of 57) is because most are asked again only once the player has got nearer. I haven't looked at what decides it.

**The lead's mark:** 25 minutes or more over the thirty games beside this one an outline, under 10 one case, and only if the mend is small. **Found: 0. The mend is small.**

## The mend, outlined (no code)

1. **`DryMemory` and `SeenShore`: no giving up while the swim is under way.** `setOut` notes that it is; the task's end takes that back. Between them the same cell is answered. Then the plan has its step, F-25c4fp has nothing to count, and at the swim's end the way out has the turn: `surface`'s own look for dry ground within 16. The rule against loops stays as it is, asked from the swim's end on.
2. **Not needed with it, and not proposed:** a change to F-25c4fp, a wider look, or a memory of shores seen.

**Cases, proposed, STAGED:** a basin 60 across, the player set down 40 from the ledge it has stood on, no pickaxe: out within 1,200 ticks. It must be made to be asked again before it has got nearer, or main won't be red. Guard: the loop M-06m3 was made against, a dry cell it can't get to, still given up after one swim.

**What it is worth:** one seed's game in forty. By the table 31102026 would be at 21.0 minutes without it.

## What this can't tell

- Ticks are read off the nearest console line, some to a hundred.
- That the dry cell is given up on the first asking after `setOut` is read from the code and from the goal line that follows in the same moment; no line says it.
- Why the player's first way led home over the sea with no pickaxe isn't read.
