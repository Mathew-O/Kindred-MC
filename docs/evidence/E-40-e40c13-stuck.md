# E-40 — what e40c13's official stuck minutes were made of

Date: 2026-12-22
Agent / branch: Claude (REFACTOR), at the lead's word; `claude/e40c13-stuck-table-1222`
Batch: e40c13, ten seeds on GitHub's runners, main 2fc0e752 (train 59), run 51159588607
Status: complete (a read of the consoles and the game's own replays; no code)

## 1. The table

1,242.0 official stuck minutes in ten games (three for each spell listed, and every latched tick), against e40c12r's 1,714.7.

| What held it | Minutes | Share | Who |
|---|---|---|---|
| No pickaxe, over its portal: every dig refused, "cannot break" | 314.9 | 25.4% | 404 Sol 130, 20261030 Sol 92, 101 Kindred 53, 303 Kindred 32, 31102026 Sol 7 |
| No pickaxe, below ground, far from its portal | 272.4 | 21.9% | 101 Sol 123, 606 Echo 84, 404 Echo 43, 20261030 Echo 15, three others 3 each |
| Over its portal in or by water: digs refused for liquid | 209.2 | 16.8% | 505 Echo 76, 505 Kindred 69, 606 Kindred 61, 303 Kindred 3 |
| Has a pickaxe, its walk to a deep portal gets no nearer | 149.0 | 12.0% | 505 Sol 143, 20261030 Sol 3, 31102026 Kindred 3 |
| Prepare: no pickaxe, sword, food or logs to be had | 85.1 | 6.8% | 707 Echo 28, 8675309 Echo 12, others |
| The Iron stage: ore, coal, the furnace, a table | 54.0 | 4.3% | 8675309 Echo 15, others |
| At its portal's level, its ways in spent (F-25c6k18) | 46.2 | 3.7% | 404 Kindred |
| Looking for the fortress or its blazes | 45.0 | 3.6% | 606 Kindred 30, on one spot; 303 Echo 12 |
| Casting the frame, or lava for it | 27.0 | 2.2% | 606 Kindred 12, 202 Echo 6 |
| Wood: no logs, or no way up to them | 18.0 | 1.4% | 31102026 Echo 9, 202 Echo 6, 101 Echo 3 |
| "Back through the portal for food": the walk refused, too far for one route | 18.0 | 1.4% | 303 Echo 12, 303 Sol 6 |
| One-offs | 3.3 | 0.3% | |
| *Not in the official figure:* "Get out of the water: to dry ground", over and over | 341 | | 606 Sol 228, 707 Kindred 53 and 38, 8675309 Kindred 22 |
| *Not in the official figure:* "Fight creeper", over and over | 198 | | 8675309 Sol |

The last two rows are RUNNER 2's: five long stays, one step refused over and over, that the stuck watchdog did not count (`e40c13/long-stays/unseen-by-the-stuck-figure.txt` on `claude/corpus-data-e40c13-consoles-1222`, 74237c0f). 3 of 606 Sol's 228 minutes are in the official figure, under the Iron stage. With them the time lost is about 1,777 minutes, so it did not fall against e40c12r's 1,714.7, which has no such stay.

By seed, official minutes: 101 182.1, 202 24.0, 303 74.6, 404 224.9, 505 303.1, 606 198.6, 707 43.1, 8675309 42.4, 20261030 112.8, 31102026 36.4.

## 2. How it is cut, for e40c14 to be cut the same

- A spell goes by its goal in the 3,600 ticks before it, or with no console clock for it, by its own replay's stage.
- Latched minutes go to the group of that player's stalled leg. All but 16 of 933 are the walk to a portal.
- Three things split that walk: a pickaxe held or not (the replay's pack); over the portal, within about 12 across, or further; and liquid in the dig's refusals. Liquid on some side goes to the water group, with or without a pickaxe.
- The hand-made choices are listed in `tools/stuck/e40c13_table.py`; the goals come from `tools/stuck/goals.py`.

**Not cut as e40c12r was.** There "worn out over its portal" (783) and "no pickaxe by its portal" (160) were told apart by whether the dig had been begun; here they are one group over the portal, and "far from it" is new. "Beside its own portal, the walk in refused" (212) has none here. "Below ground with no tool, no portal in play" (81) would be Wood here. So only the totals, and the water group, compare line by line.

## 3. What open changes would take

- **F-25c6k6 (#855):** at most the 314.9. Only 404 Sol's 130 can be pointed to: it held two logs and 30 sticks, so a stone pickaxe is made there. The others held one plank or none and would first have had to find wood.
- **F-25c6k5 (#847):** aimed at the 149.0. Not at the 272.4: those players have the same far walk but nothing to dig with at its end.
- **F-25c6k16 (#841):** aimed at the 272.4; CI SPEED reads which of them it would have ended.

None of these is a forecast.

## 4. F-25c6k4 on this batch

Thirteen dry starts were chosen (606 Kindred 12, 505 Kindred 1) and no dig was begun from one.

- Seven of 606's ended "another step, FOLLOW_UP": an errand is offered ahead of the walk back, and nothing holds it before the dig begins.
- Three came to the start and had all four sides refused: ten for liquid under the step or by the landing, two for want of a tool. The start is the nearest dry cell to the portal, so it is the waterline.

To be fixed as F-25c6k4b.

## 5. Also counted

- 303: `native_goto` refused "Back through the portal for food" 24,802 times, "Goto target is too far for one route". With MODES.
- F-25c6j2's refusal, "its last to the wall came from there with no step up" (F-25c6j2a): at most about 25 minutes in ten games, by the distinct seconds that carry it; 23 are 505 Echo's, in the water group.
