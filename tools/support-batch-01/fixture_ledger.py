#!/usr/bin/env python3
"""Ledger of native fixture outcomes across retained CI runs.

In plain terms: before a red fixture is called a regression or a flake, and before two
suite configurations are compared, this says how often each fixture has failed lately,
whether it has both passed and failed on the very same code, and how often the whole
suite comes out green on unchanged main. It reads the `kindred-validation-<run>-<attempt>`
artifacts the build workflow keeps for 14 days. It reruns nothing and judges no gameplay.

A fixture is *proven nondeterministic* only when one workflow run (one tested commit)
holds both a pass and a failure of it across attempts. Failures on different commits are
listed as a recent rate, confounded by the code changes between them.
"""
from __future__ import annotations

import argparse
import io
import json
import math
from pathlib import Path
import re
import subprocess
import sys
import xml.etree.ElementTree as ET
import zipfile

REPO = 'Mathew-O/Kindred-MC'
WORKFLOW = 'build.yml'
ARTIFACT = re.compile(r'kindred-validation-(\d+)-(\d+)$')
SHARD = re.compile(r'(?:^|/)gametest-shards/(\d+)/gametest-results\.xml$')
# A fixture's own words for "my preconditions did not hold": nothing about the player was judged.
STAGING = re.compile(r'\bSTAGING\b|\bNOT TESTED\b')
MAX_XML = 64 * 1024 * 1024


def parse_shard(data: bytes) -> dict:
    """One shard's report: the suite's timestamp (which identifies the execution) and each case."""
    root = ET.fromstring(data)
    suite = root if root.tag == 'testsuite' and root.get('timestamp') else next(
        (s for s in root.iter('testsuite') if s.get('timestamp')), root)
    cases = []
    for case in root.iter('testcase'):
        bad = case.find('failure')
        if bad is None:
            bad = case.find('error')
        cases.append({
            'name': case.get('name', ''),
            'seconds': float(case.get('time') or 0),
            'skipped': case.find('skipped') is not None,
            'failure': None if bad is None else (bad.get('message') or bad.text or '').strip(),
        })
    return {'timestamp': suite.get('timestamp'), 'seconds': float(suite.get('time') or 0), 'cases': cases}


def read_artifact(data: bytes) -> dict[int, dict]:
    """The shard reports inside one validation artifact, by shard number. Data only: nothing is extracted or run."""
    shards = {}
    with zipfile.ZipFile(io.BytesIO(data)) as z:
        for info in z.infolist():
            found = SHARD.search(info.filename)
            if not found or info.file_size > MAX_XML:
                continue
            shards[int(found.group(1))] = parse_shard(z.read(info))
    return shards


def executions(artifacts: list[dict]) -> list[dict]:
    """One entry per real shard execution.

    A re-run of failed jobs copies the shards that passed into the new attempt's artifact; the
    suite timestamp tells a copy from a second execution, so nothing is counted twice.
    """
    seen, out = set(), []
    for art in sorted(artifacts, key=lambda a: (a['run'], a['attempt'])):
        for number, shard in sorted(art['shards'].items()):
            key = (art['run'], number, shard['timestamp'])
            if shard['timestamp'] is None or key in seen:
                continue
            seen.add(key)
            out.append({'run': art['run'], 'attempt': art['attempt'], 'shard': number,
                        'sha': art.get('sha'), 'event': art.get('event'), 'branch': art.get('branch'),
                        'created': art.get('created'), **shard})
    return out


def wilson(failures: int, n: int, z: float = 1.96) -> tuple[float, float]:
    if n == 0:
        return (0.0, 1.0)
    p = failures / n
    centre = p + z * z / (2 * n)
    spread = z * math.sqrt(p * (1 - p) / n + z * z / (4 * n * n))
    denom = 1 + z * z / n
    return (max(0.0, (centre - spread) / denom), min(1.0, (centre + spread) / denom))


def ledger(runs: list[dict], shards: int = 6) -> dict:
    fixtures: dict[str, dict] = {}
    by_run: dict[int, list[dict]] = {}
    for ex in runs:
        by_run.setdefault(ex['run'], []).append(ex)
        for case in ex['cases']:
            if case['skipped']:
                continue
            f = fixtures.setdefault(case['name'], {'executions': 0, 'failures': 0, 'staging': 0,
                                                   'perRun': {}, 'examples': []})
            f['executions'] += 1
            outcomes = f['perRun'].setdefault(ex['run'], set())
            if case['failure'] is None:
                outcomes.add('pass')
                continue
            outcomes.add('fail')
            f['failures'] += 1
            staged = bool(STAGING.search(case['failure']))
            f['staging'] += staged
            if len(f['examples']) < 3:
                f['examples'].append({'run': ex['run'], 'attempt': ex['attempt'], 'shard': ex['shard'],
                                      'sha': ex['sha'], 'staging': staged, 'message': case['failure'][:400]})
    failing = []
    for name, f in fixtures.items():
        if not f['failures']:
            continue
        low, high = wilson(f['failures'], f['executions'])
        flipped = sorted(run for run, o in f['perRun'].items() if o == {'pass', 'fail'})
        failing.append({
            'fixture': name, 'executions': f['executions'], 'failures': f['failures'],
            'rate': round(f['failures'] / f['executions'], 4), 'wilson95': [round(low, 4), round(high, 4)],
            'stagingFailures': f['staging'],
            'runsFailed': sorted(run for run, o in f['perRun'].items() if 'fail' in o),
            'provenNondeterministicInRuns': flipped,
            'examples': f['examples'],
        })
    failing.sort(key=lambda r: (-r['failures'], r['fixture']))

    # A first attempt holding every shard is one unbiased draw of the whole suite; re-runs are chosen
    # because something failed, so they are left out of the green rate.
    firsts = []
    for run, exs in sorted(by_run.items()):
        first = [e for e in exs if e['attempt'] == min(x['attempt'] for x in exs)]
        if {e['shard'] for e in first} != set(range(1, shards + 1)):
            continue
        failed = sorted(c['name'] for e in first for c in e['cases'] if c['failure'] is not None)
        firsts.append({'run': run, 'sha': first[0]['sha'], 'event': first[0]['event'], 'branch': first[0]['branch'],
                       'created': first[0]['created'], 'cases': sum(len(e['cases']) for e in first),
                       'failed': failed, 'suiteSeconds': round(sum(e['seconds'] for e in first), 1)})
    green = sum(not r['failed'] for r in firsts)
    low, high = wilson(green, len(firsts))
    main = [r for r in firsts if r['event'] == 'push' and r['branch'] == 'main']
    return {
        'schema': 'kindred.fixture-ledger.v1',
        'scope': 'Counts retained CI outcomes. It does not rerun, qualify gameplay or excuse a failure.',
        'shardExecutions': len(runs),
        'fixturesSeen': len(fixtures),
        'completeFirstAttempts': len(firsts),
        'greenFirstAttempts': green,
        'greenRate': round(green / len(firsts), 4) if firsts else None,
        'greenRateWilson95': [round(low, 4), round(high, 4)] if firsts else None,
        'mainPushFirstAttempts': len(main),
        'mainPushGreen': sum(not r['failed'] for r in main),
        'distinctFixturesFailed': len(failing),
        'provenNondeterministic': sorted(r['fixture'] for r in failing if r['provenNondeterministicInRuns']),
        'failing': failing,
        'firstAttempts': firsts,
    }


def markdown(result: dict, top: int = 25) -> str:
    lines = [
        '## Native fixture ledger', '',
        f"- Shard executions read: {result['shardExecutions']}; fixtures seen: {result['fixturesSeen']}.",
        f"- Complete first attempts: {result['completeFirstAttempts']}, all green in {result['greenFirstAttempts']}"
        + (f" ({result['greenRate']:.1%}, Wilson 95% {result['greenRateWilson95'][0]:.1%}–{result['greenRateWilson95'][1]:.1%})."
           if result['completeFirstAttempts'] else '.'),
        f"- Main pushes among them: {result['mainPushFirstAttempts']}, green in {result['mainPushGreen']}.",
        f"- Distinct fixtures that failed at least once: {result['distinctFixturesFailed']}; "
        f"proven nondeterministic (pass and fail inside one run): {len(result['provenNondeterministic'])}.",
        '', '| Fixture | Failed / executions | Staging misses | Runs failed | Same-run flip |', '| --- | --- | --- | --- | --- |',
    ]
    for row in result['failing'][:top]:
        lines.append(f"| `{row['fixture']}` | {row['failures']} / {row['executions']} | {row['stagingFailures']} | "
                     f"{len(row['runsFailed'])} | {'yes' if row['provenNondeterministicInRuns'] else 'no'} |")
    return '\n'.join(lines) + '\n'


def gh(endpoint: str) -> bytes:
    return subprocess.check_output(['gh', 'api', endpoint])


def fetch(cache: Path, limit: int) -> list[dict]:
    """The validation artifacts of the latest `limit` completed build runs, cached by artifact id."""
    cache.mkdir(parents=True, exist_ok=True)
    artifacts, page = [], 1
    runs: list[dict] = []
    while len(runs) < limit:
        batch = json.loads(gh(f'repos/{REPO}/actions/workflows/{WORKFLOW}/runs?status=completed&per_page=100&page={page}'))
        if not batch['workflow_runs']:
            break
        runs += batch['workflow_runs']
        page += 1
    for run in runs[:limit]:
        listed = json.loads(gh(f"repos/{REPO}/actions/runs/{run['id']}/artifacts?per_page=100"))['artifacts']
        for art in listed:
            found = ARTIFACT.match(art['name'])
            if not found or art['expired']:
                continue
            path = cache / f"{art['id']}.zip"
            if not path.exists():
                path.write_bytes(gh(f"repos/{REPO}/actions/artifacts/{art['id']}/zip"))
            try:
                shards = read_artifact(path.read_bytes())
            except (zipfile.BadZipFile, ET.ParseError) as error:
                print(f"skipped artifact {art['id']}: {type(error).__name__}", file=sys.stderr)
                continue
            artifacts.append({'run': int(found.group(1)), 'attempt': int(found.group(2)), 'shards': shards,
                              'sha': run['head_sha'], 'event': run['event'], 'branch': run['head_branch'],
                              'created': run['created_at']})
    return artifacts


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument('--runs', type=int, default=60, help='how many of the latest completed build runs to read')
    parser.add_argument('--cache', type=Path, default=Path('build/fixture-ledger'), help='where downloaded artifacts are kept')
    parser.add_argument('--out', type=Path, help='write the full ledger as JSON')
    args = parser.parse_args()
    result = ledger(executions(fetch(args.cache, args.runs)))
    if args.out:
        args.out.write_text(json.dumps(result, indent=2, sort_keys=True) + '\n', encoding='utf-8')
    print(markdown(result))


if __name__ == '__main__':
    main()
