# CI efficiency: Build and test (2027-01-02)

Enabling dependency for every research pillar: shorter waits between a change and its evidence. Nothing here
changes a test, the shard plan, pacing, or branch rules. Source: `110e5c7b3`, read with REST `gh api`.

## Measurements

Seven successful full runs of `build.yml`: 53234713389, 53235603267, 53237079085, 53240327913, 53241341573,
53245479981 (main), 53245497329.

| Quantity | Mean | Range |
| --- | --- | --- |
| Runner-minutes per run, all jobs | 231 | 222 to 241 |
| `junit` job, minutes | 18.4 | 12.6 to 24.9 |
| One native shard, minutes (42 shard jobs) | 35 | 31.1 to 40.4 |
| Slowest shard divided by the run's mean shard | 1.10 | 1.06 to 1.18 |
| Slowest shard minus the mean shard, minutes | 3.4 | 2.0 to 6.1 |

**Setup against tests** (two shard logs, run 53245497329, shards 1 and 4): job start to test server start took 68 to
77 seconds, including Gradle configuration and compilation; the tests then took 34.5 and 38.8 minutes. Setup is
about 3% of a shard. In all seven runs' step timings, the steps other than the test step take under a minute.

**Caching already works.** `gradle/actions/setup-gradle@v4` restored the Gradle home, dependencies and transforms
(cache hits in both shard logs and the `junit` log). Nothing to add.

**Concurrency is already set.** PR runs cancel superseded heads, main runs are never cancelled while running, and
`push` triggers only on main, so no commit is run twice. A cancelled run shows `build: failure` because `build` has
`if: always()` (runs 53240515117, 53239125755, 52887455065).

**Documentation-only PRs ran everything.** `changes` had one fast path, for dashboard files. In the last 100 PR
runs (2026-12-28 14:49 to 2027-01-02 04:45 UTC), 14 changed only `docs/`, root `*.md` or dashboard files, beyond the
existing dashboard-only path. Their `junit` and shard jobs used 3,387 runner-minutes, re-run attempts included.
Of the 11 not cancelled, 6 had a failed shard in some attempt (cause not examined).

Runs: 53243942988, 53241341573, 53240515117, 53239125755, 53234713389, 53234041326, 53132205459, 53108033266,
53107159381, 53102531342, 53075152903, 53065408074, 53034085740, 52887455065.

## Change: documentation-only pull requests skip `junit` and `gametests`

Sound because nothing those jobs run reads `docs/` or a root Markdown file:

- Searched the Java test sources (`src/test`, `src/gametest`, `companion-testkit`, `kindred-world-design`) and Gradle
  files. JUnit file reads are under `src/` or test resources; GameTest replays are gametest resources.
- `companion-server-adapter/build.gradle` does read `docs/evidence/eval` replays, in `processCorpusResources`.
  `clean build` compiles the corpus sources but does not run that task (no such task line in the `junit` log), and
  `runGametest` does not either. The corpus gate is a separate workflow, unchanged.
- `support` does read `docs/` (tracker and evidence references), so it still runs.

| Pull request changes | `changes` | `support` | `dashboard` | `build` |
| --- | --- | --- | --- | --- |
| Only docs or root `*.md` | runs | runs | skipped | runs, passes, says what it skipped |
| Docs and dashboard | runs | runs | runs | same |
| Only dashboard (as before) | runs | skipped | runs | skipped |
| Tools only, Java, manifest, workflow, nested `README.md` | runs | runs | by path, as before | full, as before |
| Push to main, any files | runs | as before | skipped | full, as before (dashboard-only: skipped) |

On the skip path `build` fails unless `changes` succeeded and `junit` and `gametests` were both skipped. Checked by
running the `changes` script with a stub `git` on 13 file lists for both events, and by parsing the YAML. Not
checked: a live documentation-only run, which needs this on main first (this PR changes the workflow, so runs full).

**Expected saving:** about 229 runner-minutes per documentation-only PR run, and about 35 minutes less wait (to the
few minutes `changes`, `support` and `build` take). The 14 sampled runs would have used almost none of their 3,387
`junit` and shard minutes. The repository is public, so this is runner slots and waiting, not a bill.

**Counts against it:** a documentation-only merge followed by a main failure that the documentation change caused;
or a build step or test that starts reading `docs/` or a root `*.md` (take that path off the list in that change).

**Costs:** documentation PRs no longer add repeat samples of unchanged code to the fixture ledger, and upload no
development jar or validation artifact. A passing `build` on such a PR says nothing about the mod's state on main.

## Proposals, not implemented

| Proposal | Measured value | Why it waits |
| --- | --- | --- |
| Build once, shards reuse the jar or classes with a SHA-256 | At most about 1 minute a shard, 6 a run (3%) | Loom launch setup is per checkout; not worth the risk. Recommend dropping |
| Refresh `gametest-times.json` (`support.py shard-times`) | Slowest shard about 1.6 minutes shorter (0.1 to 4.1), no runner-minutes | Changes which classes share a server; lead review. 40 of 573 classes have no time |
| Cancelled runs should not report `build: failure` | Clearer signal, no minutes | With `!cancelled()` the job would be skipped, which can satisfy a required check; unverified |
| `gametests` waits for a compile or `junit` job | None shown | Compile errors already stop a shard within its first 2 minutes; waiting for `junit` adds 12 to 25 minutes to green runs |
| Skip native jobs for some `tools/` folders | Not measured | Needs a folder-by-folder audit; `tools/support-batch-01` drives this workflow |
| Skip native jobs on documentation pushes to main | About 229 minutes a merge | Main is the baseline, and the corpus gate restores the cache main's `junit` saves |
| Merge queue instead of "branch must be current" | Not measured | Branch rules are the owner's |

How the balance saving was worked out: for each run, assign classes by the median case times of the other six runs with
`shard_plan`'s greedy rule, then sum that run's case times per shard and compare the largest with the current plan's.

Also seen: an empty diff counts as dashboard-only and skips `support` and `build` (unchanged here).

## Review, 2027-01-02: the classifier fails closed

An independent review on the coordination issue (#1299) pointed out that `! grep -qv …` also reads grep's error status (2) as
"nothing off the list". The step now skips only on grep's exact status 1. Checked by hand on sample file lists with the same
expression:

| File list | Result |
| --- | --- |
| `docs/a.md`, `README.md` | skip |
| `docs/a.md`, a Java file | run |
| a Java file deleted and `docs/X.md` added (a move out of the code, listed without rename detection) | run |
| empty list | run |
| `docs/a.md`, `dashboard/x.js` | skip native; the dashboard check still runs on its own condition |
| `tools/eval/README.md` (Markdown outside the root and `docs/`) | run |
| `.github/workflows/build.yml` | run |
| a list that cannot be read | run |

A `git diff` that fails stops the step (`bash -e`), so the run fails and nothing is skipped. Still not verified live: that needs
this change on main and a documentation-only pull request after it.
