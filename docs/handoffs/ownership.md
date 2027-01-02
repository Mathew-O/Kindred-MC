# Team ownership

Updated 2027-01-02 by a temporary audit worker → Engineering lead · all [research pillars](../research.md) (coordination dependency)

## Resume prompt

> Read AGENTS.md, this page and your role's handoffs below. Fetch main and check every head named here before acting. Take only work your role owns. Record results in the topic handoff and push after each one. Stop at your assignment's completion condition.

## Permanent roles

| Session name | Was | Owns |
| --- | --- | --- |
| `01 · Engineering` (lead) | new lead; absorbs REFACTOR, CI GREEN | Technical direction, architecture, research priorities, integration, repository quality, code review, GitHub Actions reliability, experimental method, cross-role coordination, roadmap, final acceptance |
| `Intelligence` | STRONGHOLD; absorbs LOOPS, NETHER LAVA | Goal formation, decisions, planning and replanning, survival, combat and threat assessment, resources, crafting and progression, failure recovery, long-term memory, adaptation, navigation decisions, experience-driven learning architecture. General capabilities; no per-mob or per-dimension agents |
| `Simulation` | CI SPEED; absorbs RUNNER 2 | Rust engine, Java–Rust parity, native simulation fidelity, calibration, fresh cohorts, GameTest performance, evaluation throughput, runtime profiling, pacing research (#1283), Kindred-50 / E-74. Native Minecraft is authoritative; no gain bought with reduced player capability |
| `World & Social` | FACTIONS A; absorbs CENSUS 2, MODES, COMMS B | Exploration, environment, building, shelter, settlement, communication, cooperation, trading, factions, relationships, multiplayer and group dynamics. No fixed personalities or professions |
| `02 · Research Data` | the former lead | Research dashboard, Hugging Face archive, universal experience recorder, training-data quality and coverage, research continuity. No model training without separate authorization |
| `Client body` | new, 2027-01-02, approved by the owner | [E-75](client-body.md) only: what it takes to join a server as an ordinary client. A project session, one at most, retired when its steps are done; it owns no runtime file |
| `DESIGN (yours)` | unchanged | The owner's protected design session. Engineering does not manage it |

**No-goal runs (E-73) are open** since the owner lifted the hold on 2027-01-02. The recorded baseline and the five held-out seeds are preserved.

**Every session here follows [joining the project](onboarding.md)** and reports hourly, Design excepted. The live roster, with each session's minute, is on [the board](https://github.com/Mathew-O/Kindred-MC/issues/1299).

## Former sessions

Read 2027-01-02 from session records and `git ls-remote`. "On GitHub" means the remote head equals or contains the session's newest recorded commit. Uncommitted files cannot be seen from outside a session.

| Former → successor | Branches (`claude/…`) and recoverability | Open question or work | Disposition |
| --- | --- | --- | --- |
| CENSUS 2 → World & Social | All on GitHub: `f22c135-census-ch-1220` e90f522, `f25c6j2a-cases-1223` ba85f93, `f25c6n10-below-deck-1222` 554d758, `f22c135k1-code-wip` f3402b7, `f25c6n31-table-near-1228` 91e1161, `f25c6i38-off-magma-1228` d02d043, `f25c4if-swim-under-way-1228` 874eb04 | The three 1228 fixes below | Archive-safe. It reports only never-merge trial code left local |
| NETHER LAVA → Intelligence | All recorded heads on GitHub: `lava-sea-1221` 2c8789a, `portal-above-1221` 3b6d7cc, `portal-climb-1221` bff04dd, `nether-lava-1220` b34ed5a, `nether-census-rows-1221` 26d7f7a, `n5b-park-1221` 015e672, `food-floor-1221` ab34c17 (remote ahead), `f25c6w-hole-read-1228` 3c5a487 | e40c22 Nether deaths unread; hole-trial docs need a PR | Archive-safe. Stopped by the weekly limit; its unpushed flag is unexplained |
| REFACTOR → Engineering | No branch record. #1257 and #1259 merged | None recorded | Archive-safe. Stopped by the weekly limit; local leftovers not checkable |
| RUNNER 2 → Simulation | `e40c22-card-1228` 4a1c1a9 on GitHub, unmerged. #1261 merged | e40c22 results not filled into the card | Archive-safe. Record shows nothing unpushed |
| COMMS B → World & Social | All on GitHub: `f25c6k53-own-portal-below-1228` e8571bd, `f25c6k54-no-step-1228` e2a2d43, `f25c4ea6-trip-clock-1227` 8c5e989 | k53 count not begun; k54 build or rest; ea6 waits for the owner | Archive-safe. Record shows nothing unpushed |
| LOOPS → Intelligence | No branch record. Its pushed branches carry its session link, e.g. `f25c6k35-why-not-line-1227` 761a4c0 | None recorded | Archive-safe. Stopped by the weekly limit; local leftovers not checkable |
| MODES → World & Social | All on GitHub: `movement-1228-rods-kept` 79d04bb, `movement-1228-pillar-grass` 6c1adb2, `movement-1215-struckbackoff` 42aa3cc | Is the later End-fight sticks crafting acceptable before the PR? | Archive-safe once the question is carried over (it is, here) |
| CI GREEN → Engineering | `ci-green-1228-rows-3` on GitHub is 7fff2cc (merged, #1219). A later "F-22c276 done" row commit is on no remote branch | Main still shows F-22c276 in review | Archived 2027-01-02 once that commit was pushed (see Retirement). Stopped by the weekly limit |

### Retirement, 2027-01-02

All eight former sessions are archived (archived, not deleted; a session can be unarchived, but its container and any uncommitted files are gone). Before archiving, each stopped session was asked once to push what it held. Every branch below was read back from GitHub. None is for merging as it stands.

| Former session | Saved at retirement | Left behind on purpose | What the successor needs |
| --- | --- | --- | --- |
| REFACTOR → Engineering | `claude/retire-refactor-0102` 6d8dc51bb (F-25c6v5 trial page, docs), `-a` fd2fd4872, `-b` cd3ce6b40, `local-505-joint` cf310cc60 (old joint test builds). `claude/f25c6k55-farther-starts-1228` 5766220af has no PR | Uncommitted edits in about 15 scratch worktrees | One play a side says little for a search change: redrawing F-25c6v5's 24 pairs, nine in ten ratios lay between 0.55 and 1.30, so a 1.2 mark needs several plays a ground. Read F-25c4ie again on the first ten full games with F-25c4ic |
| LOOPS → Intelligence | `claude/retire-loops-0102` dac5e7f8c (a docs line for F-25c4fn, two kept climb scenes), `claude/retire-loops-0102-stash` a8c5d7264 (a 20 Dec stash, never compared with main) | About 15 baseline checkouts, checked against main by file name only | Never begun: the fortress trips in e40c22 beside the forty games before (`docs/evidence/eval/fortress-stages/again.py`, `empties.py`). Trips turned home for food before a blaze were 11 of 30 in e40c21 and nothing queued reaches it. Held players with no pickaxe and too little wood were 36 of the longer look's 54 stuck minutes |
| NETHER LAVA → Intelligence | `claude/retire-nether-lava-0102` aee270e3a (start at `docs/evidence/handoff-nether-lava/README.md`), `claude/f25c4fh-fire-counts-1223` f1e18a81e, `claude/f25c6n14-blaze-bar-1223` ba22b2069, `claude/blow-carry-1222` f57381b2c. `claude/f25c6w-hole-read-1228` 3c5a487fd (docs, rests F-25c6w and F-25c6w3) has no PR | A 0.9 MB patch of an old main checkout, kept moments, seed-built ground | e40c22 is unread for F-25c6n46 (toe-held edges). Its mark, written before: over twenty games from e40c22 on, 0 such deaths done, 1 read, 2 or more back. Baseline: 24 of 115 deaths in `docs/evidence/eval/nether-beginnings.md` |
| CI GREEN → Engineering | `claude/retire-ci-green-0102` 7684a7776 (F-22c276 set to Done; 36 train-merge files in `docs/evidence/ci/train-scripts/`), and its `claude/ci-green-12*` side branches | Small edits in four old worktrees; nine one-off scripts | The list of known CI failures, each by its exact sign, is in no committed file: its last form is the body of #1267. A red by any other sign is a new fault, and so is one that list calls mended. Train 95 was on main at ab463b5d7; train 96 was never cut. Three of its questions stay open: git permission rules, F-22c82 (villager), F-22c225 (fall death) |
| CENSUS 2, MODES, COMMS B → World & Social; RUNNER 2 → Simulation | Branches in the table above, already on GitHub | CENSUS 2: trial code only, by its own account | As in the table above |

### Retained sessions

| Role | State | Open question |
| --- | --- | --- |
| Intelligence | Recorded heads on GitHub (two remotes ahead). About 43 old test folders hold uncommitted trial edits, unchecked | May the night-climb and head-out-of-water fixes go to PRs with their counts as they stand? |
| Simulation | Recorded heads on GitHub; `ci-speed-1221-logskeptout` is gone but its commit 94f945d is on `DO-NOT-MERGE-*` branches. Record flags unpushed work | May the three cave tests (F-25c4gc), and the hand-dig tests (F-25c6n25), start from changed scenes and recount? |
| World & Social | Recorded heads on GitHub; `m06m3a-read-1219` is gone but its commit 2933f74 is on `DO-NOT-MERGE-*` branches; `f25c6p25-leftbe-1228` 799d839. Record flags unpushed work | Waits for F-25c6i38 to reach main |

## Unfinished work, by owner

Rows follow their subject, not the session that started them. Heads and next steps are in the [transition note](lead-transition.md#unfinished-work).

| Owner | Rows |
| --- | --- |
| Intelligence | F-25c6i10, F-25c4eo11, F-25c6n50, F-25c6n31, F-25c6i38, F-25c6k53, F-25c6p25, F-25c4if, F-22c268, F-25c6k54, F-25c6w hole-trial docs |
| Simulation | e40c22 card, CI speed, pacing, evaluation throughput, corpus gate |
| World & Social | Factions, modes, Wire, Knowledge Web, Chronicle, census |
| Engineering | CI health, refactors, F-22c276's status row |

Its [owner decisions](lead-transition.md#decisions-waiting-for-the-owner) and [do-not-repeat list](lead-transition.md#do-not-repeat) bind every role.

## Who decides

The owner's standing instruction of 2027-01-02: he is seldom available, Engineering runs around the clock, and Engineering answers the other sessions' questions at its discretion. **Only a decision that changes how players behave is left to the owner.**

- **Engineering decides:** test scenes and their counting, evaluation and CI tooling, batches and runner time, documentation, archive and dashboard work, the order of work, and whether a change is ready for review.
- **The owner decides:** merging any change to what a player chooses or does in play (decision, survival, combat, navigation, social and mode rules), model training or training approval, spending, privacy, and anything irreversible. Engineering prepares these with the evidence, the bar written before the run, and a recommendation, and lists them under "Decisions waiting for the owner" on the [lead page](lead.md).
- **Development does not stop.** Autonomous development continues around the clock in some form unless the owner says stop. A check-in picks up the next unblocked task on the [lead page](lead.md); it does not only report. When nothing can move, it says which wait is holding and why.
- **Milestones go to the owner's Design session** as short notes for him to read (a merge that changes what the project can do, a baseline result, a decision waiting on him). They ask nothing of that session.
- A default-off switch that changes no existing run is tooling. Turning it on by default is a behavior change.

## Rules

- At most three permanent engineering specialists. A permanent role need not be running.
- A temporary worker has a specific assignment, bounded scope, completion condition, owner, documented result and retirement.
- Prefer lower-cost models for monitoring, log reading and docs. No standing polls.
- One owner per subsystem. Cross-role changes to shared runtime files (`PlayerRuntime`, `PortalRunCampaign`, [the tracker](../feature-spec.md)) go through Engineering.
- Merges follow [merge.md](merge.md).

## Where each role resumes

| Role | Handoffs |
| --- | --- |
| Engineering | [lead state](lead.md), [transition note](lead-transition.md) |
| Intelligence | [transition note](lead-transition.md), [experiential learning](experiential-learning.md), [open-ended play](research.md) |
| Simulation | [Rust](rust.md), [phase 5 fidelity](phase5-simulation-fidelity.md), [compute](compute.md) |
| World & Social | [lead state](lead.md), [transition note](lead-transition.md) |
| Research Data | [dashboard](dashboard.md), [experiential learning](experiential-learning.md) |
| Client body | [client body](client-body.md) |

## Next action

Engineering confirms the three open questions with the owner, redoes or drops the F-22c276 row, then retires the sessions marked archive-safe. Update this page when a role, owner or open question changes.
