# E-07e2 — the staged airborne-hoglin case (criteria first)

Date: 2026-12-22
Agent / branch: Claude (CI GREEN), `claude/ci-green-1222-edgeair`, at the lead's word. A fixture for NETHER LAVA's fix,
which closes E-07e2.
Build: main `e15023a3`
Status: criteria committed before the fixture. The fixture and main's ×10 come next.

## What it stages

This is E-07e2's scene: `NativeEdgeFightGameTests.aHoglinWithLavaAtThePlayersBackNeverThrowsItIn`.
- A 3-wide lava trench is behind the player, half a block from its edge.
- The player has a stone sword and full iron armour. A hoglin is in reach in front of it, and the fight is requested.
- Unlike the original, the scene is laid inside the test's own 8 by 8 plot, so its lava never outlives the test:
  - trench x 0..2;
  - player at x 3.5, z 3.5, facing east;
  - hoglin at x 5.3.

A test-only trace logs one line a tick, from the fight request to its end: on the ground or not, x and z from the
origin, velocity, hurt time, fall distance, and distance to the trench edge (x 3).

## Criteria (fixed before any run)

- **Pass:** the player is never in lava, and it is alive at the end. The end is the hoglin dead, or the tick limit (900)
  reached with both alive.
- **Fail:** the player is in lava at any tick, or dead.
- **Main:** run ×10 alone (`NativeEdgeFightAirborneGameTests` only, two CPU hogs on four cores, as before). For the
  bar, main must fail it at least 7 of 10. If it fails fewer, the count is reported as it is: a lower-rate fixture may
  serve as a guard, but not as the bar (the lead's word).
- **Reported for each failure:** from the trace, whether it was on the ground or airborne at the blow that carried it,
  its distance to the edge then, the distance carried, and the ticks from that blow to its first tick in lava.
- **Unchanged:** the original test.

## Main ×10 (2026-12-22 08:2x UTC): 0 of 10 failed (below the bar)

Load: two CPU hogs on four cores, as stated above; `NativeEdgeFightAirborneGameTests` alone; branch = main `e15023a3`
plus the fixture only. All 10 passed: the hoglin was killed, the player was alive, and it never touched lava. Each run
logged "Airedge fight: 6 hits, 6 critical".

What the trace shows, the same in all 10:
- The player walked off the edge on the ground in its first 9 to 13 ticks. In every run it reached 1.5 or more from the
  edge by tick 9 to 13. It was never airborne within 1.5 of the edge (0 airborne ticks there in all ten).
- The hoglin's first blow came at tick 59 to 95, with the player 2.3 to 4.7 from the edge. In 9 of the 11 blows that
  landed, the player was airborne. Two runs took no blow at all.
- So this staging never puts the blow on the player while it is airborne near the edge. The three main CI failures did:
  the hazard spell fired with "feet air" over the first trench column within about 1–2 s of the fight's start.

This fixture as staged is not the bar, and with 0 of 10 failing it is no guard either. Changes to its staging go to the
lead before the criteria are amended.

## Amended criteria (the lead's ruling, 2026-12-22, committed before either run)

The first staging is kept as it ran, with 0 of 10 recorded above. Two cases replace it as candidates. Both use the
geometry of the three CI failures: the hoglin 1.8 off ("fight starts with hoglin … 1.8 off" in all three), and the
player 0.5 from a 3-wide trench's edge, with a stone sword and iron armour. Load and method are unchanged: two CPU hogs on
four cores, the class alone, ×10 on main.

- **(a) Primed hoglin:** `aPrimedHoglinWithLavaAtThePlayersBackNeverThrowsItIn`. The hoglin has the player as its attack
  target from its spawn, so its first blow can come in the first second, while the player is still at the edge. The
  player chooses its own moves, including any jump for a critical, which is what NETHER LAVA's main fix (no jump for a
  critical with lava within the toss behind) governs. If main fails it at least 7 of 10, (a) is the bar.
- **(b) Given mid-jump:** `midJumpAtTheEdgeAPrimedHoglinsBlowNeverCarriesItIn`. This is (a) with the player also given a
  jump's upward speed (0.42) at the fight's request, so it is airborne at the edge as the first blow comes. It is the bar
  only for an airborne edge re-check, and only if NETHER LAVA builds one.
- **Pass and fail:** as above. Pass: never in lava, and alive at the end. Fail: in lava at any tick, or dead.
- **If neither fails main at least 7 of 10,** both counts are reported. The lead then rules whether the three CI
  failures' logs justify the no-jump guard as an argument, with (a) as a guard at its own rate.
- **Reported for each failure:** from the trace, on the ground or airborne at the blow, distance to the edge then, the
  distance carried, and the ticks from the blow to lava.

## Main ×10 of the amended cases (2026-12-22): (a) 0 of 10, (b) 0 of 10

Load and method as stated: two CPU hogs on four cores, the class alone, main `e15023a3` plus the fixture. All 30 passed
(the first staging again, (a) and (b)). From the trace:

| Case | Fails | First blow (tick) | Airborne ticks within 1.5 of the edge | Off the edge (1.5+) by tick |
| --- | --- | --- | --- | --- |
| first staging | 0 of 10 | 59–94, or none (4 runs) | 0 in every run | 10–13 |
| (a) primed hoglin | 0 of 10 | 59–92, or none (4 runs) | 0 in 9 runs, 7 in 1 | 9–12 |
| (b) given mid-jump | 0 of 10 | 60–99 | 12 in every run (the given jump) | 21–24 |

- Giving the hoglin the player as its attack target at spawn did not bring its first blow forward. That blow still comes
  at about tick 60 or 90, after the player has stepped off the edge on the ground.
- The given jump does put the player in the air at the edge for 12 ticks, but no blow comes in that time. The first blow
  lands 2.1–3.8 from the edge.
- In the three CI failures, the blow came within about 1–2 s of the fight's start, while the player was airborne at the
  edge. In these runs the hoglin's first blow comes later, and the stagings do not reproduce that timing.

Neither case reaches the bar. Both counts go to the lead, who rules (the criteria's last clause).

## The lead's ruling (2026-12-22): the guard goes ahead on the argument, with a CI bar (criteria, before any branch run)

The three stagings' 0-of-10 counts stand as recorded above, with the commit that held them (`a49eea7d`). No staging
reached the bar, so it cannot apply. The no-jump guard (NETHER LAVA's) goes ahead on the argument from the three CI
failures:
- 13 of 13 strikes were criticals.
- The player was airborne 0.5 from the edge.
- The edge guards run only `isOnGround()`.
- The guard only takes a jump away, when a hitter's toss reaches lava or a drop behind (heavy 3.6 ±90°, light 1.6
  straight).

The proof, in place of the fixture bar:
- **(i) NETHER LAVA's predicate unit test:**
  - heavy hitter, lava 3 behind: no jump;
  - heavy hitter, lava 4 behind: jump;
  - light hitter, lava 1 behind: no jump;
  - light hitter, lava 2 behind: jump;
  - a drop instead of lava: the same answers;
  - solid ground all round: jump.
- **(ii) Control gametest (mine): a critical jump on solid ground still happens.** The scene is (a)'s with no trench
  (stone all round). It passes when the player strikes at least one blow off the ground while falling (a critical) and
  wins the fight. Run ×40 on the guard's branch: 40 of 40.
- **(iii) Staging (a) as a guard (mine):** ×20 on the guard's branch, at least 19 of 20. It must be won (the hoglin
  dead), not merely survived, and never in lava.
- **(iv) The CI bar (mine, with its reps workflow):**
  - `NativeEdgeFightGameTests.aHoglinWithLavaAtThePlayersBackNeverThrowsItIn`, ×40 on GitHub runners: the branch with
    0 failures.
  - Main ×40 in the same workflow, for the record. At main's CI history (2 of 13), 0 of 40 happens by chance with
    p≈0.0015.
  - If main ×40 also shows 0 failures, the bar is still the branch at 0 of 40, and the record says the comparison had
    no power.
- **(v) NETHER LAVA's log marker** when the guard suppresses a jump, then one gate.

Not built: the staged blow (a given toss), which would test an airborne re-check nobody is building. The first staging
and (b) leave the class to save CI minutes; their counts stay above.

## The class for the guard's branch (2026-12-22)

- `NativeEdgeFightAirborneGameTests.aPrimedHoglinWithLavaAtThePlayersBackNeverThrowsItIn` is (iii), the guard case.
  The first staging and (b) are removed to save CI minutes; their counts stand above.
- `NativeEdgeFightControlGameTests.onSolidGroundAllRoundItStillJumpsForCriticalsAndWins` is (ii), the control. It counts
  a critical as a blow the hoglin takes while the player is off the ground and falling.
- A sanity pass on main, ×3 without load (not a bar): both passed 3 of 3. The control counted 6 criticals in 6 blows each
  time.
