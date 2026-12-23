# 707's shaft, staged: consoles (data only, never merged)

707's kept world at the shaft's top, 12,000 ticks a run, one after another in one container, three builds in turns. STAGED: nothing here is earned play.

| Names | Build |
|---|---|
| waterX1, waterX2, f498Y3–6 | `f498a786` (#929 before its last changes) |
| waterY1–6, waterZ1–10 | `7cf60103` (#929) |
| f35Y1, f35Y2, f35Z1–10 | `1be3bde4` (F-35c2 on `7cf60103`) |
| all3A1–10 | `375d9a5f` (REFACTOR's `18ef1049`: k24, k24a, k24b, k20; #929's `7cf60103`; F-35c2) |
| all3L1–6 | `375d9a5f` again, 24,000 ticks a run |
| baseA1–6 | `30862849` (the same without F-35c2) |

`f35Z*` and `waterZ*` are one batch of twenty, read by the bar on F-35c2's page (`0d3dad950`). Result: over 3,000 ticks in the corridor in 0 of 10 with F-35c2 and 7 of 10 without; nobody through the portal in any of the twenty.

- The shaft is at -14, 62..71, 63; the corridor X -14..-10, Y 54..61, Z 54..66; the portal at -5, -53, 62.
- `tools/corridor.py` and `tools/toportal.py` give the ticks in the corridor and how near the portal Sol came. They expect the runs' own folders, so their paths need changing.

## The six at 24,000 ticks (all3L1–6)

Through the portal in 6 of 6; the bar, fixed before, was at least 4. Two died in the Nether after crossing, beside the bar and not in it: L1 590 ticks after, at 36, 30, 5; L2 825 ticks after, at 34, 31, 6. The ground round each, as it stood at the death (33 x 17 x 33 blocks), is in `deaths/`. The worlds themselves were not kept.

**What six more runs can say about lava, for #911.** The base is 2 deaths in 6. If nothing changed and the true rate were 2 in 6, six new runs would still show 0 or 1 about 35% of the time, and 0 of 6 against 2 of 6 is p 0.23 (one-sided). So 0 or 1 reads "no sign of the fault", never "#911 does it", and every lava death is read by hand.

**The headway clock: out in 8 of 10 at 12,000 ticks, in 0 of 6 at 24,000 (two-sided p 0.007, a split noticed afterwards, not one asked beforehand).**
- Not explained by load. Pace over the first ~2,800 ticks: 93 to 112 ticks a second (middle 99) in the ten, 80 to 103 (middle 96) in the six, so the six ran no faster. A test run lay beside only one of the ten, A7, and there the clock did not run out.
- Not explained by the length setting. The game reads it for the sprint's length, for when the caps are read back (tick 1,200 in both) and for the end.
- What decides it in a run is a near race: 3,600 ticks of work without headway against the first block dug below the corridor's level. The clock ran out at ticks 4,021 to 5,949; the six began their digs at 4,079 to 5,267. Runs part within the first few hundred ticks, those of one set from each other as well.
- Chance is what is left. That is by elimination, not shown.

Of the 65 staged runs here and in the sets before them, a build or test run of this session lay beside two: A7 and baseA5.

## Twenty at 24,000 ticks for #911 (written before any is played)

The shore as a scene didn't show the fault: without #911, 0 of 20 died and 0 of 20 touched the lava (NETHER LAVA, `docs/evidence/F-25c6n11a.md` on `claude/f25c6n11a-shore-707-1223`). So, by the lead's rule, twenty long runs.

- **Build:** main with train 68 (#911 in it), #936's last head and #929's new one. One build for all twenty; its commit and jar's sha256 go here before the first run. The base, all3L1–6, was another build (`375d9a5f`), so main's other changes since lie between the two as well as #911.
- **Same start** as all3L1–6, 24,000 ticks, one at a time, nothing else running, each world kept.
- **What is counted:** of the runs in which Sol crosses, those where Sol dies in lava or burned within 1,200 ticks of crossing. The base is 2 of 6 (L1 lava, L2 burned). A run that never crosses, or ends within 1,200 ticks of crossing with Sol alive, is reported and not counted.
- **The bar (the lead's):** 0 = fewer lava deaths, just past the line (0 of 20 against 2 of 6 is p 0.046, one-sided; 0 of 19 is 0.050 and 0 of 18 is 0.054, so with fewer counted the p is given as it falls). 1 or more = not shown, and each is read by hand.
- **Also reported, no bar:** crossings; every "saw lava under it", "walks on" and "does not hop" near 36, 32, 5 with the positions before it; "leg made no headway"; seconds of thinking in the first 12,000 ticks.
- All twenty are played whatever the first ones show. A run lost to the machine is played again and said.

**The lead's additions (2026-12-23, before any is played):** the wording for a 0 is "this build has fewer lava deaths there"; no second twenty without #911. For every run, one line on how Sol stands 1,200 ticks after crossing (alive, dead by what, or stuck where), and for every lava death the block it stepped off.

No log line gives that block, so the test-only add-on in these runs' own servers (`tools/late-note/`) now also writes `steps.jsonl`: in a player's first 1,300 ticks in the Nether, each change of the block it stands on, and of being in lava or on fire. It reads and changes nothing; `tools/after.py` reads it. The mod's jar is untouched. all3L1–6 were played without it.

`all3T1` is a trial of that on `375d9a5f`, 18,600 ticks. It is not one of the base's six nor of the twenty.

In the trial the headway clock did run out, so on this build at over 12,000 ticks it is now 1 of 7, not 0 of 6: more for chance and against the length.

**The build (2026-12-23, before the first run):** `bf6a382628aa021926050a96c9a7623564f6461d`, on `claude/ci-speed-1223-long-runs-build`. It is main `125f8881` (train 68, with #911), #929 at `e5cb76f1`, #936 at `8b621570` and F-35c2 at `e23bb58b` (its joint head). The jar's sha256 is `85786d4d204599a477a30217776e0364f30986c181888abb2d26c8645b060cfa`.
F-35c2 was left out of the list above by mistake: the base, `375d9a5f`, had it, so this build has it too. The runs are `longR1` to `longR20`.
**Three of the build's four pieces were not on main when the runs began:** #929, #936 and F-35c2. If #929 changes afterwards the twenty stand, unless the change touches the crossing or lava (the lead).
They also answer LOOPS's question about #929's new turn-back rule in the corridor: the game code is that of `90e3eb2c` file for file.

**A circle (asked for by the lead after longR1, so not among the bars):** Sol keeps to the same two cells for over 1,200 ticks, trips away under 200 ticks at a time let by, with three or more different steps, one of them come back to at least five times
(`tools/circle.py`). longR1: 14,202 ticks, 9,257 to 24,000. The base's six and the trial: none, but for 1,445 in all3L4, up a pillar over a hoglin.

`pit/` is longR1's stuck recording at tick 10,900, inside that circle: 33 x 17 x 33 blocks from -21, 49, 46, with Sol's bag and memory as they were. Of about tick 9,300 there is no record. Of the world only the end, tick 24,000, was kept.

`pit/world-24000/` holds the two region files of longR1's Overworld round the pit (x -512..511, z 0..511) as the run left them at tick 24,000, gzipped: Sol dug and placed there for some 13,000 ticks after the recording above.
`tools/starts.py` counts REFACTOR's sign that a player's dig-down starts are spent (F-25c4fu): longR1 and baseA5, of 25 finished runs.

**A second window, added 2026-12-23 after six of the twenty were read, because the first is shorter than it looks on this build.** In all five that crossed, Sol goes to and fro between 8, 34, 5 and 9, 34, 5, two cells by the portal, for some 650 ticks (105 to 109 "walks onto" lines), and
is first over 5 blocks from the portal 810 to 928 ticks after crossing. On `375d9a5f` that was 0 to 454 ticks, without a single such line. So of the 1,200 ticks the bar counts, the new build has 270 to 390 left for the way by the shore, where the base had 750 to 1,200, and
both of the base's deaths came 407 and 621 ticks after leaving. The bar stays as fixed and is reported. Beside it: deaths by lava or burning within 1,200 ticks **of leaving the portal** (`tools/leave.py`). Base: the same 2 of 6. A 0 on the bar alone is not to be read as fewer deaths.

The circle measure does not see this: the step has one name throughout, and it asks for three.

## The first ten of the twenty (longR1–10), read 2026-12-23 13:32 UTC

Nine crossed. Died in lava or burned within 1,200 ticks: 0 of 9 after crossing, 0 of 9 after leaving the portal.

**They did not go by the shore, so this does not test it.** Within 1,200 ticks of leaving the portal, the nearest any of the nine came to the base's deaths (36, 32, 5) was 10 blocks (longR5), the rest 26. In the base only two of six came near it, all3L1 and all3L2, and both died there (`tools/shore.py`).
What sends the new runs another way is the wait at the portal: it ends when Sol is given a new target, 11, 40, 17, up the slope to the south.
So a 0 of the twenty may be read as "this build's players did not die of lava early", and not as anything about that shore or about #911.

Thinking in the first 12,000 ticks: 9.3 to 11.5 seconds, as on `375d9a5f` (8 to 11). The 25 seconds seen on main are not in this build.

**For longR11–20** the add-on's step note runs to 4,000 ticks after crossing instead of 1,300, since the players leave the portal late. It reads only; no bar uses the longer part.

## The twenty end at eleven (the lead, 2026-12-23 13:31 UTC)

**0 of 9 is not an answer about the shore, and is not called one.** The second ten are not played, but for longR11, which had begun: what they could still settle is settled otherwise. The bar above, for twenty, is therefore neither met nor missed.

**What comes instead, its bar fixed now, before the build exists.** Ten long runs from the same start on the joint head with F-25c6n11a mended and F-25c6k24d in it.
- Read first: how many pass within 5 blocks of 36, 32, 5 within 1,200 ticks of leaving the portal. Fewer than 5: again no answer.
- Of those that pass: deaths in lava or burned within 1,200 ticks of leaving the portal, against the base's 2 of 2. With 5 passing, 0 deaths (p 0.048, one-sided) = "the shore is mended". One or more: each is read, death by death.
- #911's own shore cases, 120 of 120 on #929's head (the lead's figure), stay the proof of the rule itself.

**longR11,** the last played: crossed at 16,364, to and fro at the portal 109 times, away after 933 ticks, alive at 1,200 from either count, never nearer the shore than 26 blocks in that time. So of eleven: ten crossed, one stuck for good, no turn-back line, no early lava death, and none by the shore.

## Three for F-35c2's last change (joint2-R1–3, 12,000 ticks each)

Build `cc66524473936c8e972d814a7cbba8f2c2a63cf5` (LOOPS), which differs from the long runs' build in `StrongholdLeg` alone; the jar's sha256 is `4f4daf4938787168e421ac11b11836c984e9db98efdf0012f4878061d4ed83e8`. Ticks in the corridor: 974, 475, 699; none looped. "Sol dry start for its dig down to the portal: chosen": never.
Nobody was through the portal by 12,000 ticks, as in every set of that length; all three were digging down at the end, at Y -21, -3 and -44.

## The ten for the shore: the build (2026-12-23, before the first run)

`0eb66e5a551de070fedb81408023ba4f46729129`, on `claude/ci-speed-1223-ten-runs-build`: main `6a02f96b` (train 69), F-35c2's joint head `114aa887` (with #929 at `e5cb76f1` and #936 at `8b621570`), F-25c6n11a `e9d37a3b` and F-25c6k24d `8e5b2660` (with F-25c6k20a's code). The game code merged without a clash.
The jar's sha256 is `d29429f0842e862ed26151882a918b01ed300bf05c31106dfd302eeea653c6d0`. The five classes of new cases (21 cases) passed on it once. On main of these when the runs began: train 69's part alone.

The runs are `tenR1` to `tenR10`, 24,000 ticks each, one at a time with nothing else running, the worlds kept, the step note to 4,000 ticks. The bar is the one fixed above at 13:31 UTC. Beside it, no bar: how long after crossing Sol is over 5 blocks from the portal, any stepping to and fro there or later,
F-25c6k24d's three lines, REFACTOR's sign, circles, "leg made no headway", and #929's turn-back line.

## The ten for the shore, read (tenR1–10, 24,000 ticks each, 15:28 to 16:16 UTC)

**The shore: again no answer.** The bar asked for at least 5 that pass within 5 blocks of 36, 32, 5 within 1,200 ticks of leaving the portal. **None did.** Seven of ten crossed. Their nearest in that time, by the step note (every block stepped on, not the sparser goal lines): 9.5, 15.3, 8.9, 15.3, 15.2, 8.4 and 12.4 blocks (tenR1, 2, 3, 4, 5, 7, 10). They pass above it: tenR7 was 1.5 blocks from it across, and 9 over it. No lava or burn death in the counted stretch; with none passing, that says nothing about the shore.

| run | crossed | over 5 blocks from the portal after | to and fro there | end |
|---|---|---|---|---|
| tenR1 | 13,807 | 127 | 0 | alive |
| tenR2 | 13,019 | 173 | 0 | alive |
| tenR3 | 13,305 | 140 | 0 | walked into fire fighting a ghast, 10,657 after leaving |
| tenR4 | 14,095 | 107 | 0 | alive |
| tenR5 | 14,667 | 175 | 0 | alive |
| tenR6 | never | | | above the portal, in the circle below |
| tenR7 | 15,277 | 103 | 0 | lava, fleeing a skeleton, 2,241 after leaving, at 66, 30, 38 (last stood on soul sand 65, 37, 36) |
| tenR8 | never | | | digging down, Y -47, 6 above the portal's level; shot by a skeleton at 18,086 on its first dig |
| tenR9 | never | | | digging down, Y -3, after the circle below |
| tenR10 | 15,241 | 163 | 0 | alive |

(Crossing by the console's tick marks; the step note has it up to 116 later. The times to leave are goal lines'.)

**The to-and-fro at the portal (F-25c6n11a) is gone:** 0 of 7, against 10 of 10 that crossed in longR1–11.

**A circle over the portal, in 2 of the 3 that never crossed.** After its dig meets water, the player walks at its own height to the portal's column, 95 to 107 blocks over it, and there goes between two cells: "Climb to find another way: step up", "to the wall", "Make a way to the portal", again. No dig down is tried from there.
- tenR6: at -5, 53, 62 for 3,214 ticks from 13,744, and again from 22,441 to the end. Water at -12, 58, 62 and at 18, 58, 76. Its three farther starts were used up by 12,241: the first met the second water, the second and third were refused at once, "cannot break" on all four sides. All three it had stood at, so F-25c6k24d gives none back.
- tenR9: at -5, 47, 62 for 3,794 ticks from 13,054. Then "3 it never stood at given back, 0 failed (F-25c6k24d)" at 16,848, on the headway clock, and a start chosen. A move elsewhere came first and circled too (-5, 48, 79, 2,876 ticks), and it dug from 20,631. So F-25c6k24d does get it out, 7,577 ticks after the circle began.
- longR1 circled in the same way at -5, 57, 62 to its end, on the build before F-25c6k24d. Same shape, 1 of 11 then and 2 of 10 now: no sign that the new build made it, and it is not mended.

Why "cannot break" at 25, 71, 32 and 27, 68, 12 is not read here.

F-25c6k24d's lines: "given back" once (tenR9), "takes its table along" once (tenR6), "not to be walked; climbs out" never. "leg made no headway": tenR5, 7, 8, 10 once, tenR6 and 9 twice. The turn-back line: never. Corridor ticks: 519 to 750, but 882 (tenR8) and 1,574 (tenR6); no circle there.

Beside the runs: light Python at low priority only, no build.

**The shore is closed (the lead, 16:20 UTC, 23 December): no more runs for it, staged or long.** NETHER LAVA had staged that walk already, on the first death's own ground (F-25c6n11b, `NativeShore707GameTests`): without the change 0 of 20 went into the lava, so that scene can't tell the two apart. In these 21 long runs nobody passed there. The two deaths of all3L1 and all3L2 are all there were, and players no longer go that way. That is not proof that the shore is mended. It is opened again if e40c15 shows a lava death on a soul sand shore.

The circle over the portal is REFACTOR's, as F-25c6k25.
