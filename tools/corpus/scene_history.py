"""How often main fails each corpus scene when it is run alone: main's confirms counted over the past gates' verdicts.

A reference beside the three-part rule, for whoever gets a flagged scene. IT CLEARS NOTHING BY ITSELF:
  - main has changed across these gates, so an old rate need not be today's;
  - a scene is confirmed only in the gates that flagged it, so a scene with no row was never flagged, not never failed;
  - "other branches" are many different changes, each of which failed the scene at least twice of three to be flagged; only
    their confirms, run fresh and alone, are counted here.

Usage: python3 scene_history.py --fetch DIR            the verdicts of the gates still kept by Actions, into DIR (needs gh)
       python3 -I scene_history.py DIR [--without RUN] [--out TABLE.md]     count them; --without leaves a gate out (yours)
       python3 -I scene_history.py DIR --scene TEXT      one scene's gates, one by one
A verdict says "SCENE (branch failed X of 3, main passed Y of 3)": the branch's fails but main's PASSES. Both are fails here.
"""
import argparse
import collections
import glob
import io
import json
import os
import re
import subprocess
import zipfile

REPO = 'Mathew-O/Kindred-MC'
BY_HAND = '\n## Played on two builds by hand\n'
LINE = re.compile(r'([A-Za-z0-9][\w.-]*-\d+) \(branch failed (\d) of (\d), main passed (\d) of (\d)\)')

# Scenes whose result turns on the way the replayed player first faces, which its random id decides (F-27a12): of pairs of runs
# with the same first heading and with different ones, how many disagreed. Counted by hand from kept runs; none was ever flagged.
HEADING = {
    'diag-factions303-079bdc2-303-echo-36120': '0 of 45 pairs of runs with the same heading disagreed, 110 of 165 with different ones',
    'diag-holepit-079bdc2-31102026-echo-11660': '4 of 55, and 64 of 155',
}


def api(path, raw=False):
    out = subprocess.run(['gh', 'api', path], check=True, capture_output=True).stdout
    return out if raw else json.loads(out)


def fetch(folder):
    os.makedirs(folder, exist_ok=True)
    page, kept = 1, 0
    while True:
        runs = api(f'repos/{REPO}/actions/workflows/corpus-gate.yml/runs?per_page=100&status=completed&page={page}')['workflow_runs']
        for run in runs:
            path = os.path.join(folder, f"{run['id']}.md")
            if os.path.exists(path):
                kept += 1
                continue
            for artifact in api(f"repos/{REPO}/actions/runs/{run['id']}/artifacts?per_page=100")['artifacts']:
                if artifact['name'].startswith('corpus-verdict') and not artifact['expired']:
                    data = zipfile.ZipFile(io.BytesIO(api(f"repos/{REPO}/actions/artifacts/{artifact['id']}/zip", raw=True)))
                    text = '\n'.join(data.read(name).decode('utf-8', 'replace') for name in data.namelist())
                    with open(path, 'w', encoding='utf-8') as out:
                        out.write(f"<!-- {run['created_at']} {run['id']} -->\n{text}")
                    kept += 1
                    break
        if len(runs) < 100:
            return kept
        page += 1


def confirms(text):
    """{scene: (branch fails, of, main fails, of)}; a scene named twice in one verdict is counted once."""
    return {m[1]: (int(m[2]), int(m[3]), int(m[5]) - int(m[4]), int(m[5])) for m in LINE.finditer(text)}


def read(folder, without=()):
    gates = {}
    for path in sorted(glob.glob(os.path.join(folder, '*.md'))):
        gate = os.path.basename(path)[:-3]
        if gate not in without:
            with open(path, encoding='utf-8') as f:
                text = f.read()
            stamp = re.match(r'<!-- (\S+)', text)
            gates[gate] = (stamp[1] if stamp else '', confirms(text))
    return gates


def table(gates):
    total = collections.defaultdict(lambda: [0] * 5)
    for _, scenes in gates.values():
        for scene, counts in scenes.items():
            total[scene][0] += 1
            for i, n in enumerate(counts):
                total[scene][i + 1] += n
    stamps = sorted(stamp for stamp, _ in gates.values() if stamp)
    lines = ['# How often main fails each scene, run alone', '',
             f'Made by `tools/corpus/scene_history.py` from {len(gates)} gate verdicts' + (f', {stamps[0][:10]} to {stamps[-1][:10]}.' if stamps else '.'), '',
             '**A reference beside the three-part rule. It clears nothing by itself:** main has changed across these gates, and a scene is '
             'confirmed only where a gate flagged it. A scene that is not here was never flagged in them.', '',
             '| Scene | Gates | Main failed | Other branches failed |', '| --- | --- | --- | --- |']
    for scene, (n, bf, bo, mf, mo) in sorted(total.items(), key=lambda e: (-e[1][0], e[0])):
        lines.append(f'| {scene} | {n} | {mf} of {mo} ({100 * mf / mo:.0f}%) | {bf} of {bo} ({100 * bf / bo:.0f}%) |')
    lines += ['', '## Where the first heading decides', '',
              'The way a replayed player first faces comes from its random id, and in these scenes it settles the result. **Run one of them alone and '
              'compare like headings only** (F-27a12):', '']
    lines += [f'- `{scene}`: {why}.' for scene, why in HEADING.items()]
    return '\n'.join(lines) + '\n'


def kept(path):
    """The section written by hand at the end of an earlier table, so making the table again does not lose it."""
    if not os.path.exists(path):
        return ''
    with open(path, encoding='utf-8') as f:
        _, mark, rest = f.read().partition(BY_HAND)
    return mark + rest


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument('folder')
    parser.add_argument('--fetch', action='store_true')
    parser.add_argument('--without', action='append', default=[])
    parser.add_argument('--scene')
    parser.add_argument('--out')
    args = parser.parse_args()
    if args.fetch:
        print(f'{fetch(args.folder)} verdicts in {args.folder}')
        return
    gates = read(args.folder, args.without)
    if args.scene:
        for gate, (stamp, scenes) in sorted(gates.items(), key=lambda e: e[1][0]):
            for scene, (bf, bo, mf, mo) in scenes.items():
                if args.scene in scene:
                    print(stamp, gate, scene, f'main failed {mf} of {mo}, branch failed {bf} of {bo}')
        return
    text = table(gates)
    if args.out:
        by_hand = kept(args.out)
        with open(args.out, 'w', encoding='utf-8') as f:
            f.write(text + by_hand)
    else:
        print(text, end='')


if __name__ == '__main__':
    main()
