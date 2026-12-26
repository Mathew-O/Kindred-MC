# main-t73: why piglins killed 15 in 55 crossings

Date: 2026-12-26
Agent / branch: Claude (FACTIONS A), claude/t73-piglins-1226, at the lead's word
Status: a read; no code, no design

Batches, ten seeds each: e40c14 (run 51222108962), main-t72c (run 51928218500), main-t73 (run 51958795321). Deaths and stages come from `eval-result.json`; everything else comes from the consoles. Ticks are placed by the "thinking at tick N" lines, 12,000 ticks apart, so a tick read from a console is good to a few hundred ticks. The lead asked about three possible causes; the answer to each is below.

## 1. They live longer and meet more piglins: about half of the rise

| | e40c14 | main-t72c | main-t73 |
| --- | --- | --- | --- |
| Nether hours (a Fortress or Blaze-rods goal line, gaps capped at 600 ticks) | 6.8 | 7.6 | 10.8 |
| Piglin deaths (JSON; a lava death "to escape Piglin" counts) | 5 | 4 | 15 |
| Piglin deaths per Nether hour | 0.7 | 0.5 | 1.4 |
| Other Nether deaths per Nether hour | 4.1 | 4.1 | 2.5 |
| 600-tick windows with a line naming a piglin (a meeting) | 195 | 149 | 223 |
| Piglin deaths per 100 meetings | 2.6 | 2.7 | 6.7 |

- **Players in main-t73 survive the Nether's other dangers longer.** Other Nether deaths per hour fell from 4.1 to 2.5, so each player spends more time near piglins.
- **Seed 8675309 is the clearest case.** In main-t72c, none of its players entered the Nether. In main-t73, two did, and they account for 6 of the 15 piglin deaths. Without that seed, main-t73 has 9 piglin deaths against main-t72c's 4.
- **Exposure explains only part of it.** Meetings rose by half (149 to 223), but deaths per meeting rose 2.5 times (2.7 to 6.7 per 100).

**Two things are new in the deaths themselves:**
- **Crossbows.** 6 of the 15 were "shot by Piglin", against none of the 9 in the two batches before.
- **No armour.** 10 of the 15 had armour 0 at death, against 5 of 9 before.

## 2. The hold has not gone quiet

These are the hold's lines per meeting (a 600-tick window with a piglin line):

| Row | main-t72c | main-t73 |
| --- | --- | --- |
| F-25c6p2 | 3.23 | 3.73 |
| F-25c6p1 | 0.48 | 0.28 |
| F-25c6p5 | 0.28 | 0.29 |
| F-25c6p4 | 0.14 | 0.25 |

- **F-25c6p2, the main hold, speaks a little more often per meeting, not less.**
- **F-25c6p1 speaks less** (0.48 to 0.28). It is a small row, and its fall cannot account for ten more deaths.

## 3. No new train-73 row takes over

This table counts how often each new row appears in the player's last 600 ticks before each of main-t73's 15 piglin deaths. It compares that with the 1,300 other 600-tick Nether windows, which exclude any window within 1,200 ticks of one of those deaths.

| Row | Before a piglin death | Other Nether windows |
| --- | --- | --- |
| F-25c6w1 | 0 of 15 | 4.2% |
| F-25c6n17 | 1 of 15 | 1.8% |
| F-25c6j3a | 0 of 15 | 0.0% |
| F-25c6i17c | 14 of 15 | 4.1% |
| F-25c4ev | 3 of 15 | 0.3% |
| F-25c6n12 | 0 of 15 | 5.2% |

- **F-25c6i17c is high only because it reports deaths.** It prints "no longer so: dead after N ticks" when its player dies, and that line accounts for the 14. Its "first:" action at the death was its own (walking to the portal for food) in 1 of the 15.
- **F-25c4ev is the only new row seen more often before a death.** It fired before 3 of the 15 (Echo, seed 20261030, tick 116823; Echo, seed 8675309, tick 190127; Sol, seed 8675309, tick 284774). In each, the player backed off along the ground from a piglin above or below it. It only fires near a piglin, so compare it with meetings: in main-t73 it appears in 1 meeting the player lived through and in 3 before a death. **Three deaths cannot account for a rise of eleven.**

The 15 deaths spread over six seeds:

| Seed | Deaths |
| --- | --- |
| 8675309 | 6 |
| 303 | 3 |
| 20261030 | 3 |
| 31102026 | 1 |
| 505 | 1 |
| 606 | 1 |

The player's last goal before death:
- **Backing off from or taking cover from a piglin or hoglin:** 9 of 15.
- **A fight:** 3 of 15 (Kindred, seed 505; Sol, seed 8675309, tick 99106; Echo, seed 8675309, tick 244758).
- **Walking or digging toward the portal for food:** 3 of 15 (Echo and Sol, seed 303; Echo, seed 8675309, tick 117224). Two of these had "No walkable route".

Cover that failed came up in 3 of the 15. All three were F-25c4eb, a train-72 row, refused because the player's own body or a piglin was in the way.

## Verdict

**Mostly the first cause, but not only.** Players live longer in the Nether, and one seed now crosses at all, so more meetings take place. On top of that, each meeting kills more often: 2.5 times as often. That increase is not explained by a quieter hold or by a new row taking over. Crossbow shots (6 of 15, against none before) and bare players (10 of 15 with no armour) are what is new. The next look is at the ranged piglin: why "Take cover" and "Back off" do not answer a crossbow. F-25c4ev's three cases are worth checking against the replays.
