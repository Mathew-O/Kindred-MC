#!/usr/bin/env python3
"""Measures the development operation from GitHub's REST API (kindred.ops-report.v1).

In plain terms: how long a pull request takes to merge, what the required suite costs in runs and
runner-minutes, and how much of that went to runs that were cancelled, overtaken by a later push,
or spent on changes to documents alone. It measures engineering process only and says nothing
about player behaviour.

Raw responses are cached under --cache, together with the moment the window ends, so a second run
over the same cache makes no calls and prints the same numbers. Use a new directory for new data.

    python3 tools/support-batch-01/ops_report.py --days 14 --cache DIR --out ops.json --markdown ops.md
"""

from __future__ import annotations

import argparse
from collections import Counter, defaultdict
from datetime import datetime, timedelta, timezone
import hashlib
import json
import math
from pathlib import Path
import re
import statistics
import subprocess

REPO = 'Mathew-O/Kindred-MC'
SCHEMA = 'kindred.ops-report.v1'
BUILD_WORKFLOW = '.github/workflows/build.yml'
NATIVE_STEP = 'Run native GameTests'
SETUP_STEPS = {'checkout': 'actions/checkout@', 'jdk': 'actions/setup-java@', 'gradleSetup': 'gradle/actions/setup-gradle@'}
MAX_JOB_RUNS = 3000

WASTED_DEFINITION = (
    'Job minutes of "Build and test" runs that (a) concluded cancelled, or (b) were pull_request runs of a pull '
    'request since merged, on a head SHA other than the one it merged with. A run matching both counts once, '
    'under (a). Runs of open or closed-unmerged pull requests count only if cancelled.')


# --- pure functions over parsed JSON ---------------------------------------------------------

def when(stamp: str | None) -> datetime | None:
    return datetime.fromisoformat(stamp.replace('Z', '+00:00')) if stamp else None


def percentile(values: list[float], q: float) -> float | None:
    """Linear interpolation between the closest ranks."""
    if not values:
        return None
    ordered = sorted(values)
    at = (len(ordered) - 1) * q
    low, high = math.floor(at), math.ceil(at)
    return ordered[low] + (ordered[high] - ordered[low]) * (at - low)


def spread(values: list[float], digits: int = 2) -> dict:
    if not values:
        return {'n': 0, 'median': None, 'p90': None, 'max': None}
    return {'n': len(values), 'median': round(statistics.median(values), digits),
            'p90': round(percentile(values, 0.9), digits), 'max': round(max(values), digits)}


def share(part: float, whole: float) -> float | None:
    return round(part / whole, 4) if whole else None


def within(stamp: str | None, since: datetime, until: datetime) -> bool:
    moment = when(stamp)
    return moment is not None and since <= moment <= until


def pr_metrics(pulls: list[dict], since: datetime, until: datetime) -> dict:
    opened = [p for p in pulls if within(p.get('created_at'), since, until)]
    merged = [p for p in pulls if within(p.get('merged_at'), since, until)]
    closed = [p for p in pulls if not p.get('merged_at') and within(p.get('closed_at'), since, until)]
    hours = [(when(p['merged_at']) - when(p['created_at'])).total_seconds() / 3600 for p in merged]
    days = (until - since).total_seconds() / 86400
    return {'opened': len(opened), 'merged': len(merged), 'closedUnmerged': len(closed),
            'hoursToMerge': spread(hours), 'mergedPerDay': round(len(merged) / days, 2) if days else None}


def unique_jobs(jobs: list[dict]) -> list[dict]:
    """A re-run of failed jobs lists the jobs that had passed again under the new attempt, with the same times."""
    seen, kept = set(), []
    for job in sorted(jobs, key=lambda j: j.get('run_attempt') or 1):
        key = (job['name'], job.get('started_at'), job.get('completed_at'))
        if key not in seen:
            seen.add(key)
            kept.append(job)
    return kept


def job_seconds(job: dict) -> float:
    start, end = when(job.get('started_at')), when(job.get('completed_at'))
    if job.get('conclusion') == 'skipped' or start is None or end is None:
        return 0.0
    return max(0.0, (end - start).total_seconds())


def run_minutes(jobs: list[dict]) -> float:
    return sum(job_seconds(j) for j in unique_jobs(jobs)) / 60


def is_native(job: dict) -> bool:
    """A shard job, or the one job of the older suite that ran the GameTests as a step."""
    if job_seconds(job) <= 0:
        return False
    if re.match(r'gametests \(\d+\)$', job['name']):
        return True
    return any(s['name'] == NATIVE_STEP and s.get('conclusion') != 'skipped' for s in job.get('steps') or [])


def ran_native(jobs: list[dict]) -> bool:
    return any(is_native(j) for j in jobs)


def pr_for_run(run: dict, pulls: list[dict]) -> dict | None:
    """The run's pull request: by head SHA, else by branch among the PRs open when the run was made."""
    if run.get('event') != 'pull_request':
        return None
    branch = run.get('head_branch')
    repo = (run.get('head_repository') or {}).get('full_name')
    same = [p for p in pulls if p['head']['ref'] == branch
            and (p['head'].get('repo') or {}).get('full_name') in (repo, None)]
    for p in same:
        if p['head']['sha'] == run['head_sha']:
            return p
    at, slack = when(run['created_at']), timedelta(minutes=2)
    open_then = [p for p in same if when(p['created_at']) - slack <= at
                 and (not p.get('closed_at') or at <= when(p['closed_at']) + slack)]
    return max(open_then, key=lambda p: p['created_at']) if open_then else None


def superseded(run: dict, pr: dict | None) -> bool:
    return bool(pr and pr.get('merged_at') and run['head_sha'] != pr['head']['sha'])


def build_metrics(runs: list[dict], jobs: dict, pulls: list[dict], since: datetime, until: datetime) -> dict:
    """`runs` are the Build and test runs of the window; `jobs` maps run id to its jobs over all attempts."""
    finished = [r for r in runs if r['status'] == 'completed']
    matrix: dict[str, Counter] = defaultdict(Counter)
    for r in runs:
        matrix[r['event']][r['conclusion'] if r['status'] == 'completed' else 'unfinished'] += 1
    wall, native_wall, queue = [], [], []
    for r in finished:
        listed = jobs.get(r['id'])
        if not listed:
            continue
        first = [when(j['started_at']) for j in listed if (j.get('run_attempt') or 1) == 1 and job_seconds(j) > 0]
        if first:
            queue.append(max(0.0, (min(first) - when(r['created_at'])).total_seconds()))
        if r['conclusion'] not in ('success', 'failure'):
            continue
        attempt = r.get('run_attempt') or 1
        # The latest attempt's own jobs; the copies of earlier passes began before the re-run did.
        latest = [j for j in listed if (j.get('run_attempt') or 1) == attempt and job_seconds(j) > 0]
        if attempt > 1:
            latest = [j for j in latest if when(j['started_at']) >= when(r.get('run_started_at') or r['created_at'])]
        if latest:
            minutes = (max(when(j['completed_at']) for j in latest)
                       - min(when(j['started_at']) for j in latest)).total_seconds() / 60
            wall.append(minutes)
            if ran_native(latest):
                native_wall.append(minutes)

    heads = Counter(r['head_sha'] for r in runs if r['event'] == 'pull_request')
    merged = {p['number'] for p in pulls
              if within(p.get('merged_at'), since, until) and within(p.get('created_at'), since, until)}
    suites, all_runs = Counter({n: 0 for n in merged}), Counter({n: 0 for n in merged})
    for r in runs:
        pr = pr_for_run(r, pulls)
        if pr and pr['number'] in merged:
            all_runs[pr['number']] += 1
            if ran_native(jobs.get(r['id'], [])):
                suites[pr['number']] += 1
    verdicts = [r for r in finished if r['conclusion'] in ('success', 'failure')
                and ran_native(jobs.get(r['id'], []))]
    rerun = [r for r in runs if (r.get('run_attempt') or 1) > 1]
    cancelled = sum(r['conclusion'] == 'cancelled' for r in finished)
    return {
        'runs': len(runs),
        'byEventAndConclusion': {event: dict(sorted(counts.items())) for event, counts in sorted(matrix.items())},
        'wallMinutes': spread(wall), 'wallMinutesWithNativeSuite': spread(native_wall),
        'queueSeconds': spread(queue),
        'nativeVerdicts': {'runs': len(verdicts),
                           'failed': sum(r['conclusion'] == 'failure' for r in verdicts),
                           'failedShare': share(sum(r['conclusion'] == 'failure' for r in verdicts), len(verdicts))},
        'runsPerPrHeadSha': spread(list(heads.values())),
        'runsPerMergedPr': spread(list(all_runs.values())),
        'nativeSuiteRunsPerMergedPr': {**spread(list(suites.values())), 'total': sum(suites.values())},
        'cancelled': {'runs': cancelled, 'of': len(finished), 'share': share(cancelled, len(finished))},
        'reruns': {'runs': len(rerun), 'of': len(runs), 'share': share(len(rerun), len(runs)),
                   'extraAttempts': sum(r['run_attempt'] - 1 for r in rerun),
                   'endedSuccess': sum(r['conclusion'] == 'success' for r in rerun)},
    }


def shard_metrics(jobs: dict) -> dict:
    durations: dict[int, list[float]] = defaultdict(list)
    setup: dict[str, list[float]] = defaultdict(list)
    for listed in jobs.values():
        for job in unique_jobs(listed):
            if job.get('conclusion') not in ('success', 'failure') or job_seconds(job) <= 0:
                continue
            shard = re.match(r'gametests \((\d+)\)$', job['name'])
            steps = job.get('steps') or []
            if shard:
                durations[int(shard.group(1))].append(job_seconds(job) / 60)
                for name, marker in SETUP_STEPS.items():
                    for step in steps:
                        if step['name'].startswith('Run ' + marker) and step.get('started_at') and step.get('completed_at'):
                            setup[name].append((when(step['completed_at']) - when(step['started_at'])).total_seconds())
            elif job['name'] == 'junit':
                for step in steps:
                    if step['name'] == 'Build and run JUnit tests' and step.get('started_at') and step.get('completed_at'):
                        setup['junitBuildAndTests'].append(
                            (when(step['completed_at']) - when(step['started_at'])).total_seconds())
    medians = {str(n): {'n': len(v), 'medianMinutes': round(statistics.median(v), 2)}
               for n, v in sorted(durations.items())}
    values = [m['medianMinutes'] for m in medians.values()]
    steps = {name: ({'n': len(setup[name]), 'medianSeconds': round(statistics.median(setup[name]), 1)}
                    if setup[name] else 'not available')
             for name in [*SETUP_STEPS, 'junitBuildAndTests']}
    steps['shardGradleBuild'] = 'not available'  # compiling and testing share the one step
    return {'shards': medians,
            'slowestOverFastest': round(max(values) / min(values), 3) if values and min(values) else None,
            'setupSteps': steps}


def minute_metrics(runs: list[dict], jobs: dict, pulls: list[dict]) -> dict:
    """Job minutes where a run's jobs were read; otherwise the run's own elapsed time, marked as such."""
    by_name: dict[str, dict] = {}
    for r in runs:
        # By file: a run's `name` is its own title where the workflow sets run-name.
        name = (r.get('path') or 'unknown').split('@')[0].removeprefix('.github/workflows/')
        row = by_name.setdefault(name, {'runs': 0, 'runsWithJobs': 0, 'jobMinutes': 0.0,
                                        'runsElapsedOnly': 0, 'elapsedMinutes': 0.0})
        row['runs'] += 1
        if r['id'] in jobs:
            row['runsWithJobs'] += 1
            row['jobMinutes'] += run_minutes(jobs[r['id']])
        elif r['status'] == 'completed' and r.get('conclusion') != 'skipped':
            start, end = when(r.get('run_started_at') or r['created_at']), when(r.get('updated_at'))
            if end:
                row['runsElapsedOnly'] += 1
                row['elapsedMinutes'] += max(0.0, (end - start).total_seconds()) / 60
    for row in by_name.values():
        row['jobMinutes'] = round(row['jobMinutes'], 1)
        row['elapsedMinutes'] = round(row['elapsedMinutes'], 1)

    total = cancelled = stale = 0.0
    counts = Counter()
    for r in runs:
        if r.get('path') != BUILD_WORKFLOW or r['id'] not in jobs:
            continue
        minutes = run_minutes(jobs[r['id']])
        total += minutes
        if r.get('conclusion') == 'cancelled':
            cancelled += minutes
            counts['cancelled'] += 1
        elif superseded(r, pr_for_run(r, pulls)):
            stale += minutes
            counts['superseded'] += 1
    return {'byWorkflow': dict(sorted(by_name.items(), key=lambda kv: -(kv[1]['jobMinutes'] + kv[1]['elapsedMinutes']))),
            'wasted': {'definition': WASTED_DEFINITION, 'buildAndTestMinutes': round(total, 1),
                       'cancelledRuns': counts['cancelled'], 'cancelledMinutes': round(cancelled, 1),
                       'supersededRuns': counts['superseded'], 'supersededMinutes': round(stale, 1),
                       'wastedMinutes': round(cancelled + stale, 1),
                       'wastedShare': share(cancelled + stale, total)}}


def docs_only(files: list[dict]) -> bool:
    """Every path, including where a renamed file came from, is under docs/ or ends .md."""
    paths = [p for f in files for p in (f.get('filename'), f.get('previous_filename')) if p]
    return bool(paths) and all(p.startswith('docs/') or p.endswith('.md') for p in paths)


def docs_metrics(runs: list[dict], jobs: dict, pulls: list[dict], files: dict) -> dict:
    """`files` maps PR number to its changed files; PRs without an entry are not classified."""
    ran = defaultdict(list)
    for r in runs:
        pr = pr_for_run(r, pulls)
        if pr and pr['number'] in files:
            ran[pr['number']].append(r)
    docs = [n for n in ran if docs_only(files[n])]
    suite = [r for n in docs for r in ran[n] if ran_native(jobs.get(r['id'], []))]
    native_minutes = sum(job_seconds(j) for r in suite for j in unique_jobs(jobs[r['id']]) if is_native(j)) / 60
    all_native = sum(ran_native(jobs.get(r['id'], [])) for listed in ran.values() for r in listed)
    return {'prsClassified': len(ran), 'docsOnlyPrs': len(docs), 'docsOnlyShare': share(len(docs), len(ran)),
            'docsOnlyPrsThatRanNative': len({n for n in docs for r in ran[n] if ran_native(jobs.get(r['id'], []))}),
            'docsOnlyRuns': sum(len(ran[n]) for n in docs),
            'docsOnlyNativeSuiteRuns': len(suite), 'nativeSuiteRunsOfClassifiedPrs': all_native,
            'docsOnlyRunnerMinutes': round(sum(run_minutes(jobs[r['id']]) for r in suite), 1),
            'docsOnlyShardMinutes': round(native_minutes, 1)}


def report(pulls, runs, jobs, files, since: datetime, until: datetime) -> dict:
    inside = [r for r in runs if within(r.get('created_at'), since, until)]
    build = [r for r in inside if r.get('path') == BUILD_WORKFLOW]
    build_jobs = {r['id']: jobs[r['id']] for r in build if r['id'] in jobs}
    return {
        'schema': SCHEMA, 'repository': REPO,
        'window': {'since': since.isoformat(), 'until': until.isoformat(),
                   'days': round((until - since).total_seconds() / 86400, 2)},
        'coverage': {'pullRequestsRead': len(pulls), 'runs': len(inside), 'buildRuns': len(build),
                     'buildRunsWithJobs': len(build_jobs), 'runsWithJobs': sum(r['id'] in jobs for r in inside)},
        'pullRequests': pr_metrics(pulls, since, until),
        'buildAndTest': build_metrics(build, build_jobs, pulls, since, until),
        'shards': shard_metrics(build_jobs),
        'runnerMinutes': minute_metrics(inside, jobs, pulls),
        'docsOnly': docs_metrics(build, build_jobs, pulls, files),
    }


def markdown(result: dict) -> str:
    w, p, b = result['window'], result['pullRequests'], result['buildAndTest']
    m, d, s = result['runnerMinutes'], result['docsOnly'], result['shards']
    waste = m['wasted']
    lines = [f"# Development operations, {w['since'][:10]} to {w['until'][:10]} ({w['days']} days)", '',
             f"- PRs: {p['opened']} opened, {p['merged']} merged ({p['mergedPerDay']}/day), "
             f"{p['closedUnmerged']} closed unmerged",
             f"- Hours to merge (n={p['hoursToMerge']['n']}): median {p['hoursToMerge']['median']}, "
             f"p90 {p['hoursToMerge']['p90']}",
             f"- Build and test runs: {b['runs']} {json.dumps(b['byEventAndConclusion'])}",
             f"- Wall minutes with the native suite (n={b['wallMinutesWithNativeSuite']['n']}): median "
             f"{b['wallMinutesWithNativeSuite']['median']}, p90 {b['wallMinutesWithNativeSuite']['p90']}",
             f"- Native verdicts red: {b['nativeVerdicts']['failed']} of {b['nativeVerdicts']['runs']}",
             f"- Suite runs per merged PR (n={b['nativeSuiteRunsPerMergedPr']['n']}): median "
             f"{b['nativeSuiteRunsPerMergedPr']['median']}, max {b['nativeSuiteRunsPerMergedPr']['max']}",
             f"- Shard imbalance (slowest/fastest median): {s['slowestOverFastest']}",
             f"- Build and test job minutes: {waste['buildAndTestMinutes']}, wasted {waste['wastedMinutes']} "
             f"({waste['wastedShare']})",
             f"- Docs-only PRs: {d['docsOnlyPrs']} of {d['prsClassified']}; {d['docsOnlyNativeSuiteRuns']} native "
             f"suite runs, {d['docsOnlyRunnerMinutes']} runner-minutes",
             '', '| Workflow | Runs | Job minutes (runs) | Elapsed minutes, jobs not read (runs) |',
             '| --- | --- | --- | --- |']
    for name, row in m['byWorkflow'].items():
        lines.append(f"| {name} | {row['runs']} | {row['jobMinutes']} ({row['runsWithJobs']}) "
                     f"| {row['elapsedMinutes']} ({row['runsElapsedOnly']}) |")
    return '\n'.join(lines) + '\n'


# --- fetching ---------------------------------------------------------------------------------

def gh(endpoint: str) -> bytes:
    return subprocess.check_output(['gh', 'api', endpoint])


class Cache:
    def __init__(self, directory: Path, call=gh):
        self.directory, self.call, self.calls = directory, call, 0
        directory.mkdir(parents=True, exist_ok=True)

    def get(self, endpoint: str):
        path = self.directory / (hashlib.sha256(endpoint.encode()).hexdigest()[:32] + '.json')
        if path.exists():
            return json.loads(path.read_text())
        data = self.call(endpoint)
        self.calls += 1
        parsed = json.loads(data)
        partial = path.with_suffix('.part')
        partial.write_bytes(data)
        partial.replace(path)
        return parsed

    def pages(self, endpoint: str, key: str | None = None):
        """Every page in turn: gh's own --paginate can stop without saying so."""
        page = 1
        while True:
            body = self.get(f"{endpoint}{'&' if '?' in endpoint else '?'}per_page=100&page={page}")
            batch = body[key] if key else body
            yield batch
            if len(batch) < 100:
                return
            page += 1

    def until(self, asked: str | None) -> datetime:
        """The window's end is kept beside the responses it was read with."""
        path = self.directory / 'asof.json'
        if asked:
            return when(asked)
        if not path.exists():
            path.write_text(json.dumps(datetime.now(timezone.utc).replace(microsecond=0).isoformat()))
        return when(json.loads(path.read_text()))


def fetch_pulls(cache: Cache, since: datetime) -> list[dict]:
    pulls = {}
    for batch in cache.pages(f'repos/{REPO}/pulls?state=all&sort=updated&direction=desc'):
        pulls.update({p['number']: p for p in batch})
        if batch and when(batch[-1]['updated_at']) < since:
            break
    return list(pulls.values())


def fetch_slice(cache: Cache, low: datetime, high: datetime) -> list[dict]:
    """GitHub returns at most 1000 runs for a filtered listing, so a fuller range is halved."""
    span = f"{low.strftime('%Y-%m-%dT%H:%M:%SZ')}..{high.strftime('%Y-%m-%dT%H:%M:%SZ')}"
    endpoint = f'repos/{REPO}/actions/runs?created={span}'
    total = cache.get(f'{endpoint}&per_page=100&page=1')['total_count']
    if total > 1000:
        middle = low + (high - low) / 2
        middle = middle.replace(microsecond=0)
        return fetch_slice(cache, low, middle) + fetch_slice(cache, middle + timedelta(seconds=1), high)
    return [r for batch in cache.pages(endpoint, 'workflow_runs') for r in batch]


def fetch_runs(cache: Cache, since: datetime, until: datetime) -> list[dict]:
    runs, day = {}, since.astimezone(timezone.utc).replace(hour=0, minute=0, second=0, microsecond=0)
    while day <= until:
        runs.update({r['id']: r for r in fetch_slice(cache, day, day + timedelta(days=1, seconds=-1))})
        day += timedelta(days=1)
    return list(runs.values())


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument('--days', type=int, default=14)
    parser.add_argument('--until', help='end of the window (ISO 8601); by default when the cache was first filled')
    parser.add_argument('--cache', type=Path, required=True)
    parser.add_argument('--out', type=Path, required=True)
    parser.add_argument('--markdown', type=Path)
    parser.add_argument('--max-job-runs', type=int, default=MAX_JOB_RUNS,
                        help='most runs whose jobs are read, newest first')
    args = parser.parse_args()

    cache = Cache(args.cache)
    until = cache.until(args.until)
    since = until - timedelta(days=args.days)
    pulls = fetch_pulls(cache, since)
    runs = [r for r in fetch_runs(cache, since, until) if within(r['created_at'], since, until)]
    build = sorted((r for r in runs if r.get('path') == BUILD_WORKFLOW), key=lambda r: r['created_at'], reverse=True)
    jobs = {}
    for r in build[:args.max_job_runs]:
        jobs[r['id']] = [j for batch in cache.pages(f"repos/{REPO}/actions/runs/{r['id']}/jobs?filter=all", 'jobs')
                         for j in batch]
    numbers = sorted({pr['number'] for r in build if (pr := pr_for_run(r, pulls))})
    files = {n: [f for batch in cache.pages(f'repos/{REPO}/pulls/{n}/files') for f in batch] for n in numbers}

    result = report(pulls, runs, jobs, files, since, until)
    result['coverage']['buildRunsOverJobCap'] = max(0, len(build) - args.max_job_runs)
    result['coverage']['pullRequestRunsWithoutPr'] = sum(
        r['event'] == 'pull_request' and pr_for_run(r, pulls) is None for r in build)
    args.out.write_text(json.dumps(result, indent=1) + '\n')
    if args.markdown:
        args.markdown.write_text(markdown(result))
    print(f'{cache.calls} API calls; wrote {args.out}')


if __name__ == '__main__':
    main()
