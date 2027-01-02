# Lead engineering state · Claude → next lead

Updated 2027-01-02 11:20 UTC by Claude (lead) · F-22c277, E-74, F-26-index · experimental validity for every [research pillar](../research.md)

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

The newest state is always the description of [#1299](https://github.com/Mathew-O/Kindred-MC/issues/1299). This table is the fallback.

| Item | State on 2027-01-02, 11:20 UTC |
| --- | --- |
| main | `89050884e` (#1324). Merged this day: #1314 (two behavior repairs, F-25c4ig a vine it is shut in behind and F-25c4ea5 the climb by night; they aim at about 217 of e40c22's 740 stuck minutes, and no full game has shown it), #1320 (onboarding), #1324 (no change in play: steadier scenes, the stuck line, lost time, the scoreboard, hand-over outcomes) |
| **One player first** | The owner, 2027-01-02 10:45 UTC: one player is brought as far as it goes; teamwork is taken up later. Existing teamwork stays. No new teamwork behavior after F-25c4ij and #1305. E-40 keeps its three-player protocol and reserved seeds. The reference for comparisons is one-player games ([plan](../evidence/F-26f-same-build.md)): a six-game pilot on `89050884e`, then 60 or 120 games on ten worlds and one build |
| How work lands | One suite for several pieces ([merge guide](merge.md)): a specialist pushes a branch and sends its SHA and description lines; the lead reads it, opens one combined PR, and squashes it pinned to the tested head. A full suite is green at the first try about every second time (84 of 137 since 28 December; the count is `docs/evidence/ci-intermittents-0102.md` on `claude/scoreboard-2-0102`) |
| Counting places | Three at once. Now: the two hand-over repairs together (F-25c4ij with #1305: on `1b53dbbac` one judged play of 40 rounds failed, FULL at start 26, run 53288807282, so they are mended and counted again from zero; a counting run shows green whatever its plays did, so counts are read from the plays), the pickaxe from a Nether stem (F-25c4io), the builder below its floor (E-08c1, its guard counted again from a bar written first). Waiting or counting next: F-25c4il (food walk), F-25c6n34a (lava), F-25c4ip and F-25c4iq (the kit after a death), E-75a (sight), E-75b (swing) |
| Next combined PR | #1305 with F-25c4ij when their joint 40 pass; `claude/scoreboard-2-0102`; E-08c1; `claude/choice-record-endings-0102` (#1325) when its 40 and five worlds are in; #1319 (respawn repair) when its guards, 40 of 40 and the five E-73 worlds against its written prediction are done |
| Open play (E-73) | Baseline recorded: 0 projects in 5 of 5 worlds. The recorder shows why: 68 of 105 starts had one kind on offer, and no pair went both ways. Design for the first self-directed slice: `docs/proposals/wants-first-slice.md` on `claude/slice2-design-0102`, approved with five changes (wants named by reason, staying with a choice, both controls play the pairs). It needs #1319 and F-25c4il on main first. The five held-out seeds are unrun |
| Fairness (E-75a, E-75b) | Two advantages over people found by Client body: furnaces and chests used through walls, and full-strength hits straight after digging or placing. Both are being removed; past scores were earned with them |
| Client body (E-75) | Steps 1 and 2 accepted. Step 3, the proof, waits for the owner's own word to the lead on the SYS-01 and D1 wording; a board post saying he approved is not that word |
| Waiting for the owner | The SYS-01 and D1 wording; later, Minecraft's terms for a client body. Not urgent: whether the 22 December simulator labels are retired or kept beside the new ones, and the recorder on by default |
| Scheduled tasks outside Git | Hourly: the lead at :58, and Client body :48, Research Data :50, Intelligence :52, Simulation :54, World & Social :56. A session's reminder can't be edited from another session |
| Parked, not to be revived without new code | #996, #930, #501, #254 (corpus gates), #1020, #1283 (pacing: compare by rate, and remove its probe workflow before any merge), #1296 (paused at 18 a side), #1316 (bar missed) |
| E-40 | Exit bar not met: stuck time and deaths. Newest batch e40c22: 68 deaths, 740 stuck minutes of 7,200 player-minutes. Reserved gate seeds 174715391, 975300345, 1558755810 are never used for tuning or capture |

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

1. Read each count as it ends against its written bar; a miss stays on the page, and a guard missed as written is counted again from a bar written first, never explained away.
2. Open the next combined PR when a behavior piece is ready, with every waiting docs and tools branch in it.
3. #1319: review the worker's hand-back, run the five E-73 baseline worlds on its final head against its written prediction (about 90 quick later deaths; 188 or more counts against), then merge.
4. Slice 2: read World & Social's second version of the design, then review its build. Test 1's columns are agreed with two changes (the gap between mornings must be wider with the past than without; giving up is not following through).
5. Kit after a death ([read](../evidence/kit-after-death.md)): the first choice, "a walk begun is finished", was withdrawn the same day, as the staged case showed the turns lost no kit. Now: F-25c4ip removes the server-only reading of what a mob by the kit sees; F-25c4iq goes back the way it came, keeping its remembered way in over the death. A log line at each waking after a death says how far the kit is and whether it knew a way. The walk has its ends: a second death within sight of the kit ends it for good.
6. Every merged repair names the run that will read what would count against it, and brings its reader (`docs/evidence/marks-0102/read.py` for #1314's two). The one-player reference games are that run.
7. Weekly corpus gate: its first verdict on or after 2027-01-03 04:17 UTC.

## Blockers

- GitHub environment secrets are not readable from a Claude session. The private dataset is readable through a read-only token saved on the Kindred cloud environment (never in Git); writes go only through the archive workflow.
- Full native suites run only in CI (about 35 minutes a shard, six shards).
