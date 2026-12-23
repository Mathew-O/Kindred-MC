# F-25c4er — A foe fought to no effect is let be, and the player gets on with its work

Date: 2026-12-22
Agent / branch: Claude (LOOPS) / `claude/f25c4er-unreached-foe-1222`, from main `262cc554c`
Status: in progress. Counted, every bar met; the gate's runs judged and clear. CI, then a train.

## The case

E-40's iteration 13, seed 8675309, main `2fc0e752` (consoles at `74237c0f`, the world from run 51159588607). Sol fought one creeper for 198 game
minutes, to the end of the run, at 69, -54, 88 beside its lava cast.

| | |
| --- | --- |
| Fights that broke off | 771, all with one target, in the saved action ledger |
| Hits by Sol | none in any |
| Sol's health at each fight's end | 20.0 at 651, 17.1 at the last 120 (what cost it 2.9 was not looked for) |
| What ended each | its own limit, 300 ticks |
| Time counted stuck | 0: the watchdog counts no fight (F-25c4es) |

**Where the creeper was is worked out, not read:** mobs are not in the saved world. From the blocks and the way Sol faces, it stood on a one-block ledge at
69, -52, 84, two up, about 4.2 off, over lava that also lies between them. The staged scene built so gives fights ending at 4.0 to 4.3 off.

**Why it went on.** A fight walks straight at its foe. Two cells from the lava it steps up, back from the edge, and up again, to its limit. The foe of a
failed fight was left alone for 600 ticks already, **but not within five blocks**. A creeper's fight outranks all work, so the player never
moved off and the distance never changed.

**How common.** Fights in a row with one kind of mob, no health lost, in e40c12r's ten seeds: at most 16 (505 Echo, piglins), 9 (707 Echo, a creeper), 5
(8675309 Echo, an enderman). In e40c13, 303 Sol fought a creeper 17 times over about 4 minutes.

## What changes

- **A fight that ends by itself with no hit either way leaves its foe alone at any distance:** 600 ticks, doubled each time to 6,000 at most. A hit it
  lands, or the foe's blow on it or on its shield, and the fight is one like any other. A fight stopped for something else counts for neither.
- **It is fought again when:**
  - it hurts the player: at once, with nothing held against it;
  - it comes nearer by itself: it has moved a block and is a block nearer than any such fight ended at, or has gone three blocks from where it was given
    up, twice as far each time. The player's own coming nearer is not that;
  - it is seen within a sword's reach, 2.8 (never a creeper): a blow can land, so it is an ordinary fight (the lead's);
  - its time is up.
- **One lost from sight is not let be by this,** but for a creeper: that shows nothing about its being out of reach. Main's rule stands for it, left alone
  for 600 ticks beyond four blocks and fought within them.
- **A creeper let be that the player's work comes within 3.5 of, or whose fuse is lit, is stepped away from,** not fought: at most once in 200 ticks while the fuse is
  not lit. If the work was beside the creeper, that step is set aside for as long as the creeper is. Behind a shield a lit one is faced, as before.
- **Not changed:** hoglins, zoglins, blazes and ghasts (their own rules), players, and every fight in which either is hit.
- **Lines (F-25c4er):** "leaves the … alone for N ticks, D off: fought C time(s) with no hit either way", "no longer leaves the … alone, D off, D0 when it
  did: why", "steps away from the creeper it leaves alone".

Files: core `tactics/Standoffs` (new); adapter `NativeFightAction` (`touched`, `brokeOff`), `NativePlayerBody` (`FightEnd`), `PortalRunCampaign` (`fightToNoEffect`,
`leftAlone`, `tooNear`, `stepAway`; `creeperAfter`, `threats`, `defend`, `stopFor`, `outmatchedBy`, `rememberedFoe`).

## Criteria, before any count

`NativeUnreachedFoeGameTests`, all STAGED in an obsidian box:

| Case | What it asks | Main | Branch |
| --- | --- | --- | --- |
| `aCreeperAcrossLavaItCannotGetAtIsLetBeForItsWork` | In the 1,000 ticks after the first fight ends by itself, at most 400 in fights, and a step of its work done | at least 7 of 10 fail | at least 19 of 20 pass |
| `withItsWorkBesideACreeperItCannotGetAtItStillWorks` | The same, the ledge 3.3 from the lava's edge (the lead's second point) | at least 7 of 10 fail | at least 19 of 20 pass |
| `onceTheCreeperCanComeItIsFought` | Its way over laid, a fight with it starts within 550 ticks | passes (a control) | at least 19 of 20 pass |
| `aSkeletonAcrossLavaThatHurtsItIsNeverLetBe` | 1,000 ticks from its first hit, never left alone | passes (a control) | at least 19 of 20 pass |
| `aZombieLostCloseByThatComesBackIsStruckFirst` | A zombie lost from sight close by comes out again: the player's blow lands first (the lead's guard) | at least 9 of 10 pass | at least 19 of 20 pass |

- **It ends (the lead's first point), in core:** `StandoffsTest`, with the player's work nearer the foe than where it gave up and the foe pacing its ledge, a block
  or twelve long: over three game hours under a tenth of the time goes in fights, and its moves begin a fight again 5 times at most, 3 on the long ledge.
- **Then** the fight classes ×3 on the branch, and one gate against run 51193824499, the older scenes only (the lead's order), its creeper and zombie deaths
  looked at first. The diff was read by the lead at `b73a5552f`; the last two rules above and the guard are from that reading.

## Seen so far (not counted)

2026-12-22, local, main `262cc554c` with the fixture alone.

| Case | Main, one run | Branch, three runs |
| --- | --- | --- |
| Across lava | fails: 1,000 of 1,000 ticks in fights, no work done | passes: 306 to 307, 42 steps of work each |
| Work beside it | fails: 1,000 of 1,000, no work done | passes: 307 each, 31 to 36 steps |
| It can come | passes | passes, fought again after 45 to 72 ticks |
| A skeleton that hurts it | passes, 10 hits | passes, 7 to 14 hits |
| A zombie lost close by | passes, struck 16 ticks after it came out | passes, 16 ticks each |

**Two earlier runs that showed something:**
- The skeleton's case passed with the skeleton dead in the lava, so it showed nothing. It is now rooted to its ledge, and its death fails the case.
- The zombie's case failed once, on the build that left a lost zombie alone until it was within 2.8: the zombie struck first, the player still drawing its
  sword. Hence the rule on one lost from sight.

`StandoffsTest` passes, 7 of 7.

## The count (run 51200876907, on GitHub's runners)

`db1925975` against main `262cc554c` with the fixture alone (`46c49914`).

| Case | Main ×10 | Branch ×20 | Bar |
| --- | --- | --- | --- |
| Across lava | 0 of 10 pass, each at 1,000 of 1,000 ticks in fights | 20 of 20 | met |
| Work beside it | 0 of 10 pass, the same | 20 of 20 | met |
| It can come | 10 of 10 | 19 of 20 | met |
| A skeleton that hurts it | 10 of 10 | 20 of 20 | met |
| A zombie lost close by | 10 of 10 | 20 of 20 | met |
| The 32 fight, cover, way-off and hearing classes ×3 | not run | 579 of 579 (193 tests) | met |

**The one failure:** the creeper came over the new way straight at the player with its fuse lit. The player stepped away five times and the creeper was gone within a second or
so (blown up, most likely; not logged), and the player went back to its work, its health then not logged. There was nothing left to fight. On main it would have been fought. That is the cost of stepping away from a lit one, seen in 1 of 20.

Since then only the words of one log line have changed ("it left its spot or came nearer"), and main `23cf683f5` (train 61) is merged in.

## The gate (run 51215157516, 2026-12-23), judged by hand

Three whole-corpus runs of `1f91f6a5d` beside three of main's (run 51193824499, `ec3e0422d`), on the 472 scenes both have. The two sides were not run in one gate, so this is a hand comparison, not a verdict.

**Failing a run:** 115, 122, 114 (117.0) on the branch; 132, 122, 122 (125.3) on main; p = 0.97 that the branch is worse, by the paired gate's test.

**Deaths, by what killed the player in these runs** (each kind's mean is held to its cap; the caps are train 60's, of F-27a10):

| Kind | Branch | Mean | Cap | Main |
| --- | --- | --- | --- | --- |
| **creeper** | 5, 5, 4 | **4.67** | **3: over** | 3, 2, 2 (2.33) |
| lava | 8, 6, 6 | 6.67 | 7.67 | 7, 7, 7 |
| zombie | 29, 39, 38 | 35.33 | 42 | 40, 37, 36 |
| skeleton | 23, 25, 15 | 21.00 | 25 | 23, 19, 25 |
| drowned and water | 12, 11, 11 | 11.33 | 14 | 11, 12, 14 |
| spider | 1, 0, 6 | 2.33 | 6 | 6, 4, 3 |
| fall | 2, 1, 0 | 1.00 | 3 | 2, 2, 0 |
| other | 2, 3, 3 | 2.67 | 4 | 4, 4, 2 |
| warden; witch; slime | 1; 1; 0 each run | 1; 1; 0 | 1; 2; 0 | 1.00; 1.33; 0 |

**Creeper is over its cap, and it is the change's own kind, so all 14 deaths were gone through:**
- **The change was in none of them.** They are in 11 scenes, and none of the 11 has a line of the change in any run. Nothing in it acts before its line "leaves the … alone" for that foe: every changed place asks `leftAlone` or `Standoffs`, which say no until then
  (read in the diff again for this).
- **Other branches have as many.** Ten other gates of the same evening (28 runs, the same 472 scenes, none this change): 2 to 7 a run, 3.96 on the mean, and gate means from 2.0 to 5.33. The two scenes that made most of the rise die to creepers there too:
  `606-kindred-127222` (3 of 3 here, 0 of 3 on main's side) in 11 of the 28, `505-echo-129201` (2 of 3 here) in 7. The cap of 3 looks low, and main's three runs lucky; whether it moves is the lead's.

An earlier version of this page gave creeper 9 against 12 and zombie 112 against 113. Those were the deaths as each scene's message has them recorded, not what killed the player here.

- **Where the change acted:** 7 scenes, 29 lines over the three runs. It acted in **none** of the 14 scenes the branch failed at least twice more than main (17 went the other way), so those 14 were not run alone.
- **Two of the 7 failed once on the branch and never on main,** both stuck and not killed. In `8675309-kindred-130860` the failing run has no line of the change. In `8675309-kindred-87020` it has four; the player had already "tried elsewhere 4 times" before the first,
  let a zombie be 8.1 off that it had no safe way to, and was stuck on for some 3,600 ticks after the last. Not a harm seen, and not shown to be none.
- The gate's own report, under the old rule, had not run when this was written.

Main `2803b8ce6` (train 62) was merged in after the gate's runs.

With this change, at the lead's word, `tools/corpus/scene-history.md` names two scenes where the first heading decides the result (from F-27a12's runs).
