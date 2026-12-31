# Handoff: Dashboard Overview Landing, Goals Tab & Plain-English Accessibility

- **Branch:** `feat/dashboard-overview-goals` (based on `origin/main` at `82f3f99d`)
- **Date:** 2026-12-31

## What was implemented

1. **Overview landing page (`dashboard/src/main.tsx`, `dashboard/src/style.css`):**
   - Added a compact `Kindred` introduction (`An open-source research project exploring whether an autonomous player can experience Minecraft the way a human would.`) with primary CTA `Discover the research ↗` (`#/research`) and secondary CTA `View project goals →` (`#/goals`).
   - Added a balanced 4×2 desktop (2-col tablet, 1-col mobile) **Quick access** card grid linking to `Research`, `Goals`, `Evaluations`, `View Mode`, `Failure analysis`, `Compare`, `Dragon progression` and `Players`.
   - Retained all existing evaluation stats, batch summary (`.hero`), deaths, experiment details, trends, progression, recent evaluations, priorities, context and cumulative totals unchanged underneath.

2. **Dedicated Goals tab (`#/goals`, immediately after `Research` in navigation):**
   - `dashboard/src/Goals.tsx` + `dashboard/src/goals.css`.
   - Summary strip: `Total tracked objectives`, `Verified objectives`, `Objectives in progress`, `Blocked objectives`, `Last updated`.
   - Explicit split separating **Behavioral research (01–08)** from **Engineering foundations (09)** so tooling progress is never conflated with gameplay capability.
   - Status filter chips (`All statuses`, `Verified`, `In Progress`, `Blocked`, `Planned`, `Insufficient Evidence`) and category dropdown (`01`–`09`).
   - Expandable category cards and objective accordions displaying verified achievement, remaining challenges, next measurable milestone, evidence level (`Planned`, `Implemented`, `Unit tested`, `Simulation verified`, `Verified in live Minecraft`, `Repeatedly demonstrated`, `Insufficient evidence`), live earned reach from the latest complete unarchived batch in `data.json`, checklist items linked directly to `docs/feature-spec.md#L…`, and verified `docs/evidence/` links.
   - Category `08 Survival Progression Benchmarks` is visually marked subordinate to open-ended research objectives.
   - Missing/unavailable `goals.json` falls back cleanly with a direct link to `docs/feature-spec.md`.

3. **Automated Goals generator (single source of truth):**
   - `tools/dashboard/goals.py` (stdlib + `jsonschema` validation against `tools/dashboard/goals.schema.json`).
   - `tools/dashboard/goals_map.json` maps the 9 research/engineering categories and 39 objectives to canonical feature IDs in `docs/feature-spec.md` without duplicating statuses, percentages or achievements.
   - `dashboard/public/goals.json` is generated on demand and remains gitignored (`dashboard/.gitignore`).
   - Wired into `.github/workflows/dashboard-deploy.yml` (runs in `collect`, triggers on `docs/feature-spec.md` and `release-manifest.json`, uploaded inside `normalized` without committing to `dashboard-data`) and `.github/workflows/build.yml` (`dashboard` job before `npm run build` / `npm test`).

4. **Plain-English accessibility across all tabs:**
   - Added `description` prop to `Panel`, optional tooltip text to `Metrics`, and accessible portal-rendered `InfoTip` component (`dashboard/src/ui.tsx`) supporting mouse hover, keyboard focus, `Escape`, mobile tap and viewport clamping inside `overflow: hidden` panels.
   - Added page subtitles and concise 10–25 word section/chart descriptions (stating whether higher or lower values are better) across `Overview`, `Evaluations`, `Players`, `View Mode`, `Dragon progression`, `Failure analysis`, `Compare`, `Infrastructure`, `Engineering`, `Research` and `Goals`.
   - Fixed a focus-then-click double-toggle race in `InfoTip` and ensured inline links inside `.section-note` stay inline.

## Progress calculation and adding objectives

- Percentages are strictly `round(100 * checked_unique_features / total_unique_mapped_features)` from `docs/feature-spec.md`. They measure tracked checklist completion — never human-like autonomy.
- To add or regroup an objective, edit only `tools/dashboard/goals_map.json` with exact canonical IDs from `docs/feature-spec.md` (and optional `dataStage` or `externalRef`), then run `python3 tools/dashboard/goals.py` and `python3 -m unittest discover -s tools/dashboard/tests -v`.
- Unmerged branches (e.g., Rust acceleration on PR #1272, `feat/rust-acceleration`) are referenced via `externalRef` and remain `planned` on `main` until merged.

## Evidence sources and limitations

- Authoritative checklist: `docs/feature-spec.md` (`679` total items; `150` mapped across `39` objectives, `43/150` checked = `29%`; behavioral `01–08`: `35/132` = `27%`; engineering `09`: `8/18` = `44%` at snapshot time).
- Manifest metadata: `release-manifest.json`.
- Live benchmark reach: latest complete, unarchived `earned` batch in `dashboard/public/data.json` (`e40c22`, `10` worlds, `2026-12-28`). Staged/partial batches are excluded.
- Limitations: ender pearls are not broken out separately from blaze rods in `data.json`'s stage array; keyword inference conservatively separates `planned`/`implemented`/`simulation_verified`, while `requireLiveForVerification` prevents unverified live capabilities from showing `Verified`.

## Validation results

- `python3 -m unittest discover -s tools/dashboard/tests -v`: **17/17 passed** (`0.64s`), including 3 new `test_goals.py` tests.
- `python3 tools/dashboard/goals.py`: generated schema-valid `dashboard/public/goals.json` (`39 objectives, 43/150 mapped tracker items (29%)`; `TEC-01` `planned`, `TEC-05` `planned`).
- `npm run build` (`tsc && vite build --base=/Kindred-MC/`): **passed** (`952ms`).
- `npm test` (Playwright, Chromium 1255, production `/Kindred-MC/` base path): **24 passed, 1 skipped** (live-relay-only test), including new `dashboard/tests/goals.spec.ts` covering Overview CTAs/Quick Access, Goals position right after Research, domain split, filtering, missing `goals.json`, `InfoTip` hover/focus/`Escape`/tap, and 1440px/390px overflow checks.
- Visual review: desktop (1440×900) and mobile (390×900) screenshots verified balanced 4×2 Quick Access grid, inline prose links and clean hierarchy.

## Files changed

- `tools/dashboard/goals.py` (new)
- `tools/dashboard/goals_map.json` (new)
- `tools/dashboard/goals.schema.json` (new)
- `tools/dashboard/tests/test_goals.py` (new)
- `dashboard/src/Goals.tsx` (new)
- `dashboard/src/goals.css` (new)
- `dashboard/tests/goals.spec.ts` (new)
- `dashboard/src/ui.tsx`
- `dashboard/src/style.css`
- `dashboard/src/main.tsx`
- `dashboard/src/Signal.tsx`
- `dashboard/src/Research.tsx`
- `dashboard/src/ProjectUpdates.tsx`
- `dashboard/src/analysis.tsx`
- `dashboard/src/operations.tsx`
- `dashboard/src/batches.tsx`
- `dashboard/src/view/View.tsx`
- `dashboard/tests/dashboard.spec.ts`
- `dashboard/README.md`
- `.github/workflows/dashboard-deploy.yml`
- `.github/workflows/build.yml`
- `docs/handoffs/2026-12-31-dashboard-overview-goals.md` (new)

## Remaining work

- Owner review and merge of PR against protected `main` (`CODEOWNERS` requires `Mathew-O`).
- Post-merge: confirm `Evaluation dashboard` workflow runs `goals.py` and deploys `#/goals` cleanly on GitHub Pages under `/Kindred-MC/`.
- Optional follow-up: split ender pearl reach out of `blaze_rods` when `data.json` exposes it separately; update `TEC-01` mapping once PR #1272 merges into `main`.
