# E-40p: does the newer build think slower? One kept world, both builds in turn

Date: 2026-12-22
Agent / branch: Claude (CI SPEED), `claude/ci-speed-1222-e40-probe`, at the lead's word
Status: the newer build is slower, by the criterion; which train did it is being found

## Why
- Ten seeds on GitHub's runners, both builds (e40c11r `97a9e8f`, run 51127114118; e40c12r `6927f5d`, run 51097414666). **The only two seeds that ran on the same CPU for both builds point opposite ways:** 707, 1,112 µs a thinking slice on the older and 309 on the newer; 8675309, 335 and 1,834. So what happens in a run moves this number more than the builds do.
- Over all ten, the newer build's median is 492 µs against 289, 1.7 times, and it is the slower in 8 of 10 seeds. That does not settle it.
- It matters to one decision: the owner's month-long server, where many players share the same thinking time.

## What is run
- **The world:** e40c11r's seed 8675309 as its run left it at tick 288,000 (artifact `e40-world-8675309-1`): Echo in the Nether looking for a fortress, Kindred and Sol preparing for the End. It has the widest gap of the same-CPU pairs with the newer build the slower. A copy of it, checked by its digest, starts every run.
- **The builds:** each batch's own jar (sha256 `7310450637dc…` old, `4932ff0874b2…` new).
- **Six runs, old, new, old, new, old, new,** one server at a time in a session's container with nothing else running, 72,000 ticks each, sprinting, no model, the same scenario line for both.
- **Measured:** thinking time over slices, from the "thinking at tick" lines of the whole run: mean µs a slice, and the share of slices refused for time beside it.
- `run.py` refuses a kept world on another build than its own, since a stage world's progress must be earned by one build. That guard is set aside here in a script outside the tree: this measures time, and nothing the players reach in it counts as progress.

## Criterion (the lead's, before any run)
**The newer build counts as slower only if both hold:** its median over its three runs is at least 1.3 times the older one's, **and** in all three pairs, taken in order, it is the slower.
- **If it is:** where the time goes (which search, on which kind of ask) is brought to the lead before anything is changed.
- **If it is not:** closed, and not asked again.
- A run cut short is reported and that run made again whole. A short trial before the first run checks only that both builds start the world and go on; it is not counted.

## Result (2026-12-22): slower
| Pair | Older, µs a slice (refused for time) | Newer | Times as long |
|---|---|---|---|
| 1 | 297 (0.5%) | 1,078 (4.7%) | 3.6 |
| 2 | 314 (0.9%) | 1,556 (6.2%) | 5.0 |
| 3 | 355 (1.3%) | 1,206 (7.2%) | 3.4 |
| Median | 314 | 1,206 | 3.8 |

**Both parts of the criterion hold.** Every run went its whole 72,000 ticks, about 100,000 slices each.

**Against a 50 ms tick,** three players together, over each ten game minutes (12,000 ticks) the console reports:
- **Older:** 0.4 to 0.7 ms a tick. **Newer:** 0.6 to 4.2 ms, 8% of a tick at its worst.
- **Ticks over 50 ms, all the server's work:** 42, 32 and 50 of some 72,000 a run on the older; 900, 1,970 and 1,011 on the newer.

**Whether it grows:** not shown either way. Over the hour the newer build's cost fell in run 1 (1,171 to 382 µs), went up and down in run 2, and rose in run 3 (833 to 1,600).

**Limits:** one world, one kind of start, a container of 4 cores, sprinting. Light work (git, small unit tests, reading GitHub) went on beside some of the runs, on both builds; the gap is far larger than what that moved.

## Which train: how it is searched (written before its first run)
- Seven trains lie between the two builds: 47, 48b, 49, 50, 51b, 52 and 53b (the newer build itself). The range is halved, train 50 first.
- **Each step is one pair:** the older build and the train's build from the same kept world, 36,000 ticks each. In that stretch the older build stood at 406 µs or less in every window, and the newer at 833 or more.
- **Read as:** slow at twice its pair's older build or more, not slow under 1.3 times, and anything between is run again as a new pair.
