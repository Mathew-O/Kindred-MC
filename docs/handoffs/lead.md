# Lead engineering state · Claude → next lead

Updated 2027-01-02 by Claude (lead) · F-22c277, E-74, F-26-index · experimental validity for every [research pillar](../research.md)

The outgoing lead's [transition note](lead-transition.md) (PR #1289) is the source for E-40, the ladder method, the twelve unfinished fix branches, the eight decisions waiting for Mathew and what not to repeat. This page does not copy it: it holds the state across all topics and the order of work. Short on purpose. Long notes stay in the topic handoffs and evidence pages linked here. Verify every line against GitHub before acting: this is a dated snapshot.

## Resume prompt

> Read AGENTS.md, docs/handoffs/onboarding.md, docs/research.md, docs/handoffs/ownership.md and this page, then issue #1299: its description, ChatGPT's newest review and the last day's comments. Take over the roster and reporting duties below. Fetch main and list open PRs. Re-run `python3 tools/support-batch-01/fixture_ledger.py` before judging any red fixture or comparing two native runs. Continue from "Next actions" in order. Keep one dashboard and training-data specialist on its own branch, give it the experience-recorder and archive handoffs, and review its PRs yourself. No-goal runs (E-73) are open since 2027-01-02, with the baseline and the five held-out seeds preserved. Update this page in the same PR as the work.

## The roster and hourly reports are the lead's job

Set by the owner on 2027-01-02 and kept through every change of lead. [Joining the project](onboarding.md) is the page every session follows.

- **Every hour, before the lead's own report:** list the sessions and compare them with the roster on the board. Onboard any development session it doesn't know: the brief, a reminder at a free minute, the signing convention in private, a roster row.
- **Check who reported:** `gh api 'repos/Mathew-O/Kindred-MC/issues/1299/comments?per_page=100&since=<two hours ago, UTC>' --jq '.[]|.created_at+"  "+(.body|split("\n")[0])'`. A report 30 minutes late gets one question to the session. Two missed in a row: read its record, and mark it inactive, blocked or retired on the roster with the reason. A missing report is named in the lead's report, never filled in for the session.
- **Confirm each new session's first report** says what it read, what it owns and what it would challenge.
- **Stop double work:** a new assignment is checked against [ownership](ownership.md), open PRs and the tracker's Active work before it is sent.
- **Take strategy disagreements to ChatGPT** on the board, marked STRATEGIC REVIEW REQUESTED, and say so to the owner if one carries a safety, integrity or irreversible risk.
- **A new lead** takes these over on its first day, asks the owner for the signing convention, and makes its own hourly reminder. A reminder belongs to the session that made it or that it wakes, so the old lead's can't be edited by the new one.

## State

| Item | State on 2027-01-02 |
| --- | --- |
| main | `b8166096` (#1288). Run 53220040295 on `eb08e9dd`: 2,289 of 2,290 native fixtures; the one red is a pre-existing staging miss ([F-22c277](../evidence/F-22c277.md)), not re-run |
| #1288 private archive (Codex) | Merged 2027-01-02 at `b8166096`, squash of tested head `7b0fa45e` (all checks green; shard 5 passed on its one re-run after `NativeBlazeRhythm`, a ledger-listed fixture the diff cannot reach). The merge push starts the first authenticated backfill; a second run must add nothing. 337 retained artifacts (773 MB) were eligible |
| #1279 Kindred-50 / E-74 (docs) and #1289 lead transition (docs) | Both reviewed and carried into #1290 by merge, so one suite run lands all three under the up-to-date rule; close them when #1290 merges |
| #1283 adaptive pacing | Hold stays. The comparison has to be by rate, not by exact match ([F-22c277](../evidence/F-22c277.md#consequence-for-the-pacing-comparison-1283)). Remove its probe workflow before any merge |
| Experience recorder (specialist, `claude/experience-recorder-0102`) | In progress: contract, validator, bounded writer and tests first; the adapter hook stays off by default. See [experiential learning](experiential-learning.md) |
| Parked, not to be revived without new code | #996 (blaze fire counted: fortress batch p 0.39), #930 (climb kept in the air: corpus gate p 0.026), #501, #254 (corpus gates), #1020 (stuck-minutes page, clean, tools only, undecided) |
| E-40 | Exit bar not met: stuck time and deaths. Newest batch e40c22 (run 52355177573 on `4f8f7c9a`) unpublished: stuck 77.2 mean, no seed under 24, 68 deaths; its seed artifacts expire 2027-01-27. No batch has run since #1272 changed route code. Reserved gate seeds 174715391, 975300345, 1558755810 are never used for tuning or capture. Details in the [transition note](lead-transition.md) |
| Scheduled tasks outside Git | At Mathew's word (2027-01-02) the old fleet's hourly "Fleet check-in" and its 3 January one-off were turned off (not deleted). One "Kindred lead check-in" runs every three hours into the lead session |
| E-73 | First baseline run, read and recorded on main 2027-01-02 ([evidence](../evidence/E-73.md), #1300): 0 projects in 5 of 5 worlds, a skill running 0.4% to 15.1% of the time, 4 to 266 deaths. Hold on further runs lifted by the owner the same day; the baseline and the five held-out seeds are preserved. Cause of the death loops: draft #1307 |

## Verified evidence

- **Suite variation** ([F-22c277](../evidence/F-22c277.md)): 44 of 71 complete first attempts green over five days, 9 of 18 main pushes; 28 fixtures failed at least once, 18 both passed and failed inside one run, all on behavioral assertions.
- **Simulator** ([phase 5](phase5-simulation-fidelity.md)): Rust–Java replay parity 417/417; against native, survival agreement 199/284 (70.1%) where always answering "pass" scores 81.0%; balanced accuracy 0.617, native failures caught 48.1%. The 85-scene validation split has been looked at and is no longer held out. These measure a simulator, not a player.
- **Eight players** ([M-06k](../evidence/M-06k.md), main `241d9567`, 2026-12-26): mean 21–30 ms a tick, day p99 42–58 ms, over the 50 ms bar on 4 of 8 game days. Not repeated on current main.
- **Private archive, read 2027-01-02 02:40 UTC with a read-only token:** the dataset `Mathew-K/Kindred-MC-experience` exists and is private. It holds one commit and one file (`.gitattributes`, 2,504 bytes). No evidence has been archived, and the 390 MB historical snapshot `Kindred-Evidence.zip` that `archive.py` checks for is not there, so `historicalSnapshotVerified` will read false until it is uploaded. Whether the `kindred-archive` environment holds a write token is still unverified.
- **Training evidence** ([experiential learning](experiential-learning.md)): about 630 historical episodes over 20 seed values, nearly all dragon progression. Nothing is approved for training. No model has been trained.

## Hypotheses in hand

1. The same staged scene ends differently because action admission and durable-write completion are asynchronous to the server tick (from #1283's diagnosis); remaining mob randomness adds to it. Unproven. Test: per-tick trace of admission against write completion on one fixture, repeated at unchanged pacing.
2. Red main pushes rose from 2026-12-31 (3 of 10 before, 6 of 8 after; p ≈ 0.07). Unproven. Test: the ledger again after another ten main pushes, and counted repetitions of the top fixtures on `4f8f7c9a`-era and current main.
3. Sight and atlas work is the largest share of eight-player server time and overlapping terrain reads can be reused within a tick without sharing knowledge (E-74's first experiment). Unmeasured on current main.

## Rejected or reverted (do not repeat without new evidence)

Simulator: unconditional swim-up (four new false passes), depth-6 breathe search (five false passes under overhangs), daylight undead burning twice (nine passing scenes lost; needs kiting first), horizontal escape. Native: the 2 ms pacing floor as an exact-match comparison (#1283). Behavior: #996 and #930 as above. E-46's live comparison showed no clear effect despite passing fixtures.

## Decisions

- Native Minecraft is the authority; the simulator advises. A fresh, frozen native cohort comes before more simulator calibration ([spec](../simulation-fidelity/phase4-fresh-cohort-spec.json)); its capture workflow stays in dry-run until Mathew approves the runner time (about 3.5–5 runner-hours).
- A native comparison is judged by rates over counted repetitions with the bar written first. One differing fixture in one paired run is expected by chance.
- A red fixture is read (XML, log, ledger) before any re-run, and the reading is recorded.
- Recording is off by default until recorder-on against recorder-off is measured on matched seeds.
- Archived is not approved: every archived row carries `trainingApproved: false` until a separate review and split assignment.

## Next actions

1. Read the first archive run's summary (archived, already archived, expired, failed, bytes); dispatch it a second time and require zero new sources. Record the counts in the experiential-learning handoff.
2. Land #1291 (the load read's inputs) and claim E-74's first slice; repeat the eight-player baseline on current main exactly as [compute.md](compute.md) states before changing anything.
3. Counted repetitions of the five most variable fixtures at unchanged pacing, then the admission trace (hypothesis 1).
4. Review the specialist's recorder PR: no behavior change, no tick-path IO, privileged world data kept apart from observations.
5. E-40, from the transition note, in its order: publish e40c22 on its card (reading only), read the weekly main-against-main gate of 3 January (the first with #1272), then land F-25c6i10 and F-25c4eo11. No ladder batch without Mathew's word.
6. Mathew left these to the lead (2027-01-02): runner time for the fresh cohort capture, the next ladder batch, and the eight test-scene decisions in the transition note. Decide each with its bar written first, and record the decision here. Agents are started per task as needed, sparingly.

## Blockers

- GitHub environment secrets are not readable from a Claude session. The private dataset is readable through a read-only token saved on the Kindred cloud environment (never in Git); writes go only through the archive workflow.
- Full native suites run only in CI (about 35 minutes a shard, six shards).
