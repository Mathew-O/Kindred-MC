# Development operations

Updated 2027-01-02 by measurement worker → Engineering Lead · F-22 (CI tooling) · dependency for every pillar: time from hypothesis to evidence

## Resume prompt

> Read this note and `docs/evidence/ci/ops-report-2027-01-02.json`. Choose one cost below, state what result would count against the change, and remeasure with the same command on a fresh cache after it lands. Do not lower an acceptance bar or drop a required check.

## State and recovery

Script `tools/support-batch-01/ops_report.py` (tests beside it), branch `claude/ops-report-0102`, draft PR until reviewed. Read-only `gh api`. Raw responses are not committed; a fresh cache reads them again (about 2,300 calls, 40 minutes).

```
python3 tools/support-batch-01/ops_report.py --days 14 --cache DIR --out ops.json --markdown ops.md
```

## Evidence and decisions

Baseline, windows ending 2027-01-02 05:19 UTC. It measures engineering process only.

| Measure | 14 days | 7 days |
| --- | --- | --- |
| PRs opened / merged / closed unmerged | 747 / 704 / 37 | 308 / 315 / 22 |
| Merged per day | 50.3 | 45.0 |
| Hours to merge, median / p90 (merged PRs) | 3.3 / 8.8 (n=704) | 3.8 / 12.1 (n=315) |
| Build and test runs, pull_request / push | 1,372 / 133 | 483 / 51 |
| success / failure / cancelled (finished runs) | 821 / 196 / 486 of 1,503 | 294 / 75 / 163 of 532 |
| Wall minutes with native suite, median / p90 | 39 / 81 (n=1,004) | 43 / 64 (n=357) |
| Queue seconds to first job, median / p90 | 31 / 491 (n=1,454) | 41 / 488 (n=526) |
| Red verdicts among runs with the native suite | 195 of 1,005 (19%) | 74 of 357 (21%) |
| Native suite runs per merged PR, median / p90 / max | 1 / 3 / 19 (n=701) | 1 / 3 / 19 (n=279) |
| Runs with a re-run attempt; of those ended green | 248 of 1,505; 185 | 104 of 534; 84 |
| Shard medians, slowest / fastest | 1.41 (five then six shards, mixed) | 1.03 |
| Build and test job minutes | 190,394 | 89,704 |
| Wasted: cancelled + superseded | 27,301 + 42,575 = 37% | 11,824 + 16,843 = 32% |
| Docs-only PRs among PRs with runs | 130 of 715 | 46 of 286 |
| Native suite runs on docs-only PRs | 222 of 1,319 | 71 of 471 |
| Their runner-minutes | 20,357 | 6,207 |

Setup steps in a shard (14 days, n=5,249): checkout 3 s, JDK under 1 s, Gradle setup 6 s, so setup is not the cost. The `junit` job's build-and-test step has a 1,100 s median (n=1,012). A shard's compile time shares a step with its tests and is not available.

"Wasted" is job minutes of cancelled runs, plus pull_request runs of a since-merged PR on a head other than the one merged. It includes real iteration (a fix pushed after review or a red run), not only stale-branch rebuilds.

## Largest measured costs

Ranked by 14-day Build and test runner-minutes. The rows overlap; do not add them.

1. Superseded heads of merged PRs: 42,575 min (266 runs). Test fewer intermediate heads, for example by batching merges.
2. Cancelled runs: 27,301 min (486 runs, 32% of finished runs). Start the shards only once a head is meant to merge.
3. Docs-only PRs running the native suite: 20,357 min (222 runs, 11% of all). Skip shards for docs-only changes while the required check still reports.
4. Red native verdicts: 19%, and 185 re-run runs ended green, which suggests intermittents but does not prove them. Rank fixtures with `fixture_ledger.py`.
5. Outside Build and test, unranked: Corpus gate 314 runs and 39,963 elapsed minutes; 130 `*reps*` workflow files, 417 runs, 12,093; E-40 probe 45 runs, 3,326. Read their jobs before ranking.

## What the API could not tell

- Runner-minutes outside Build and test: jobs were not read. Their figures are run elapsed time, which includes queueing and counts parallel jobs once.
- Claude or other model usage, agent idle time, duplicated investigations, context use.
- Time spent diagnosing failures or resolving stale branches, and whether a red run was a regression or an intermittent.
- Why a run was cancelled, or why a head changed. Research milestones and findings per experiment.
- Attempt-level history beyond what job listings keep; in-progress runs are left out of verdicts.

## Next action

The lead picks the intervention. Rerun both windows on a fresh cache a week after it lands and compare the same rows.
