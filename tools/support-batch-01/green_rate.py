#!/usr/bin/env python3
"""How often the full native suite is green at the first try, and how often when nothing of the game changed.

    python3 tools/support-batch-01/green_rate.py --since 2026-12-28 [--until 2027-01-02] [--cache DIR] [--out FILE.json]

Counts with fixture_ledger.py: first attempts holding every shard, from the results files the build keeps for 14 days. No log
is read, nothing is re-run. The figure to follow week by week is the second one: a change with no game code can't have broken
the game, so its reds are the suite's own. Counts: docs/evidence/ci-intermittents-0102.md.
"""
import argparse
import json
import re
import sys
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import fixture_ledger as ledger

API = f'repos/{ledger.REPO}'
GAME = re.compile(r'\.java$|\.gradle$|\.accesswidener$|(^|/)src/.*resources/|(^|/)gradle|(^|/)release-manifest')


def touches_game(files):
    """Whether any changed file could alter what the suite plays: code, a scene, its resources or the build. None known: yes."""
    return not files or any(GAME.search(f) for f in files)


def rate(firsts):
    green = sum(not r['failed'] for r in firsts)
    low, high = ledger.wilson(green, len(firsts))
    return {'runs': len(firsts), 'green': green, 'wilson95': [round(low, 3), round(high, 3)]}


def summary(firsts, files):
    """Both rates, and the cases red where nothing of the game changed."""
    clean = [r for r in firsts if not touches_game(files[r['run']])]
    cases = {}
    for r in clean:
        for name in r['failed']:
            cases[name] = cases.get(name, 0) + 1
    return {'all': rate(firsts), 'noGameCode': rate(clean), 'redWithNoGameCode': dict(sorted(cases.items(), key=lambda c: (-c[1], c[0])))}


def get(endpoint):
    return json.loads(ledger.gh(endpoint))


def changed(run):
    """The files a run's change holds: its pull request's, or the commit's own for a push to main."""
    if run['event'] == 'push':
        return [f['filename'] for f in get(f"{API}/commits/{run['sha']}").get('files', [])]
    # Not a compare with main: for a head since merged that is empty, and would read as "no game code".
    found = get(f"{API}/pulls?state=all&per_page=100&head={ledger.REPO.split('/')[0]}:{run['branch']}")
    found = [p for p in found if p['created_at'] <= run['created']] or found
    if not found:
        return []
    number, files, page = max(found, key=lambda p: p['created_at'])['number'], [], 1
    while True:
        batch = get(f'{API}/pulls/{number}/files?per_page=100&page={page}')
        files += [f['filename'] for f in batch]
        if len(batch) < 100:
            return files
        page += 1


def artifacts(run, cache):
    out = []
    for art in get(f"{API}/actions/runs/{run['id']}/artifacts?per_page=100")['artifacts']:
        found = ledger.ARTIFACT.match(art['name'])
        if not found or art['expired']:
            continue
        path = cache / f"{art['id']}.zip"
        if not path.exists():
            path.write_bytes(ledger.gh(f"{API}/actions/artifacts/{art['id']}/zip"))
        try:
            shards = ledger.read_artifact(path.read_bytes())
        except (ledger.zipfile.BadZipFile, ledger.ET.ParseError) as error:
            print(f"skipped artifact {art['id']}: {type(error).__name__}", file=sys.stderr)
            continue
        out.append({'run': int(found.group(1)), 'attempt': int(found.group(2)), 'shards': shards, 'sha': run['head_sha'],
                    'event': run['event'], 'branch': run['head_branch'], 'created': run['created_at']})
    return out


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument('--since', required=True, help='first day, UTC')
    parser.add_argument('--until', help='last day, UTC; else to now')
    parser.add_argument('--cache', type=Path, default=Path('build/fixture-ledger'))
    parser.add_argument('--out', type=Path)
    args = parser.parse_args()
    args.cache.mkdir(parents=True, exist_ok=True)
    span, runs, page = f'{args.since}..{args.until}' if args.until else f'%3E%3D{args.since}', [], 1
    while batch := get(f'{API}/actions/workflows/{ledger.WORKFLOW}/runs?status=completed&created={span}&per_page=100&page={page}')['workflow_runs']:
        runs += batch
        page += 1
    with ThreadPoolExecutor(8) as pool:
        found = [a for one in pool.map(lambda r: artifacts(r, args.cache), runs) for a in one]
        firsts = ledger.ledger(ledger.executions(found))['firstAttempts']
        files = dict(zip((r['run'] for r in firsts), pool.map(changed, firsts)))
    result = {'since': args.since, 'until': args.until, 'finishedRuns': len(runs), **summary(firsts, files)}
    if args.out:
        args.out.write_text(json.dumps(result, indent=1) + '\n', encoding='utf-8')
    for key, what in (('all', 'Green at the first try'), ('noGameCode', 'The same, no game code changed')):
        r = result[key]
        print(f"{what}: {r['green']} of {r['runs']}" + (f" ({r['green'] / r['runs']:.0%}, 95% {r['wilson95'][0]:.0%} to {r['wilson95'][1]:.0%})" if r['runs'] else ''))


if __name__ == '__main__':
    main()
