# KINDRED · Evaluation Intelligence

Static companion to F-26 / F-26c and E-40. The intended [Pages site](https://mathew-o.github.io/Kindred-MC/) is served from the repository path. The dashboard reads evaluation evidence only. It has no authority over Minecraft, qualification, allocation, model providers or the canonical checklist.

## Activation and normal operation

1. In [Pages settings](https://github.com/Mathew-O/Kindred-MC/settings/pages), select **GitHub Actions** as the publishing source. Preserve the current Pages deployment and environment restrictions.
2. Merge the reviewed feature PR. A main push touching the dashboard, a completed E-40 probe, six-hour reconciliation or a manual dispatch on main starts [Evaluation dashboard](https://github.com/Mathew-O/Kindred-MC/actions/workflows/dashboard-deploy.yml). The workflow serializes updates. Every run reconciles the list, so coalesced triggers recover on the next pass.
3. Verify the deployment environment URL, snapshot date, latest batch and Actions links. No periodic uploads or configured API key are needed.

Standard GitHub-hosted Linux Actions and public Pages normally have no incremental charge for a public repository. Budget four scheduled refreshes a day plus event runs. Typical work is Python normalization and comparisons, an npm build and a Chromium smoke test. First backfill can transfer gigabytes of artifacts. Active tabs use the public GitHub API. No paid runner, LLM, server or database is provisioned.

## Data flow and trust

* The collector runs trusted main in a read-only job. It discovers E-40 attempts, jobs and artifacts, handles paginated lists, and indexes repository summaries plus historical summary blobs reachable via Git. Git history dates represent evidence commits. The newest matching attempt per workflow ID replaces the previous result. The same artifact is skipped on subsequent runs. Exact duplicate repository summaries are collapsed by content digest. Distinct workflow IDs count separately even if they share seeds or a build name.
* ZIP files are never extracted. Path, symlink, duplicate, member count, download and expansion limits apply. Only selected files are read. No JAR, downloaded script or console is executed. Summary JSON takes precedence. Legacy Markdown uses compare.from_markdown. Whole eval records can fall back to score.score with external metrics disabled, and remain unqualified when start conditions are uncertain. The seed record reader handles repeated staged trials. Untrusted strings are projected onto bounded identifiers and known scenario, player, cause and action vocabularies. Tracker and merge excerpts come from public repository metadata. No raw logs, chats, keys, inventory text or subscription information go to Pages.
* The normalizer validates batch schema v1 before replacing data.json. It uses score.STAGES, score.spread, and score.stuck_kind. Only visible watchdog positions with matching recorded coordinates get prior action terms from the last 60 player lines. These are limited context, not proof of cause. They may differ from the scorer's clock-based classification. Incidents without a reliable tick link stay grouped by player and world.
* The [dashboard-data branch](https://github.com/Mathew-O/Kindred-MC/tree/dashboard-data) holds the compact public dataset and paired reports. Keep it separate from main. Only the archive job has contents write permission. Builds read the normalized artifact without credentials. Only the final Pages job receives Pages and identity permissions. No PR code runs in the publication jobs. Dashboard-only diffs skip mod jobs, mixed diffs retain them.
* The versioned document contains batches, runs, CI, workload, merged PRs, tracker rows, stage names and cached reports. See src/data.ts and ../tools/dashboard/schema.json. The browser computes selected-world totals and rankings. GitHub live status polls the last 30 probes while visible, every two to six minutes with rate-limit backoff and a cache. Job detail covers at most two runs and 100 jobs each. A failed check leaves gameplay snapshots usable. Job timestamps are runner wall time, hosts.md is simulation time, and the JAR commit is distinct from the workflow dispatch.
* Only completed earned runner batches with matching explicit scenarios and tick budgets enter paired inference. compare.py supplies the six F-26c measures, exact sign tests and 10,000-draw median bootstrap intervals. The overview requires the same seeds. Its deltas compare batch medians, which differ from the median of paired differences. The count of adverse metrics is a screening aid. Neither a PR association nor an observed change establishes causation. Time-to-stage uses direct records, so rates can increase across adjacent stages. The scorer's paired portal and Nether indicators instead use furthest index.
* Stuck time includes recorded latched ticks. Watchdog categories receive only three minutes per counted spell. Navigation counters and death contexts overlap other observations. Missing categories, telemetry and completion flags are never evidence of success. Player-hours assume each starter participates throughout. CI counts use the latest 100 workflow starts. Merge history samples the latest 100 closed PRs. Tracker text filters are discovery aids. The checklist and linked evidence govern qualification.

## Local verification

From the root, with Python 3.12, Git and Node 24, run the following commands. A branch checkout provides a snapshot without access to workflow artifacts.

```sh
git fetch origin dashboard-data
mkdir -p dashboard/public
git show FETCH_HEAD:data.json > dashboard/public/data.json
python -m pip install jsonschema==4.25.1
python -m unittest discover -s tools/dashboard/tests
python -m unittest discover -s tools/eval
python -m unittest discover -s tools/view/tests
python tools/dashboard/goals.py
python tools/view/publish.py --offline
cd dashboard
npm ci
npm run build
npx playwright install chromium
npm test
npm run dev
```

Set CHROMIUM to a local Chromium executable if required. Set SHOTS to a directory for desktop and mobile captures, or GOALS_SHOTS for Overview and Goals captures. The smoke suite uses the production /Kindred-MC/ path and intercepts the live status API and uses isolated playback fixtures. To refresh locally, run python tools/dashboard/collect.py from the root with gh authenticated for Actions read access. Full history needs a non-shallow clone. Private ZIP replay caches stay outside the project.

## Goals tab and plain-English presentation

* Tests of what a page shows read `dashboard/tests/batches.json`, three measured batches kept fixed: two of a team and one of one player. Only the walk through every page (`Production Pages navigation`) reads the newest collection, so a batch that breaks a page still stops the deploy.
* `tools/dashboard/goals.py` generates `dashboard/public/goals.json` directly from the authoritative checklist (`docs/feature-spec.md`), `release-manifest.json`, verified `docs/evidence/` files and the latest complete earned batch in `dashboard/public/data.json`. `tools/dashboard/goals_map.json` only maps the nine research and engineering categories (`01`–`09`) to canonical feature IDs; it does not duplicate statuses, percentages or achievements.
* Behavioral research objectives (`01`–`08`) and engineering foundations (`09`) are counted separately. Survival progression benchmarks (`08`) are marked subordinate to open-ended autonomy. Percentages count unique checked checklist items divided by mapped items — never an arbitrary autonomy score. Output is validated against `tools/dashboard/goals.schema.json`.
* `dashboard-deploy.yml` runs `goals.py` in `collect` and passes `goals.json` via the `normalized` artifact without committing it to `dashboard-data`. `build.yml` runs `goals.py` before PR Playwright checks.
* Section headings include short plain-English descriptions (`Panel` `description` prop) and accessible `InfoTip` tooltips (hover, keyboard focus, `Escape` and mobile tap) rendered in a viewport-clamped portal so technical terms and identifiers remain understandable without clutter.

## Recovery and limitations

* Retry a failed collection or deployment by dispatching the workflow on main. Existing Pages content remains until a deployment succeeds. A rejected new artifact gets an explicit rejected row and is retried. A failed rerun without a score retains earlier evidence as partial. Expired artifacts cannot be reconstructed. The initial import includes full seed detail for e40c22. The first online reconciliation fills in other available seed and JAR details.
* For damaged history, restore data.json from the last known good dashboard-data commit in a **new** commit on that branch, then dispatch. Never force-push or erase the history. Fix an incompatible schema by migrating the stored version before publishing. Check workflow permissions and Pages environment restrictions on authorization failures.
* [View Mode](../tools/view/README.md) offers optional E-40 telemetry recording, live spectating through a configured HTTPS relay and playback from Pages. A running workflow alone supplies job metadata. Historical F-27 scenes are single incident snapshots.
* No inventory reconstruction, time-alive estimate, inferred feature qualification or private provider usage is attempted. Historical data and paired reports grow over time. Monitor artifact size and reconciliation time before extending to other workflow families.

## Reading batch objectives

Select a batch on Overview or search Evaluations by objective, feature, outcome or commit. Expand Feature results for targets and observations. A trial verdict can cover both the control and the treatment. Relative arrows compare the selected batch with the preceding complete earned batch on identical seeds and settings. Arrows describe movement in the metric. A decrease in deaths is good. A goal with no comparable baseline has no arrow.

`tools/dashboard/sets.json` names batches that belong to one planned set, such as the two halves of F-26f's 120 games. The collector opens none of a set's artifacts, and shows no figure or recording of it, until every batch in it has succeeded or been played again as `<name>-again`. Then the whole set appears at once. Its runs are listed with `held`. GitHub's own run pages and artifacts stay public. Taking a set out of the file publishes what there is of it.

The collector rebuilds experiment details from public evidence on every refresh. It matches evaluation cards to the evaluated build and results to the run and build, reads tables with Mark and The count columns and links feature commits for builds on main. Historical study summaries in tools/dashboard/studies.json are scoped to the listed first attempts and build prefixes. The e40c22 card is pinned to its source commit. Its refill and portal checks used docs/evidence/f25c4ic/refilled.py and docs/evidence/eval/e40c19/by_its_portal.py on the ten seed console files. The four-category stuck-time gate needs additional evidence beyond the dashboard median.

A new run can show its commit list before an evaluation report lands. Keep the existing docs/evidence/eval/<batch>/card.md and notes.md conventions for automatic collection. Missing engineering objectives and unverified outcomes stay explicit. Older reports without structured targets may supply context only.
