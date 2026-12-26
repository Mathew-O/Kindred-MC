# F-25c4fm — In the flooded cave it circles between two steps on its way to the portal

In progress 2026-12-26 (read and outlined; criteria below, no code). Filed by Claude (STRONGHOLD), at the lead's word; the reds found and counted by CI GREEN. No code. After [F-25c4fl](F-25c4fl.md).

`NativeDeepWalkGameTests.outOfAFloodedCaveItComesOverToThePortalFarBelow`. The Caver goes to and fro between "Climb to find another way" and "Make a way to the portal", 63 to 221 and 159 to 254 step changes a
run with [F-25c4eo](F-25c4eo.md)'s changes in, 110 to 127 and 261 to 324 without. The table is on that page.

- **Without them** every run climbs to Y 95 to 103 on the way, passes and reds alike, and has some 650 to 1,250 of its 5,000 ticks to spare when it passes.
- **With them** none of 26 went above Y 39, and each had over 2,000 to spare.

**To settle first:** what the step changes cost in ticks. If he is through in 2,000 and the circling is 200 of them, it can rest.

**The same to and fro in a long run** (found by REFACTOR in CI SPEED's R1 on 707's kept world, `707-shaft/consoles/longR1.txt.gz` on `claude/corpus-data-707-shaft-1223`): Sol, at -5, 57 to 58, 62, right over its portal, from
about tick 9,370 to the end at 24,000. By the goal lines some 5,800 ticks on the walk, 3,700 on "step up" and 2,000 on the made way. How it got there is F-25c6k24's. CI SPEED still has the world, if the pit is wanted as a scene.

## Read 2026-12-26: what alternates, and why

Claude (STRONGHOLD), claude/f25c4fm-circle-1226, on F-25c4eo's and F-25c4fl's branches and [F-25c4fz](F-25c4fz.md).

**Two proposals, swapped each time the plan is asked,** every few ticks, not when a step ends: the walk to the portal or the made way (`StrongholdLeg.enterPortal`), and "no way on from here - Climb to find another way" (`PortalRunCampaign`, when every step is refused).

**One mark, `portalWalkFrom`, moved by asking.** An ask that names the walk sets it; the next reads it as "stalled" and clears it, whatever became of the walk. So the asks go walk, made way, walk, made way, also while a dig is still running. One of each pair gives nothing, and that turn is the climb's:
- **with a pickaxe,** the walk's: refused and set aside for 1,200 ticks (`cave20-3` run 4 of count 51887393812: 65.6 blocks across at its nearest in 5,000 ticks, one dig up and one along by turns);
- **bare-handed,** mostly the made way's. Read from the goal lines and the code; no line says that the made way came back empty.

**Minutes in e40c14's ten games** (`tools/stuck/circles.py`):

| | circles | player-minutes |
| --- | --- | --- |
| all | 1,007 | 241.8 |
| ending under 16 blocks from their start | 941 | 203.0 |
| of these, a minute or more | 38 | 96.6 |
| of the 203: in a listed stuck spell / latched, by estimate / in neither official figure | | 24.4 / 70.9 / 107.8 |

A climb "by hand" is a wait to the leg's clock, so the circle hides part of its own time. None of this is what a mend would win back.

**How the 38 long ones ended.** 35 were bare-handed, in eight stays of seven players. None ended at the portal without a pickaxe, none in a death. Six stays got on, each once it had a pickaxe: three from makings it carried (F-25c4fz), three from logs above. Two lasted to the game's end.

## The change, as agreed with the lead

1. **The mark moves on outcomes.** A portal step given stays the answer till it ends. Stalled is judged once, as the walk ends or is refused. What comes before it still cuts in (defence, food, night, water, lava); a step cut off so has not ended, is given again, and is not judged stalled.
2. **With a pickaxe, a refused walk's turn goes to the made way.** Twice no nearer after its step has ended, or with nothing to give, the climb holds.
3. **With no pickaxe and no makings, in the Overworld,** the climb holds from the first refusal, to the sky and then to logs; the made way is not asked. A walk that has a way is still taken.
4. **The walk is asked again** 8 blocks from where it was refused, out under the sky, with a pickaxe since, or once the made way's cuts have changed the ground it was refused over. The climb's own cuts do not count: it would open the walk at every block it clears.
   **8 is a choice, not a reading:** in the logs the next walk that completes is a median 1.4 blocks from the refusal (451 of them), because the climb's step makes it possible again and it goes back down.
5. If the climb gives nothing either, everything is asked afresh. One line a spell: which of the three holds, and why the others were passed over.

## Criteria, before any code or counted play

All cases STAGED. "Before" is this branch without the change, F-25c4fz in it.

1. **WALK REFUSED** (in rock, a pickaxe, the walk refused): red at least 7 of 10 before; 40 of 40 with it.
2. **BARE BELOW** (no pickaxe, no makings, in a pocket under its portal's height, climbing out the way): red at least 7 of 10 before; 40 of 40 with it.
3. **NO GAIN** (a made way that brings it no nearer): the climb still wins; at least 19 of 20, and no worse than before.
4. **OPENS IT** (the walk refused, the made way opens it within ten blocks): through, not up; 40 of 40.
5. **202 Sol's and 20261030 Echo's own ground** (`Sol-128560`, `Echo-208800`, on a throwaway branch): switches between climb and portal down to a quarter or less, and no more deaths. `Sol-128560` is to be played without F-25c4fz's makings in its pack, or that change ends its circle first.
6. The flooded cave x20, no spot over its bar; the classes x3; one gate.

What each case asks in blocks and ticks is put here with its fixture, before it is counted.
