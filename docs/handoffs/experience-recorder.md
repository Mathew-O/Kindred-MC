# Universal experience recorder

Updated 2027-01-02 by Claude (dashboard and training data) → next agent · F-26e · enabling dependency for experiential learning

## Resume prompt

> Read this note and `ExperienceRecorder`, `ExperienceTap` and `tools/eval/experience.py`. Measure the recorder off and on, on the same build and fresh development seeds (not E-40's, E-73's or Kindred-50's): tick time, bytes a player-hour, events lost, and any difference in decisions or results. Keep it off by default. Stop and report if play differs beyond the off/off spread; do not widen what is recorded until that is known.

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
- **`privileged` is not an observation.** Leave it out of any training input.

## Evidence and decisions

Linux container, JDK 21, 2027-01-02. These are unit tests and staged fixtures. There is no earned play, overhead measurement or off/on comparison here.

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

## Next action

The off/on comparison in the resume prompt. Then deaths and respawns as `outcome` events, reason codes for blocked skills, and the scenario and staged flags from `EvalScenario`. Blocked on nothing. Update this note with the first measurement.
