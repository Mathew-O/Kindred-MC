#!/usr/bin/env python3
"""Merge trains: the conflicts that every train has, settled by rule, and a check that no member lost a line.

    train.py resolve        in a merge that stopped: settles the tracker, the gametest and mixin lists and the reach table,
                            adds what it settled, and stops with nothing written at anything it does not know
    train.py steps BASE     each merge since BASE: the lines its member adds and removes against the lines the merge did

Offline; git and Python's standard library only. Exit codes: 0 = done, 1 = something is left to a person, 2 = cannot run.
"""
import argparse
from collections import Counter
import json
from pathlib import Path
import re
import subprocess
import sys

TRACKER = 'docs/feature-spec.md'
REACH = 'companion-server-adapter/src/gametest/resources/kindred_gametest/fixture-reach.json'
LISTS = re.compile(r'(^|/)(fabric\.mod|[\w.-]*mixins)\.json$')
MISSING = object()


class Left(Exception):
    """A conflict no rule here settles."""


def git(root, *args, check=True):
    done = subprocess.run(['git', '-C', str(root), *args], capture_output=True, text=True, encoding='utf-8')
    if check and done.returncode:
        raise RuntimeError(f"git {' '.join(args)}: {done.stderr.strip()}")
    return done.stdout


def key(line):
    """The tracker line's kind and ID: a table row's, or a checklist line's; None for any other line."""
    row = re.match(r'^\| (\S[^|]*?) \|', line)
    if row:
        return 'row', row[1]
    item = re.match(r'^\s*- \[[ xX]\] (\S+) ', line)
    return ('item', item[1]) if item else None


def sides(text):
    """The text as runs: a plain line, or a conflict's two lists of lines."""
    lines, at, out = text.split('\n'), 0, []
    while at < len(lines):
        if not lines[at].startswith('<<<<<<< '):
            out.append(lines[at])
            at += 1
            continue
        try:
            mid = lines.index('=======', at)
            end = next(i for i in range(mid, len(lines)) if lines[i].startswith('>>>>>>> '))
        except (ValueError, StopIteration):
            raise Left('a conflict without its end')
        ours = lines[at + 1:mid]
        if any(l.startswith('||||||| ') for l in ours):
            ours = ours[:next(i for i, l in enumerate(ours) if l.startswith('||||||| '))]
        out.append((ours, lines[mid + 1:end]))
        at = end + 1
    return out


def one_side(name, base, ours, theirs):
    """What a three-way merge keeps of one thing: the side that changed it. Both changed it differently: left."""
    if ours == theirs or theirs == base:
        return ours
    if ours == base:
        return theirs
    # A tail added on one side, other words changed on the other: both kept.
    stem = base.rstrip(' |')
    for added, other in ((ours, theirs), (theirs, ours)):
        if base.startswith('| ') and added.startswith(stem) and other.endswith(base[-200:]):
            print('BOTH KEPT', name)
            return other.rstrip(' |') + added[len(stem):]
    raise Left(f'{name}: both sides changed it')


def in_order(ids):
    """The IDs as the tracker's own check wants them: letters and numbers each compared as such."""
    return [tuple((0, int(p)) if p.isdigit() else (1, p) for p in re.findall(r'\d+|[a-z]+', i.split('-', 1)[1])) for i in ids]


def tracker(text, base, ours, theirs):
    """Rows and checklist lines, each kept from the side that changed it; new ones put in ID order in their run."""
    known = []
    for side in (base, ours, theirs):
        by = {}
        for line in side.split('\n'):
            if key(line):
                by.setdefault(key(line), line)
        known.append(by)
    out = []
    for run in sides(text):
        if isinstance(run, str):
            out.append(run)
            continue
        keys = []
        for line in run[0] + run[1]:
            k = key(line)
            if k is None:
                raise Left(f'{TRACKER}: a line that is no row and no checklist line: {line[:100]}')
            if k not in keys:
                keys.append(k)
        kept = [(k, one_side(f'{TRACKER} {k[0]} {k[1]}', *(by.get(k) for by in known))) for k in keys]
        for kind in ('row', 'item'):
            places = [i for i, (k, _) in enumerate(kept) if k[0] == kind]
            families = {k[1].split('-', 1)[0] for k, _ in (kept[i] for i in places)}
            if len(families) == 1 and all('-' in kept[i][0][1] for i in places):
                for place, value in zip(places, sorted((kept[i] for i in places), key=lambda v: in_order([v[0][1]])[0])):
                    kept[place] = value
        out.extend(line for _, line in kept if line is not None)
    return '\n'.join(out)


def entries(text, name):
    """A JSON file's lists of names, where both sides added at one place: every entry of both, once."""
    runs, out = sides(text), []
    for i, run in enumerate(runs):
        if isinstance(run, str):
            out.append(run)
            continue
        names, indent = [], ''
        for line in run[0] + run[1]:
            if not re.match(r'^\s*"[^"]+",?\s*$', line):
                raise Left(f'{name}: a line that is no list entry: {line[:100]}')
            indent = indent or line[:len(line) - len(line.lstrip())]
            entry = line.strip().rstrip(',')
            if entry not in names:
                names.append(entry)
        after = next((r for r in runs[i + 1:] if isinstance(r, str) and r.strip()), '')
        last = '' if after.strip().startswith(']') else ','
        out.extend(indent + n + (',' if at < len(names) - 1 else last) for at, n in enumerate(names))
    text = '\n'.join(out)
    json.loads(text)
    return text


def table(base, ours, theirs):
    """The reach table, entry by entry, written as it was."""
    def merge(at, b, o, t):
        if isinstance(o, dict) and isinstance(t, dict) and o != t:
            b = b if isinstance(b, dict) else {}
            names = list(o) + [k for k in t if k not in o]
            if list(o) == sorted(o) and list(t) == sorted(t):
                names.sort()
            both = {k: merge(f'{at}/{k}', b.get(k, MISSING), o.get(k, MISSING), t.get(k, MISSING)) for k in names}
            return {k: v for k, v in both.items() if v is not MISSING}
        if isinstance(o, list) and isinstance(t, list) and isinstance(b, list) and all(isinstance(v, str) for v in b + o + t):
            kept = [v for v in o if v in t or v not in b] + [v for v in t if v not in o and v not in b]
            return sorted(kept) if o == sorted(o) else kept
        return one_side(f'{REACH} {at}', b, o, t)

    for ascii_only in (True, False):
        for end in ('', '\n'):
            if json.dumps(json.loads(ours), indent=1, ensure_ascii=ascii_only) + end == ours:
                return json.dumps(merge('', *(json.loads(s) for s in (base, ours, theirs))), indent=1, ensure_ascii=ascii_only) + end
    raise Left(f'{REACH}: not written as this tool writes it')


def resolve(root):
    """Every conflicted file settled, or none written."""
    files = git(root, 'diff', '--name-only', '--diff-filter=U').split('\n')
    settled = {}
    for name in filter(None, files):
        stages = [git(root, 'show', f':{n}:{name}') for n in (1, 2, 3)]
        text = (root / name).read_text(encoding='utf-8')
        if name == TRACKER:
            settled[name] = tracker(text, *stages)
        elif name == REACH:
            settled[name] = table(*stages)
        elif LISTS.search(name):
            settled[name] = entries(text, name)
        else:
            raise Left(f'{name}: no rule for this file')
    for name, text in settled.items():
        (root / name).write_text(text, encoding='utf-8')
        git(root, 'add', '--', name)
    return sorted(settled)


def changed(root, a, b):
    """The lines a diff adds and removes, each with its file; a list entry without its comma."""
    out, name = Counter(), ''
    for line in git(root, 'diff', '--no-renames', '-U0', a, b).split('\n'):
        if line.startswith(('+++ ', '--- ')):
            if line[4:] != '/dev/null':
                name = line[6:]
        elif line[:1] in '+-' and line:
            body = line[1:]
            if LISTS.search(name) and re.match(r'^\s*"[^"]+",?\s*$', body):
                body = body.rstrip().rstrip(',')
            out[name, line[0], body] += 1
    for name, sign, body in list(out):
        # A line only moved, or one whose comma alone changed, is no change.
        if sign == '+' and LISTS.search(name):
            same = min(out[name, '+', body], out[name, '-', body])
            out[name, '+', body] -= same
            out[name, '-', body] -= same
    return +out


def own_base(root, before, member):
    """
    What a member's own diff is measured from: its merge base with the train, or, where it has more than one, those merged as git's own
    merge does. A member that holds an earlier member's work and a merge of main has two (train 61, #862 with #834 in it); measured from
    either alone, the other's lines read as lost. None when they do not merge cleanly.
    """
    bases = git(root, 'merge-base', '--all', before, member).split()
    base = bases[0]
    for other in bases[1:]:
        tree = subprocess.run(['git', '-C', str(root), 'merge-tree', '--write-tree', base, other], capture_output=True, text=True, encoding='utf-8')
        if tree.returncode:
            return None
        base = git(root, '-c', 'user.name=train', '-c', 'user.email=train@example.invalid', 'commit-tree', tree.stdout.split()[0],
                   '-p', base, '-p', other, '-m', 'merge bases').strip()
    return base


def steps(root, base):
    """For each first-parent merge since {@code base}, the lines missing from it and those not its member's."""
    found = []
    for line in git(root, 'rev-list', '--reverse', '--first-parent', '--merges', '--parents', f'{base}..HEAD').split('\n'):
        if not line:
            continue
        merge, before, member = line.split()[:3]
        subject = git(root, 'log', '-1', '--format=%s', merge).strip()
        since = own_base(root, before, member)
        if since is None:
            found.append({'merge': merge[:9], 'subject': subject, 'unmeasured': 'its merge bases do not merge cleanly: compare it by hand',
                          'missing': [], 'not_its_own': []})
            continue
        own = changed(root, since, member)
        did = changed(root, before, merge)
        found.append({'merge': merge[:9], 'subject': subject,
                      'missing': [list(k) for k in (own - did)], 'not_its_own': [list(k) for k in (did - own)]})
    return found


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__.split('\n')[0])
    parser.add_argument('--root', type=Path, default=Path('.'))
    commands = parser.add_subparsers(dest='command', required=True)
    commands.add_parser('resolve')
    commands.add_parser('steps').add_argument('base')
    args = parser.parse_args(argv)
    try:
        if args.command == 'resolve':
            print(json.dumps({'settled': resolve(args.root)}, indent=2))
            return 0
        found = steps(args.root, args.base)
        wrong = [s for s in found if s['missing'] or s['not_its_own'] or 'unmeasured' in s]
        print(json.dumps({'merges': len(found), 'different': wrong}, indent=2, ensure_ascii=False))
        return 1 if wrong or not found else 0
    except Left as left:
        print(json.dumps({'left': str(left)}, indent=2, ensure_ascii=False))
        return 1
    except (RuntimeError, OSError, ValueError) as failed:
        print(f'train.py: {failed}', file=sys.stderr)
        return 2


if __name__ == '__main__':
    sys.exit(main())
