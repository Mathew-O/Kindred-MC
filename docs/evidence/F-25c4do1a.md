# F-25c4do1a — Far out in water, the move elsewhere goes to the end of the water it saw

Date: 2026-12-20
Agent / branch: Claude (CI GREEN), `claude/ci-green-1220-relocwater`, on main 8b9e74ad
Build: the branch head; main 8b9e74ad with the fixture and the hook only (the fix withheld) for the comparison
Status: complete pending CI

## Scope and implementation

**Where it came from.** CI on #572 (10:19), #580's first run and #585 (job 156260274195), and main e8c0238c 1 in 5 in FACTIONS
A's local runs, all failed `NativeRelocateUpGameTests.farOutInTheWaterTheMoveElsewhereIsNotAlongTheWaterItSees`: Afloat's
"The move elsewhere went to … water".

**Root cause, from #585's log and ten runs on main 8b9e74ad.**
- At the spell Afloat was swimming at the water's surface, one east of its pillar (28, 3, 25 from the pool's corner). It had
  left the pillar exploring for stone, and the swim back could not climb it.
- `relocateFor` found every heading toward water it saw: "F-25c4do1: the move elsewhere from … every heading toward water it
  saw; on as before".
- With no home and no climb wanted, that fallback went 24 along its first heading at its own level: north, into the water
  (28, 3, 1), its column seen as water.
- The test passes only when the spell finds the player somewhere else. Main ×10 showed three kinds of passing run:
  - **On the pillar's top:** 24 along at that height is air over the water.
  - **With a climb wanted:** run 4 met the same all-water fallback, but its 24 rise put the target in the air.
  - **Off the pool:** 24 along is dry.
- Main ×10 failed once (run 10), on the same path as CI.

**The change.** `PortalRunCampaign.relocateFor` handles every heading toward water it saw, with no home far off:
- It goes to the nearest end of that water along the four headings. That is the first column beyond 24 not seen as water,
  within `RELOCATE_SHORE` (48), raised by the climb's rise as before (`waterEnd`).
- It goes on 24 along as before only when every heading is water that far.
- Its marker: "every heading toward water it saw; to the nearest end of it, … (F-25c4do1a)".
- The fixture-only `relocateFromForTest(feet)` chooses the move once, as the watchdog's attempt 1, from given feet.

**The fixture (STAGED, new).** `swimmingFarOutTheMoveElsewhereGoesToTheEndOfTheWaterItSaw` (batch `relocateDrySwimming`)
uses the same pool and the same staged sight of its water.
- The move is chosen once from #585's swimming feet (28, 3, 25).
- It passes when the target is not water and its column is not water it saw.

## Acceptance evidence

| Check | Main 8b9e74ad (fixture and hook, the fix withheld) | The branch |
| --- | --- | --- |
| `swimmingFarOut…` (STAGED) ×10 | 0 of 10: every move to water it saw, 24 along (e.g. 56, 3, 28 from the corner) | 10 of 10: to the shore, 28, 3, 51 (26 south, the first column past the water) |
| `farOutInTheWater…` ×10 | 9 of 10 (run 9 failed as CI does); 9 of 10 in the first ten on main | 10 of 10; the F-25c4do1a line in 11 runs |
| `hurtAndHungryDeepInRock…` ×10 | 10 of 10 | 10 of 10 |

Environment: Linux, JDK 21, Minecraft 1.21.1 and Fabric as the manifest pins. Runs with
`./gradlew --no-daemon --max-workers=2 :companion-server-adapter:runGametest`, the gametest entrypoints narrowed to the class.

## Remaining limitations and handoff

- **Unseen water past the end.** The end of the water is the first column not *seen* as water. Water it never saw past
  that point still counts as an end, as the headings already did before this change.
- **The target cell.** The target is the shore's cell at the feet's own level (stone here). The move's walk takes it from
  there, as for any other move target.
- **No corpus gate, at the lead's word (2026-12-20).** The corpus never reaches the branch the change acts in.
  - In the three full runs of the gate-main-8d5faef8 baseline (`claude/corpus-data-gate-main-8d5faef8-1220` @ 38f38225,
    `results-1/2/3.log.gz`, about 86,000 lines each), the counts by `zcat … | grep -c` are:

    | Line | Run 1 | Run 2 | Run 3 |
    | --- | --- | --- | --- |
    | "every heading toward water it saw" (any form) | 0 | 0 | 0 |
    | any "F-25c4do1:" line | 0 | 0 | 0 |
    | moves elsewhere ("Goal made no progress for") | 7 | 8 | 9 |

  - So every move took its first heading at its own level. The changed branch was never reached; the fixture is its
    evidence.
- **`waterEnd` reads only what it saw.** Its one read is `knowledge.seenWaterColumn(at)`.
  - `WorldKnowledge.seenWaterColumn` (line 216) calls `Sight.seenWaterColumn` (companion-core `route/Sight.java`, line 497):
    `waterColumns.contains(column(x, z))`, the water columns its sight recorded.
  - No block of the world is read. A column never seen is "not seen as water", as Sight's own note says, the same rule
    the headings use.
