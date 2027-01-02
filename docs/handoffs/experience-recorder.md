# Universal experience recorder

Updated 2027-01-02 by Claude (dashboard and training data) → next agent · F-26e · enabling dependency for experiential learning

## Resume prompt

> Read this note and `ExperienceRecorder`, `ExperienceTap` and `tools/eval/experience.py`. The off/on comparison below passed. Add deaths and respawns as `outcome` events, reason codes for blocked skills and the scenario and staged flags, off by default, with no change to play.

## State and recovery

Branch `claude/experience-recorder-0102`, draft PR against main. Nothing is merged and nothing is local only.

- **Contract, validator, writer** (`companion-core`, package `experience`; no Minecraft). `kindred.experience.v1` JSON lines: a header, events, a footer.
- **Reader without Java**: `python3 tools/eval/experience.py <folder>`. Both readers are tested on one golden shard, `companion-core/src/test/resources/experience/golden-00000.jsonl`. A change to the format changes that file, both readers and the schema's version together.
- **Running it in a batch:** `tools/eval/run.py --experience`, or the workflow's `experience` box. Without it no `KINDRED_EXPERIENCE` reaches the server, since `run.py` strips every `KINDRED_` setting.
- **Hook** (`ExperienceTap`, `PlayerRuntime`, `KindredMod`): off unless the server is started with `KINDRED_EXPERIENCE=on`. Off, each hook is one null check. On, it writes `experience/` in the server's folder, which `tools/eval/run.py` leaves in the seed's folder and the archiver of #1288 selects by name (`.jsonl` under `experience/`; unfinished and quarantined files are not selected).

## The contract

- **Events:** episodeId, actorId, sequence, droppedBefore, tick, dimension, kind, observation, goal, goalOrigin, candidates, intention, executed, result, nextObservation, durationTicks, skills, failure, recoveryOf, outcomeOf, truncation, missing, privileged.
- **Unknown is null and named in `missing`.** An empty `candidates` says there were none; null says they are not known. `staged` may be null: nobody checked.
- **Decision and result are two events**, joined by `outcomeOf`. The result carries the next observation, and `nextObservation` is then its own sequence. A decision with no such event has no known outcome.
- **Losses are in the record.** Every event offered takes a number. `droppedBefore` owns to the gap before an event, and the last footer to those after it, by cause. After a crash the shard ends `truncated` and its `dropped` is a lower bound.
- **Identity.** Actor ids come from `Pseudonyms`, for one episode. Strings are lower-case code words; capitals, spaces, UUIDs and shortened UUIDs are refused when the event is built. A name that looks like a code word is refused only if `Pseudonyms` was told of it, so tell it of every person a new event could mention.
- **Other people on a server: nothing about them is kept.** No name, id, word, action, place or count of theirs, and no record of a server Kindred joins. Anything beyond that is privacy and the owner's decision alone; who wants it asks Research Data first (Engineering, 2027-01-02).
- **`privileged` is not an observation.** Leave it out of any training input.

## Evidence and decisions

Linux container, JDK 21, 2027-01-02. These are unit tests and staged fixtures. The earned off/on comparison is recorded below.

- `./gradlew :companion-core:test --rerun`: 1,769 tests, none failing, 20 of them the recorder's. They cover order, overflow with the writer held up, rotation, the size cap, one folder one writer, a process killed while writing, a shard cut every few bytes, damage, and refusal of names, UUIDs and free text.
- `python3 -m unittest discover -s tools/eval`: 125 tests, none failing. Java and Python also gave the same verdict on 18,000 altered copies of the golden shard (a scratch script, not kept); a first pass had found the Python reader taking `true` for 1 and whole numbers past 64 bits, now fixed.
- `:companion-server-adapter:runGametest`, entrypoints narrowed and restored: `NativeExperienceGameTests` 3 of 3 (a meal, a fight, and nothing written when not asked). With eight neighbouring classes, 40 of 40 in each of three runs. With `KINDRED_EXPERIENCE=on`, the server's own recording opened and closed as a valid shard of no events: no player of its own was there. The whole native suite was not run here.
- Recompiling while tests run breaks the writer's classes under it: the writer stops, says so in its summary, and the test that waits for it times out. Do not read that as a fault in the writer.

**What already reads more than a player could know** (left as it is; do not copy it into `observation`):

- `NativeTacticalObserver.observe` gives the policy each seen mob's exact armour, toughness and fuse, and whether a teammate out of sight is near it. The tap puts these under `privileged`. Believed health starts from the mob's true maximum.
- `EncounterRecorder` frames keep a foe's `distance` and `afterMe` (the mob's own target) while it is out of sight, and name an unseen attacker. Their header and folder hold the player's UUID, and foes have shortened UUIDs. Convert these before any training use.

**Decision boundaries in `PlayerRuntime`:** the choice is `entry.mind.decide` (`PlayerDecisionLoop.decide` → `TaskDirector.select`) in the native tick; refusals go through `dispatchDropped` or a `dispatchNativeTask` other than 1; the start is `entry.runner.start` in `dispatchNativeTask`, after its slice is booked; the end is `observeRunner`, beside `runObserver.ended`.

**Known gaps:** only attack, fight, block, retreat, shoot, eat, clutch and lava escape are recorded. Steps taken inside a fight, walks out of water or fire, deaths and respawns are not. A blocked skill's reason is free text, so `failure` stays missing until the reasons have codes. Candidate scores are needs before the personality's bias. `recoveryOf` is never set: what follows a failure is not known to be because of it. A refused choice repeated within 20 ticks is written once.

**What would count against it:** any difference in play with it on beyond the spread of two runs with it off, a tick that waits on it, a loss the footer does not count, or a fact in `observation` the player could not have had.

## The off/on comparison: the bar, written before any run

2027-01-02 by Research Data. Nothing of this has run. Runner time is not yet spent.

**Runs.** One jar, built from one commit of this branch (`jar_run` reuses it). Workflow `e40-probe.yml` dispatched from this branch, `ticks=72000`, scenario `starters=Kindred,Sol,Echo; goal=dragon; edits=on; ticks=72000; sprint=on; strategist=off; voice=off; keep=none; lessons=on; atlas=on; rescue=on; advice=on; cap=24`. Seeds `570509706,1429595733,1489607278,51893392,834466815`, drawn for this comparison; never E-40's reserved or E-73's seeds. Four dispatches with `experience` off and four with it on, alternating off and on: 20 plays a side.

**Integrity checks, all must hold.** Every play completes its ticks. Every recorded shard passes `tools/eval/experience.py`, ends untruncated and loses no event. No recorder warning in any console.

**Play.** Four outcomes a play: deaths, stuck spells, minutes to the first iron pickaxe (72,000 ticks when none), and items gathered as `eval-result.json` names them, by the count of players with an iron pickaxe. For each, compare the 20 off with the 20 on by a permutation test within seed (10,000 shuffles), Holm-corrected over the four. Any p < 0.05: play differs; stop and report.

**Tick time.** Mean of `server.tickMsMean` with it on is at most 0.5 ms over off, and mean `ticksOver50ms` at most 1.10 times off. Report `tickMsWorst` without a bar: it is one tick.

**Cost.** Report bytes and events a player-hour. Bar: at most 50 MB a player-hour.

**What a pass means.** No large difference was seen at this size. It is not proof of equal play: 20 plays a side cannot see a small effect.

## The off/on comparison: result

2027-01-02 by Research Data. **Passes the bar above.** Earned plays from one jar built at `c8d84016` (the same jar hash in all eight runs), before main was merged back into the branch. Runs, off and on in turn: 53244471252, 53244644833, 53244649554, 53244654468, 53244659416, 53244664278, 53244669228, 53244674291.

**Integrity.** 40 of 40 plays completed 72,000 ticks. 20 of 20 shards with it on passed `experience.py`, none truncated, no event lost; none written with it off. No recorder warning in any console.

**Play**, mean a play over 20 a side, permutation within seed (10,000 shuffles):

| Outcome | Off | On | p | Holm |
| --- | --- | --- | --- | --- |
| Deaths | 1.00 | 0.60 | 0.24 | 0.57 |
| Stuck spells | 3.10 | 1.95 | 0.28 | 0.57 |
| Minutes to first iron pickaxe | 20.61 | 22.54 | 0.11 | 0.46 |
| Players with an iron pickaxe | 2.90 | 2.65 | 0.19 | 0.57 |

No difference reached the bar. With it on, the first iron pickaxe came 1.9 minutes later and fewer players had one; too small to tell from chance here, and worth watching in a larger read.

**Tick time.** Mean tick 9.18 ms off, 9.59 ms on (+0.41 ms, bar 0.5). Ticks over 50 ms 158.5 off, 152.2 on (0.96 times, bar 1.10). Worst tick, no bar: mean 1,525 ms off, 1,340 ms on.

**Cost.** 6,326 events and 4.29 MB over 60 player-hours: 105 events and 0.07 MB a player-hour (highest play 190 events, 0.13 MB; bar 50 MB). By kind: 3,163 decisions, 3,161 action ends, 2 outcomes. By skill tag: 5,678 combat, 648 recovery.

**Limits, read before relying on the pass.**

1. Mean tick +0.41 ms against a bar of 0.5 is inside the bar but close. It comes from 20 plays a side, each one game hour with three players, so nothing is established for eight players or long runs.
2. The first iron pickaxe came at 20.6 minutes off and 22.5 on. Not significant; to be watched. Recorder-off batches of five plays differ among themselves: 18.9, 22.9, 20.5 and 20.1 minutes, 2.1 apart on average and 4.0 at most, so a 1.9 gap is within that (one play's standard deviation is 4.1). Each of the four on batches was nevertheless later than the off batch before it (21.1, 24.4, 22.4, 22.3).
3. Not captured yet: deaths, respawns, steps taken inside a fight, walks out of water or fire, why a skill was blocked (`failure` stays missing), `recoveryOf`, and the scenario and staged flags. Only combat and recovery choices are recorded.

The run artifacts expire 30 days after the runs.

## Where a record goes

**Nowhere yet: it is off until the owner decides** (2027-01-02). A record holds what the public console doesn't: a player's options with their scores, its health and food at each choice, and what the server knew of a mob (`privileged`). The repository's run files are public, and only sanitized aggregates may be published. What follows is prepared and can't act without a key.

- **Sealed.** Each file is encrypted to the archive's public key (`tools/eval/sealed.py`, `record-key.txt`). The job that plays the game holds no secret and can't open what it sealed. **With no `record-key.txt` no record is kept, and the run says so.** Adding that file is the switch.
- **Only from a game with no person in it.** `probe.py record` reads who logged in and whom the server knew. An account that is not an AI player, or a log it can't read, and the record is left out with a warning. The seed's own artifact leaves `experience/` out whatever that step did.
- **For 3 days,** as an artifact of its own, `e40-record-<seed>-<attempt>`. The private archive opens it within minutes of a batch's end, and each morning takes what it missed. It is there kept as it was written. What anyone can see is that a file exists, its size, and in `run.json` its sha256.
- **Never on the site.** It names nobody (`a1`, `a2`, `a3`), but holds the world's seed.

- **Until there is a key, nobody runs the probe with its `experience` box ticked, from any branch.** A branch cut before this change still publishes the record. Checked 2027-01-02: no workflow starts the probe; it is only ever started by hand.
- **The one new dependency** is PyNaCl 1.5.0, in the workflows alone: a sealed box can't be opened by whoever made it.

**The private key** is made from a long random password, `RECORD_KEY`, in the `kindred-archive` environment beside `HF_TOKEN`; only main's archive job reads it. **The owner makes it and keeps a copy. No agent makes it, asks for it in a chat, or holds it.**

1. In your phone's password manager, make a new random password of 40 characters or more. Save it there as "Kindred record key".
2. In the browser, open the repository on GitHub: Settings, Environments, kindred-archive, Add environment secret.
3. Name it `RECORD_KEY`, paste the password, and save.
4. Tell Engineering it is done. Nothing else is by hand: the archive's next run shows the public key, and a small change puts that into `record-key.txt`.

If the password is lost, sealed files not yet archived can't be opened by anyone; what is already in the archive is unaffected. To change it, save a new one and replace `record-key.txt`; a record sealed before that must be archived first.

## The archive's record of changes

Every change to records already in the private archive is listed here. Game bundles are never rewritten.

| Date | Change | Before | After | Revision before → after |
| --- | --- | --- | --- | --- |
| 2027-01-02, [run 53283153007](https://github.com/Mathew-O/Kindred-MC/actions/runs/53283153007) | Relabel to `kindred.archive.episode.v2` (#1314): staged starts no longer called earned; the jar hash read from the run itself | 692 rows `earned`; 629 without a jar hash | 254 `earned`, 438 `stage batch, non-qualifying`; those 629 have their hash; nothing else changed; 0 approved for training | `0a5f39776cecffe0c28f080c9b838aea7ca9dd2f` → `a6ced8095875cac6c68f4df73551b788bcad44c8` |
| 2027-01-02, [run 53290028926](https://github.com/Mathew-O/Kindred-MC/actions/runs/53290028926) | Hand-overs and build commit added (#1324, F-26g): `handOvers` and `commit`, two new fields | 692 rows with neither | 688 with their commit, 4 `null`; 691 with `handOvers`, one game without a console has none; 109 recorded, 60 verified, 40 refuted, 9 unknown; no existing field changed; 0 approved for training | `081d175bbf1ac342bb53f3625f4aec7817647f6c` → `46bbcd04a7e046845e08e1096873d96fcd12e3a6` |

422 bundles before and after, none changed by the store's own hashes; eight were downloaded and hashed again.

The hand-over write: 321 catalogs, each equal to the dry run's; 427 bundles before and after, none changed; the same eight hashed again. Five catalogs archived between the dry run and the write (four games) already had both fields and were not touched.

**To undo the hand-over write,** drop `handOvers` and `commit` from those 692 rows, by a small reviewed change as below.

**To undo the relabel.** No button does this; it takes a small reviewed change to `archive.py`, as only the workflow may write.
1. By the rows themselves: where `kindV1` or `jarSha256V1` is present, put it back in `kind` or `jarSha256` (the old jar value is null in all 629). Then drop both, drop `reportedKind`, and set `schema` back to `kindred.archive.episode.v1`.
2. Or by the history: read each catalog at the revision before and write it back. Bundles archived since then are not in that revision, so restore single files, never the whole revision.

Try either without writing first, and read it back as the relabel was.

## Next action

The off/on comparison is recorded above. Next, deaths and respawns as `outcome` events, reason codes for blocked skills, and the scenario and staged flags from `EvalScenario`. Blocked on nothing. The recorder stays off by default.

## The choice record (F-26e1), added 2027-01-02 by World & Social

With the recorder on, a player's starts are written too: what it began, the other options that reached the scorer, whose idea it was (`label_rule` v2; the five plays of 2027-01-02 were recorded under v1) and how it ended. Bookkeeping in `ChoiceBook`, the hook in `ExperienceTap.choice`, a second reader in `tools/eval/choice_labels.py`. Results and limits: [evidence](../evidence/choice-record-0102.md). Open: overhead (bar 5); endings the code cannot tell are written `ended: unknown`; the team hand-over's producer is not in the table, so it reads `unknown`; options a scorer never saw are not listed.
