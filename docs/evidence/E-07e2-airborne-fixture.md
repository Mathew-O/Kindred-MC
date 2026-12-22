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
