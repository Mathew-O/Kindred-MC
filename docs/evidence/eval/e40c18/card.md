# Probe card: e40c18, a measuring batch

**Written by Claude (RUNNER 2) on 2026-12-27, before the games began.** Every mark is the one on its row's own page as it stands on the launch commit. None moves once a game has started.

**This batch measures; it does not count for the bar** (the lead). By STRONGHOLD's read of e40c17 ([every stuck window](../stuck-by-change/e40c17-spells.md)), with every row then in hand working wholly 2 games of 10 would still be under 24 minutes, the mean 30. The exit table is told as always.

| | |
| --- | --- |
| **Build** | **`b81e971b4cc03804cbe060a95e612287d45f6b74`: main with train 86 (`1fab15e93`) plus F-25c4hm1's log line (log only),** #1160's head. No decision reads that line, so its games are main's games (the lead). Its `junit` and `support` green before the start |
| In it, new since e40c17 | trains 83 to 86. **Play:** F-22c215 step 1 (a player no longer knows of gravel it has not seen: an advantage the batches before had), F-22c219, F-22c221, F-22c226, F-22c228, F-22c229, F-22c233, F-25c4bi2, F-25c4eo2 part 3, F-25c4eo3, F-25c4eo5, F-25c4fp, F-25c4ft, F-25c4gv, F-25c4gy, F-25c4gz, F-25c4hc, F-25c4hd, F-25c4he, F-25c6i22, F-25c6i23, F-25c6i27, F-25c6k33, F-25c6k35, F-25c6k40, F-25c6n31, F-25c6n32. **Taken out:** F-25c4gg. **Lines only:** F-25c4hg, F-25c6k41, F-25c4hm1 |
| **Not in it** | F-25c4ea1's clock left running, F-25c4ea2, F-25c4ea5, F-25c4eo6, F-25c6k24c, F-25c6k45, F-25c6k48, F-22c235 |
| Seeds | 101, 202, 20261030, 303, 31102026, 404, 505, 606, 707, 8675309 |
| Length, scenario | 288,000 ticks; `goal=dragon; ticks=288000; cap=24`; no key |
| Played on | GitHub's runners, ten jobs |
| Beside it | [e40c17](../e40c17/notes.md), and e40c16's arm A where a mark goes over more than ten games. Other builds, so a difference is told and not judged, but where a row's mark names a before |
| Stop rule | none on results. A game cut short is no figure; one cut by a lost machine is started again once, and both runs are named. Nothing is read before all ten are in, but **a player blocked for good is told at once** |

## The exit table

| Bar | e40c17 |
| --- | --- |
| Stuck under 24 minutes on 7 of 10 seeds, four columns | 2; mean 67.9, median 44.5 (49.9 without a lost player's ticks) |
| Deaths a game hour, median 0.5 or less | 1.75; 70 deaths |
| First iron pickaxe, median under 30 min | 22.5 |
| Portals lit, 7 of 10 | 10 |

## Marks judged on these ten games

| Row | The count | Before | Mark, from its page |
| --- | --- | --- | --- |
| **[F-25c4bi2](../../F-25c4bi2.md)** | stuck windows on food with a full pack | 24 windows, 72 minutes in e40c17 | none: done. Two or more: it comes back. Beside it: at food 0 with its "nothing it may throw" line for five minutes or more |
| **[F-25c6k35](../../F-25c6k35.md)** | deaths against two or more at once, below ground, begun at 14 health or more | some 8 in ten games | 4 or fewer: done. 7 or more: it comes back. Between: twenty games |
| **[F-25c4eo5](../../F-25c4eo5.md)** | dives of four blocks or more from open water, by its page's count | 16 in 15 games | none: done. Three or more: it comes back. A player afloat on the spot under open sky over three minutes, twice or more: a row of its own |
| **[F-22c215](../../F-22c215.md)**, step 1 | walks to gravel or obsidian never seen | | 0: done. Any: it comes back. Beside it: portals lit and the median time to one against e40c16, every spell of a search for gravel. A second game that lights none for want of flint: a new row |
| **[F-25c4fp](../../F-25c4fp.md)** | minutes a game a player stands with no step, by its `live.py`, 200 ticks and more | 16.1 a game, median 10.3, in e40c16's twenty | 8.1 or fewer: done. 12.9 or more: it comes back. Between: pooled with the next ten |
| **[F-25c4ft](../../F-25c4ft.md)** | walls opened by its line, the share dead within 1,200 ticks | 7 of 330, 2.1%, by `openings.py` | 2.1% or less: done. 4.2% or more with three deaths or more: it comes back. Fewer than ten openings: not seen |
| **[F-25c4gz](../../F-25c4gz.md)** | a later life's minutes on "Climb … for logs" after its first step toward iron, by `climb_minutes.py` | 11.6 in e40c16's arm B | 5.8 or fewer: done. 9.3 or more: it comes back |
| **[F-25c4he](../../F-25c4he.md)** | later lives that ask for an iron chestplate and make one; lives with two pairs of boots | 17 of 39, 44%, in arm B; 7 of 29 in e40c17 | 60% or more and no second pair: done. 48% or less: it comes back |
| **[F-25c4hg](../../F-25c4hg.md)** | minutes of digging up by hand that a pillar would have spared, doubled to twenty games | 174.6 at most in twenty | 100 or more: an outline. Under 50: it rests |
| **[F-25c4eo7, F-25c4eo8](../../F-25c4eo7.md)** | stuck minutes a game of a player taken out of the water off its way again and again | | under 2: done. Over 5: a new row |
| **[F-25c6k41](../../F-25c6k35.md)** | spells of its line: an outmatched player presses on beside a mob that solid rock parts from it | not said before | ten or more: an outline. Fewer: it rests |

## Marks over more games, counted so far

| Row | Over | The count | Before | Mark, from its page |
| --- | --- | --- | --- | --- |
| **[F-25c4ea1](../../F-25c4ea1.md)** | twenty; e40c17 is the first ten | deaths a Nether visit: in under 18 with an empty bag, against in with food in the bag | e40c17: 6 of 13, 13 of 16 | the hungry at 1.5 times the fed or more: it comes back |
| **[F-22c233](../../F-22c233.md)** | twenty | players lost for good to a known state | 1 in e40c17 | none |
| **[F-25c4gy](../../F-25c4gy.md)** | twenty | shields, of the later lives sent for one at Prepare | 73 of 143, 51% | 62% or more: done. 51% or fewer: it comes out |
| **[F-25c6n31](../../F-25c6n31.md)** | twenty | crossings with no pickaxe, of the first 95 | 11 of 95 | 2 or fewer: done. 6 or more: it comes back |
| **[F-25c6n32](../../F-25c6n32.md)** | twenty | Nether deaths in lava with a foe on the player, all lives, by F-25c6n30's `lava.py` | 19 of 52 | 5 or fewer: done. More than 10: it comes back |
| **[F-25c6p18](../../F-25c6p18.md)** | ten with F-25c6n32 | Nether deaths, a cube the last after the player, not in lava or of its fire, 606's portal apart | | 4 or more: it opens again. Fewer: it rests for good |
| **[F-25c6i27](../../F-25c6i27.md)** | twenty | spells of blaze stops on such a step; the steps home count | | none with more than three: done. One with ten or more: back |
| **[F-25c6k40](../../F-25c6k40.md)** | thirty | a player that seals more than three times on the same two zombies at 14 health or more | | none; under three of its lines in the thirty is "not seen" |
| **[Fight first against two](../overworld-good-health.md)** | this and the next ten | the same count | 10 of 31 against 5 of 31, p 0.12 | p 0.05 or under: to the lead |

## To list by game, no mark of this card

**Five counts by one script,** STRONGHOLD's `five_counts.py` (branch `claude/five-counts-1227`), run here on the three batches before with the same result as STRONGHOLD's own. Their rules are in its head.

| | e40c17 | e40c16 A | e40c16 B |
| --- | --- | --- | --- |
| **F-25c4hh:** look for food and the way back by turns, stuck minutes | 33.0 | 0 | 11.9 |
| **F-25c4ea5:** held for food by night, minutes, begun deep; near the surface | 53.1; 59.2 | 39.7; 34.3 | 73.1; 19.6 |
| **F-25c4hn:** the furnace set down and taken up unused, times; most by one player | 151; 123 | 908; 193 | 93; 93 |
| **F-25c6k49:** rests behind the wall by day under 18 food, minutes | 8.8 | 8.0 | 8.7 |
| **F-25c6p9:** the same hoglin given up again | 11 | 0 | 21 |

- **F-25c4hh rests; 10 minutes or more over two games brings it back.** The script counts every window with two such turns. STRONGHOLD left three of e40c17's out by hand, their main cause another row's, and has 24.0. So each window found here is read before it counts.
- **Held by night: 53.1 is the before of F-25c4ea5's mark.** On and off the clock.
- No line shows the pack, so "with gold in it" and "nothing to eat" are not in the counts. The hoglin is told by place and time.

- **F-25c6k48:** stuck stays with 20 turns or more of "its own way back" to a daylight cell at most one higher, by REFACTOR's `f25c6k48/turns.py` (branch `claude/f25c6k48-own-way-back-1227`). e40c17: 5 stays, 15.0 minutes, 3 games; e40c16 A 4 and 12.0, B 5 and 25.7. F-25c6k33 is in this build and this rule is not, so its figure here is the before.
- **F-25c6i30:** deaths by one way out of the Nether, by MODES' `nether-company/exits.py` (branch `claude/movement-1227-fortress-stages`) over e40c17 and this batch: is there a second game with 3 or more within 16 blocks and 200 ticks of one?
- **F-25c4ea2:** its `raw.py` and `cap.py`, the reading before its change. e40c17: some 425 to 500 points that fit.
- **F-25c4ho:** waits behind the wall with food in the bag and no bite, and the deaths after, by LOOPS' `holes.py` (branch `claude/f25c4ea2-cook-first-build-1227`).
- **F-25c4hk:** frames let go with 6 or more obsidian cast, by CI SPEED's rule in `slow-work/frames.py` (branch `claude/f25c4du2-ore-over-frame-1227`).
- **F-25c4hn:** furnaces set down and taken up empty, with gold in the bag where a recording shows it. **F-25c6p9:** hoglins given up more than twice by one player.
- **F-25c4hm1:** its lines, why a tree in sight was left uncut, by reason and game
- **A blaze hanging over a player that hops under it and lands no blow,** known on this main and older than train 85: blaze fights ended "The fight broke off" with no "fight: N hits" line before it, and the deaths by that blaze within 1,200 ticks.
- **Back to the same ore again:** walks "to iron ore it saw", one ore 7 times or more. 9 minutes, two games in e40c17 (F-25c4hj).
- How long F-25c4gt holds, and what the open holds do.
- F-25c4ge1's nights and F-25c6n27's magma stops again. Their marks, and two more that were due on earlier games: [late-marks.md](late-marks.md).
- F-22c226's line at the start of each game, all heights.
- Deaths by world and life; the longest stays, each by its goal lines from first to last.
- Lines of the rows open till a full game shows them: F-25c4gv, F-25c4gq, F-25c6k25, F-25c6p14.

## Read with

`after-train/page.py`, `e40c15/{causes,counts}.py`, `e40c16/{again,held,open_holds,nights}.py`, `e40c17/{marks,climbs,armour_iron,makings}.py`, `deaths-reached/scripts/{reach,kit}.py`, `nether-deaths/scripts/figures.py`, `tools/eval/{unclocked_stays,kit_plates}.py`, and the rows' own scripts. `stuck-by-change/five_counts.py`. What has no script yet gets one here, checked on e40c17 first.
