# F-25c4fm — In the flooded cave it circles between two steps on its way to the portal

Closed 2026-12-27: answered by [F-35c3](F-35c3.md), on main since train 77 (2dd9f2885); its four cases stay as guards, tests only. Filed by Claude (STRONGHOLD), at the lead's word; the reds found and counted by CI GREEN. No code. After [F-25c4fl](F-25c4fl.md).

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

**Minutes in e40c14's ten games** (`tools/stuck/circles.py`, on the branch `claude/circle-count-1226`):

| | circles | player-minutes |
| --- | --- | --- |
| all | 1,007 | 241.8 |
| ending under 16 blocks from their start | 941 | 203.0 |
| of these, a minute or more | 38 | 96.6 |
| of the 203: in a listed stuck spell / latched, by estimate / in neither official figure | | 24.4 / 70.9 / 107.8 |

A climb "by hand" is a wait to the leg's clock, so the circle hides part of its own time. None of this is what a mend would win back.

**How the 38 long ones ended.** 35 were bare-handed, in eight stays of seven players. None ended at the portal without a pickaxe, none in a death. Six stays got on, each once it had a pickaxe: three from makings it carried (F-25c4fz), three from logs above. Two lasted to the game's end.

## The change, as agreed with the lead, and withdrawn

**Not built into main.** F-35c2 and F-35c3 end the circle by their own way and met the bar set for it (below), so by the lead's word none of this code is taken.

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

## How it ended: F-35c3

By the lead's word the row closes as answered by F-35c2 and F-35c3, with a tests-only pull request of the four cases once they are on
main. Criteria 5 and 6 above were for the withdrawn code; what was played of them on theirs is given here.

**The four cases, STAGED** (`NativeWalkOrClimbGameTests`), 5,000 ticks each. F-35c3 at e0fbae7c2 (its counted code d23257f1b, docs after
it), forty plays; main at 567aef3e7, ten. "Changes" is how often the player's goal goes over between the climb and the portal.

| Case | F-35c3: passed | ticks | changes, most | Main: passed | ticks, passes | changes, most, passes |
| --- | --- | --- | --- | --- | --- | --- |
| Walk refused (Tunneller) | 40 of 40 | 948 to 976 | 0 | 10 of 10 | 1,447 to 2,206 | 452 |
| Bare below (Barehand) | 40 of 40 | 1,196 to 1,225 | 2 | 10 of 10 | 1,416 to 2,455 | 486 |
| No gain (Walled) | 40 of 40 | 521 to 547 | 1 | **6 of 10** | 4,440 to 4,914 | 585 |
| Opens it (Opener) | 40 of 40 | 457 to 473 | 0 | 10 of 10 | 483 to 1,536 | 232 |

- **Criteria 1 and 2 are not met as written:** main was to be red in at least 7 of 10, and it passes both every time. It circles there, by
  the changes, but gets through in time. The cases assert only the end, so for these two a pass does not show that the circle is gone;
  the changes in the log do.
- **Walled shows the fault by its result:** main's four reds stood in the pocket after 5,000 ticks with 556 to 754 changes.
- Barehand comes through its portal, by hand, in all forty and not out under the sky; the case takes either.

**The two kept moments of e40c14,** ten plays a side on F-35c2/c3 as it stood then (b603cc775, with F-25c4fz), no deaths on either side:
- 20261030 Echo (`Echo-208800`; run 51914880756): 2 changes in every play; main 86 to 161, median 111.
- 202 Sol (`Sol-128560`), its wood in its pack (run 51919032562): out in 634 to 641 ticks, 1 change in every play. Main without F-25c4fz
  (run 51905070161): 704 to 804 changes, stuck the whole 3,600 ticks. With its wood taken out it never gets to its portal walk on
  either side, so that play says nothing.

**Which go into CI,** by the lead's word after the count: *no gain*, which main fails, and *walk refused* with a bar on its changes, at most 10.
That bar is set after the count: F-35c3 made none in its forty plays, main 288 to 452 in its ten. The other two are kept in
`NativeWalkOrClimbApartGameTests`, in no suite (`tools/run-apart.sh`).

**On main with F-35c3 in it** (2dd9f2885, 2026-12-27): all four cases three times over, 4 of 4 each time.

The flooded cave's reds were kept under this row's name until F-35c3 was on main. It is; CI GREEN counts them again, and a red that is
left gets a row of its own.
