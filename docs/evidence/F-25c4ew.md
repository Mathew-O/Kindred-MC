# F-25c4ew — Gravel or sand come down round its feet, its eyes clear: it digs itself out

Date: 2026-12-23
Agent / branch: Claude (CI SPEED), `claude/ci-speed-1223-feet-in-gravel`, at the lead's word
Status: counted, every bar met; its gate passed (LOOPS's reading of the run's files; the run's own verdict page not out yet)

## Why
A player digs the gravel ahead, walks in, and the block above comes down round its feet. Its head is clear, so it does not suffocate, and nothing told it that it was stuck.

- `digOut` asked only whether its EYES were in a block (`isInsideWall`).
- No walk leaves a filled cell. Each was refused: "No route from … its middle in 112, 34, 182 at Block{minecraft:gravel}".
- The route planner does not look at the cell it starts from, so it went on giving one-cell walks. Refused again and again, they were set aside, and the goal fell to "waiting for a feasible step".

**Seen live:** e40c14's seed 303, below: 88 minutes, to the end of the game. First found on 8675309's kept world (F-25c6k1b's runs, `2fc0e752`): Sol stood **3,601 ticks at 112, 34, 182 and 2,431 at 112, 35, 179**, 1,117 walks "to the wall" refused.

## What it's worth
Stays of 400 ticks or more in gravel or sand, from the same log line, first refused walk to last, in the 24 whole games of e40c12 (10 seeds) and e40c13 (14):

| Batch, seed | Player | Where | Block | Ticks |
|---|---|---|---|---|
| e40c13, 707 | Kindred | 86, 42, 26 | gravel | 6,619 |
| e40c13, 31102026 | Kindred | 132, 62, 318 | sand | 2,927 |
| e40c12, 20261030 | Kindred | 61, 93, 33 | gravel | 1,267 |
| e40c13, 606 | Echo | 323, 34, -73 | gravel | 721 |
| e40c13, 31102026 | Sol | 17, 62, 155 | sand | 693 |
| e40c12, 202 | Sol | -86, 67, 2 | gravel | 628 |
| e40c13, 707 | Sol | -4, 51, -85 | gravel | 416 |

About 13,300 ticks in all: **11 player-minutes in 24 games**. A player that left the cell and came back to it is counted for the time between as well, so this is the most it can be. The same line is to be counted in e40c14 and later.

**e40c14** (`7e487ead`, ten seeds, without this change; run 51222108962), the same line:

| Seed | Player | Where | Block | Ticks | Refused walks |
|---|---|---|---|---|---|
| **303** | **Sol** | -87, 23, 67 | gravel | **105,672**, from 182,484 to the game's end | **26,346** |

On 303 no two refused walks were more than 600 ticks apart: one stay of 88 minutes, more than a third of the game, nearly all of it on "Climb to find another way: to the wall". Two more cells had 400 ticks or more between their first refused walk and their last (8675309 at -137, 81, -50: 10,689 ticks, 31 refusals; 606 at 224, 57, -40: 6,821, 11). So few in all that time is not this fault, and they are **left out of the count** (the lead).

## The change
Feet in a full block, on the ground, its eyes clear, the block one it may break and has the tool for: that block is dug ("Dig its feet out at …"). Slabs, farmland, soul sand and the like are not full blocks and are left alone.

**Where it ranks.** With the rest of `digOut`, before a fight. By hand on dry ground gravel takes 18 ticks and sand 15, under a second. Under water by hand, five times that: 90 and 75, four and a half seconds. Any other full block needs the tool that harvests it: stone with a wooden pickaxe 23 ticks, deepslate 45. These are worked out from the blocks' hardness, not measured.

## Criteria (the lead's, before any counted run)
- **STAGED** (`NativeFeetInGravelGameTests`: off the cell's middle, as Sol stood, and at the middle), each: main fails at least 7 of 10, the branch passes at least 19 of 20.
- **Three classes ×3** on the branch: `NativeFallingColumnGameTests`, `NativeWallInWaterGameTests`, `NativeGravelTunnelGameTests`.
- **Then the gate.** "Dig its feet out" in a goal line is the marker: a flagged scene without it is cleared.

## Development runs (not counted; a session's container)
Main's code (`23cf683f`): both players still in the gravel after 600 ticks, one run. With the change: both out, and the three classes pass, one run.

## Counted runs (2026-12-23, run 51229161659)
On `6857027a`, and main at `2803b8ce` beside it. Every bar met.

| Case | Main | This branch |
|---|---|---|
| Gravel round its feet, off the cell's middle | 0 of 10 | 20 of 20 |
| Gravel round its feet, at the middle | 0 of 10 | 20 of 20 |
| The three classes beside it (six cases) | not asked for | 3 of 3 each |

## The gate (run 51240689339, on `28930e8f`; read by LOOPS from its files with main's `paired.py`; the run's own verdict page not out yet)
Three whole-corpus runs a side: 385 failures in 488 scenes over the branch's three, 394 over main's, p 0.76 (LOOPS's count). "Dig its feet out at": 23, 24 and 16 lines on the branch's side, none on main's.

| Rule | It stops at | This gate |
|---|---|---|
| All scenes together | p 0.03 | 128.3 failing a run against 131.3 on main, p 0.76 |
| One kind of death more often, corrected | p 0.02 | the lowest is fire, 10 against 6, p 0.80 |
| One scene alone, ten a side (eleven scenes) | p 0.01 | none stops it |

**One scene read and cleared:** `factions-110-d5057a4-110-kindred-263604` alone failed 8 of 10 against main's 4 (p 0.085), all fights with zombies or
skeletons. "Dig its feet out" is in none of its ten runs, nor in any of the other ten scenes' runs alone.

**A pass means no broad harm, and nothing more.**

**One death read:** `f29e-on-1394473968-echo-28457`, branch run 1.

| Tick | What happened |
|---|---|
| before ~8,343 | 4 health; "Climb toward the surface for food": three cells dug beside it, then "let what falls settle". Gravel comes down on it |
| ~8,343 | "Dig its feet out" is chosen, its head is covered in the same moment, and "Dig out of the wall" takes over |
| ~8,366 | its head dug free; "Dig its feet out" again; the next gravel covers its head: "native_break CANCELLED: Stuck in a wall; dig out first", and the head's dig begins |
| 8,382 | suffocated, on "Dig out of the wall" |

The gravel fell before this change did anything. No dig of its feet was finished, and each was dropped as soon as its head was covered, so it kept no time from the head. In the other five runs, main's three among them, no gravel fell on that player and the scene passed.

## Not covered
- **Bamboo:** e40c12's 404 Kindred, 5,282 ticks at 78, 62, -216, every walk to its portal refused. Bamboo is not a full block. It gets its own row if e40c14 shows it again.
