#!/usr/bin/env python3
"""Offline support checks. Python standard library only; never starts builds/providers/servers."""
from __future__ import annotations

import argparse
import hashlib
import json
import math
import os
from pathlib import Path, PurePosixPath
import re
import shutil
import stat
import statistics
import sys
import tempfile
from urllib.parse import unquote, urlsplit
import xml.etree.ElementTree as ET
import zipfile

MAX_FILE = 8 * 1024 * 1024
MAX_BUNDLE = 32 * 1024 * 1024
ALLOWED_EVIDENCE = {'.md', '.txt', '.xml', '.json'}
SECRET_NAME = re.compile(r'(^\.|credential|secret|token|password|private.?key|\.pem$|\.key$)', re.I)
SECRET_CONTENT = re.compile(r'(?:sk-(?:ant-)?[A-Za-z0-9_-]{16,}|-----BEGIN [A-Z ]*PRIVATE KEY-----|(?:api[_-]?key|authorization|password)\s*[=:]\s*["\']?(?!null\b|none\b|false\b|<|\$\{|\*\*\*|redacted\b)[A-Za-z0-9/+_.-]{12,})', re.I)


def read_bytes(path: Path, limit: int = MAX_FILE) -> bytes:
    if path.is_symlink() or not path.is_file():
        raise ValueError(f'Expected a regular, non-symlink file: {path.name}')
    with path.open('rb') as stream:
        data = stream.read(limit + 1)
    if len(data) > limit:
        raise ValueError(f'File exceeds size limit: {path.name}')
    return data


def reports(paths: list[Path]) -> dict:
    """Count test cases, never aggregate suite attributes twice; reject duplicate identities."""
    files = sorted({p for path in paths for p in (path.rglob('*.xml') if path.is_dir() else [path])})
    if not files:
        raise ValueError('No XML reports found')
    cases = {}
    for path in files:
        data = read_bytes(path)
        if b'<!DOCTYPE' in data.upper() or b'<!ENTITY' in data.upper():
            raise ValueError('DTD/entity declarations are not accepted')
        root = ET.fromstring(data)
        if root.tag not in {'testsuite', 'testsuites'}:
            raise ValueError(f'Not a JUnit report: {path.name}')
        for case in root.iter('testcase'):
            name = case.get('name')
            if not name:
                raise ValueError('Unnamed test case')
            key = case.get('classname', '') + '::' + name
            if key in cases:
                raise ValueError(f'Duplicate test identity; analyze repeated runs separately: {key}')
            seconds = float(case.get('time', '0'))
            if not math.isfinite(seconds) or seconds < 0:
                raise ValueError('Test duration must be finite and nonnegative')
            status = next((tag for tag in ('error', 'failure', 'skipped') if case.find(tag) is not None), 'passed')
            cases[key] = {'status': status, 'seconds': seconds}
        for suite in root.iter('testsuite'):
            direct = suite.findall('testcase')
            if direct and suite.get('tests') is not None and int(suite.get('tests')) != len(direct):
                raise ValueError(f'Suite count disagrees with test cases: {path.name}')
            if direct:
                for attribute, tag in (('failures', 'failure'), ('errors', 'error'), ('skipped', 'skipped')):
                    actual = sum(case.find(tag) is not None for case in direct)
                    if suite.get(attribute) is not None and int(suite.get(attribute)) != actual:
                        raise ValueError(f'Suite {attribute} disagree with test cases: {path.name}')
            elif not suite.findall('testsuite') and any(int(suite.get(key, '0')) for key in ('errors', 'failures')):
                raise ValueError('Suite-level failure has no represented test cases')
    if not cases:
        raise ValueError('Reports contain no test cases')
    totals = {key: 0 for key in ('tests', 'passed', 'failure', 'error', 'skipped')}
    for case in cases.values():
        totals['tests'] += 1
        totals[case['status']] += 1
    totals['seconds'] = round(sum(c['seconds'] for c in cases.values()), 6)
    return {'files': len(files), 'totals': totals, 'cases': dict(sorted(cases.items())),
            'scope': 'Only the supplied reports; no native or live qualification inferred.'}


def regression(before: dict, after: dict) -> dict:
    a, b = before['cases'], after['cases']
    return {'regressed': sorted(k for k in a.keys() & b.keys() if a[k]['status'] == 'passed' and b[k]['status'] in {'failure', 'error'}),
            'fixed': sorted(k for k in a.keys() & b.keys() if a[k]['status'] in {'failure', 'error'} and b[k]['status'] == 'passed'),
            'missing': sorted(a.keys() - b.keys()), 'added': sorted(b.keys() - a.keys()),
            'newly_skipped': sorted(k for k in a.keys() & b.keys() if a[k]['status'] != 'skipped' and b[k]['status'] == 'skipped')}


def repeated(runs: list[dict]) -> dict:
    if len(runs) < 2:
        raise ValueError('Repeated-run analysis needs at least two runs')
    keys = set().union(*(run['cases'] for run in runs))
    states = {key: [run['cases'].get(key, {}).get('status', 'missing') for run in runs] for key in sorted(keys)}
    return {'runs': len(runs), 'flaky': {k: v for k, v in states.items() if 'passed' in v and any(s in {'failure', 'error'} for s in v)},
            'incomplete': {k: v for k, v in states.items() if 'missing' in v},
            'always_failed': [k for k, v in states.items() if all(s in {'failure', 'error'} for s in v)]}


def safe_path(root: Path, relative: str) -> Path:
    root = root.resolve()
    if '\\' in relative:
        raise ValueError('Use repository-relative POSIX paths')
    key = PurePosixPath(relative)
    if key.is_absolute() or '..' in key.parts or not key.parts or ':' in relative:
        raise ValueError('Path must stay inside the repository')
    path = root
    for part in key.parts:
        path = path / part
        if path.is_symlink():
            raise ValueError('Symlinks are not accepted')
    if not path.resolve().is_relative_to(root):
        raise ValueError('Path escapes repository')
    return path


def bundle(root: Path, inputs: list[str], destination: Path) -> dict:
    """Explicit evidence files only, no directories, symlinks, credentials, databases or raw logs."""
    payload = {}
    total = 0
    for relative in inputs:
        path = safe_path(root, relative)
        if path.suffix.lower() not in ALLOWED_EVIDENCE or any(SECRET_NAME.search(part) for part in PurePosixPath(relative).parts):
            raise ValueError('Evidence input has an excluded name or type')
        data = read_bytes(path)
        text = data.decode('utf-8')
        if path.suffix.lower() == '.xml':
            if '<!DOCTYPE' in text.upper() or '<!ENTITY' in text.upper():
                raise ValueError('DTD/entity declarations are not accepted')
            xml = ET.fromstring(text)
            # Console output and assertion messages can contain application data. Keep outcomes only.
            for parent in xml.iter():
                for child in list(parent):
                    if child.tag in {'system-out', 'system-err', 'properties'}:
                        parent.remove(child)
                    elif child.tag in {'failure', 'error'}:
                        child.clear()
            data = ET.tostring(xml, encoding='utf-8', xml_declaration=True)
            text = data.decode('utf-8')
        if SECRET_CONTENT.search(text):
            raise ValueError('Possible credentials in evidence; sanitize before bundling')
        key = PurePosixPath(relative).as_posix()
        if key == 'SHA256SUMS.json' or key in payload:
            raise ValueError('Duplicate or reserved archive entry')
        payload[key] = data
        total += len(data)
        if total > MAX_BUNDLE:
            raise ValueError('Evidence exceeds bundle size limit')
    if not payload:
        raise ValueError('Select at least one evidence file')
    checksums = {key: hashlib.sha256(data).hexdigest() for key, data in sorted(payload.items())}
    payload['SHA256SUMS.json'] = (json.dumps(checksums, indent=2, sort_keys=True) + '\n').encode()
    if destination.is_symlink():
        raise ValueError('Output cannot be a symlink')
    destination = destination.resolve()
    if any(destination == safe_path(root, name).resolve() for name in inputs):
        raise ValueError('Output cannot replace an evidence input')
    destination.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.NamedTemporaryFile(dir=destination.parent, delete=False) as temporary:
        temporary_path = Path(temporary.name)
    try:
        with zipfile.ZipFile(temporary_path, 'w', zipfile.ZIP_DEFLATED) as archive:
            for name, data in sorted(payload.items()):
                info = zipfile.ZipInfo(name, (1980, 1, 1, 0, 0, 0))
                info.compress_type = zipfile.ZIP_DEFLATED
                info.external_attr = (stat.S_IFREG | 0o644) << 16
                archive.writestr(info, data)
        os.replace(temporary_path, destination)
    finally:
        temporary_path.unlink(missing_ok=True)
    return {'files': checksums, 'bytes': total, 'sha256': hashlib.sha256(destination.read_bytes()).hexdigest()}


def anchors(markdown: str) -> set[str]:
    result = set(re.findall(r'(?:id|name)=["\']([^"\']+)["\']', markdown))
    used = {}
    for heading in re.findall(r'^#{1,6}\s+(.+?)\s*#*$', markdown, re.M):
        slug = re.sub(r'[^\w\- ]', '', heading.lower()).replace(' ', '-')
        n = used.get(slug, 0)
        used[slug] = n + 1
        result.add(slug if n == 0 else f'{slug}-{n}')
    return result


def links(root: Path, inputs: list[str]) -> dict:
    problems = []
    checked = 0
    for relative in inputs:
        path = safe_path(root, relative)
        source = read_bytes(path).decode('utf-8')
        source = re.sub(r'```.*?```', '', source, flags=re.S)
        for target in re.findall(r'!?\[[^\]]*\]\(([^)]+)\)', source):
            target = target.strip().split(' "', 1)[0].strip('<>')
            url = urlsplit(target)
            if url.scheme or url.netloc:
                continue  # Offline checks never contact a remote URL.
            checked += 1
            resolved = path.parent / unquote(url.path) if url.path else path
            try:
                # Normalize ../ links while ensuring final target stays inside root; then check symlinks.
                resolved = Path(os.path.abspath(resolved))
                relative_target = resolved.relative_to(root.resolve()).as_posix()
                checked_path = safe_path(root, relative_target)
                if not checked_path.exists():
                    raise ValueError('missing target')
                if url.fragment and checked_path.suffix.lower() == '.md' and unquote(url.fragment) not in anchors(read_bytes(checked_path).decode('utf-8')):
                    raise ValueError('missing heading anchor')
            except (ValueError, OSError) as error:
                problems.append({'file': relative, 'target': target, 'reason': str(error)})
    return {'checked': checked, 'problems': problems,
            'scope': 'Inline relative Markdown links/headings only; reference links and external URLs are not checked.'}


TRACKER_ROW = re.compile(r'^\| ([A-Z][A-Za-z0-9–-]*) \|')
TRACKER_ITEM = re.compile(r'^( *)- \[[ x]\] ([A-Z][A-Za-z0-9–-]*)\s')


def id_order(feature_id: str) -> list:
    """A tracker ID's place: its numbers compared as numbers, so F-22c4 comes before F-22c40, and its letters as letters."""
    return [(0, int(t), '') if t.isdigit() else (1, 0, t) for t in re.findall(r'\d+|[A-Za-z]+|[–-]', feature_id)]


def out_of_order(text: str) -> list:
    """Each tracker table row and each checklist item placed before an ID that should come ahead of it, as 'line: previous > this'.

    Rows are compared within each table; checklist items with their siblings under the same parent, the indented ones
    under the item above them. New rows and items go at their ID's place, so that PRs adding them touch different lines."""
    lines = text.split('\n')
    found = []
    previous_row = None
    siblings = {}
    for number, line in enumerate(lines, 1):
        row = TRACKER_ROW.match(line)
        if row:
            if previous_row and id_order(row.group(1)) < id_order(previous_row):
                found.append(f'{number}: {previous_row} > {row.group(1)}')
            previous_row = row.group(1)
        else:
            previous_row = None
        item = TRACKER_ITEM.match(line)
        if item:
            indent, key = len(item.group(1)), item.group(2)
            for deeper in [level for level in siblings if level > indent]:
                del siblings[deeper]
            if indent in siblings and id_order(key) < id_order(siblings[indent]):
                found.append(f'{number}: {siblings[indent]} > {key}')
            siblings[indent] = key
        else:
            siblings = {}
    return found


def tracker(root: Path) -> dict:
    text = read_bytes(root / 'docs/feature-spec.md').decode()
    complete = re.findall(r'^- \[x\] ([A-Z][A-Z0-9-]*[a-z0-9]*)\s+[—-]\s+(.+)$', text, re.M)
    ids = re.findall(r'^- \[[ x]\] ([A-Z][A-Z0-9-]*[a-z0-9]*)\s+[—-]', text, re.M)
    duplicates = sorted({key for key in ids if ids.count(key) > 1})
    undocumented = [key for key, line in complete if not re.search(r'\d{4}-\d{2}-\d{2}', line) or '](' not in line]
    return {'completed': len(complete), 'duplicate_ids': duplicates, 'missing_dated_evidence': undocumented,
            'out_of_order': out_of_order(text),
            'scope': 'Checks tracker syntax, ID order and dated links; does not certify evidence or acceptance criteria.'}


GAMETEST_SOURCES = 'companion-server-adapter/src/gametest/java'
GAMETEST_MOD = 'companion-server-adapter/src/gametest/resources/fabric.mod.json'
# GameTest classes run apart from the regression suite, each named here with its reason, and run with
# tools/run-apart.sh <Class> [-Dkindred.x=y], which puts the entrypoint list back after (F-22c61).
RUN_APART = {
    'dev.kindred.fabric.NativeWayInAboveGameTests': 'the way into its portal from a little too high (F-25c6n51), which main fails until that is mended',
    'dev.kindred.fabric.NativeDuelBenchmarkGameTests': 'the baseline-duel benchmark (E-41b), run alone with -Dkindred.duels',
    'dev.kindred.fabric.NativeFishingFamishedGameTests': 'the nearly starved player with water far off (F-25c4ey3): told, no bar to pass',
    'dev.kindred.fabric.NativeHoglinStopGameTests': 'the parked hoglin stop (F-25c6i5), which main fails until its row is taken up again',
    'dev.kindred.fabric.NativeLowRoofRoomGameTests': 'the cave room under a low roof (F-25c6i17a), 77 of 80 where its bar allows one dead, parked until F-25c6i17h',
    'dev.kindred.fabric.NativeOpenSeaAfloatApartGameTests': 'what a player afloat on an open sea does (F-25c4eo5), to be read and not passed',
    'dev.kindred.fabric.NativeMeleeMechanicsGameTests': 'the melee mechanics trials (E-41b), run alone with -Dkindred.trials',
    'dev.kindred.fabric.NativeCastWaterBackGameTests': 'the corpus\'s 404 frame in the pocket (F-22c221): 42 of 43, its one red the water rule against the cast\'s walk (F-25c4eo8); joins at 40 of 40 once that is mended',
    'dev.kindred.fabric.NativeTreedStrikeFreeGameTests': 'FREE, a free hoglin under a treed player (F-25c6p9): told, not passed; it dies once in forty by main\'s own F-25c6i5 stop',
    'dev.kindred.fabric.NativeThreeBlazesGameTests': 'three blazes at once (F-25c6i23), counted by deaths, a side against another',
    'dev.kindred.fabric.NativeFightPassedOverSceneGameTests': 'a kept moment of e40c16, 303 Sol before a blaze it cannot get at (F-25c6i34): told, no bar to pass',
    'dev.kindred.fabric.NativeWalkOrClimbApartGameTests': 'two of the four walk-or-climb cases (F-25c4fm), which main passed before F-35c3 too',
}


# Sources whose parks hold one tick to a live server's pace, 50 ms at most, and no longer: the suite's own pacing
# (GameTestPacing, F-22c5) and three fixtures that weigh a running skill against a live server's ticks (F-22c26).
TICK_PACING = {'GameTestPacing.java', 'NativeAccountingGameTests.java', 'NativeNavigationGameTests.java'}


def entrypoints(root: Path) -> dict:
    """Every GameTest class is registered for the suite, and nothing registered is missing: a narrowed list left
    over from a local run would otherwise run a fraction of the suite and pass (F-22c61)."""
    data = json.loads(read_bytes(root / GAMETEST_MOD))
    listed = data.get('entrypoints', {}).get('fabric-gametest', [])
    if not isinstance(listed, list) or not all(isinstance(name, str) for name in listed):
        raise ValueError('fabric-gametest entrypoints must be a list of class names')
    classes = {}
    parks = []
    for path in sorted((root / GAMETEST_SOURCES).rglob('*.java')):
        text = read_bytes(path).decode()
        # No GameTest source waits out real time: GameTests run on the server thread, and a sleep or park there stalls
        # every test running beside it (F-22c101: a fixture's real-time wait made 6.2 s ticks on CI).
        for number, line in enumerate(text.splitlines(), 1):
            if path.name in TICK_PACING: break
            if re.search(r'\bThread\.sleep\s*\(|\bLockSupport\.park', line) and not line.lstrip().startswith(('//', '*')):
                parks.append(f'{path.relative_to(root)}:{number} sleeps or parks a thread: {line.strip()}')
        if not re.search(r'@(?:net\.minecraft\.test\.)?GameTest\b', text):
            continue
        package = re.search(r'^package ([\w.]+);', text, re.M)
        classes[(package.group(1) + '.' if package else '') + path.stem] = str(path.relative_to(root))
    unlisted = sorted(name for name in classes if name not in listed and name not in RUN_APART)
    missing = sorted(name for name in listed if name not in classes)
    duplicated = sorted({name for name in listed if listed.count(name) > 1})
    apart_listed = sorted(name for name in RUN_APART if name in listed)
    problems = [f'{name} has GameTests but is not registered' for name in unlisted]
    problems += [f'{name} is registered but has no GameTest source' for name in missing]
    problems += [f'{name} is registered twice' for name in duplicated]
    problems += [f'{name} runs apart from the suite but is registered' for name in apart_listed]
    problems += parks
    return {'registered': len(listed), 'classes': len(classes), 'run_apart': sorted(RUN_APART), 'problems': problems,
            'scope': 'Static: the GameTest classes under the gametest sources against fabric.mod.json, and no thread sleep or park in them; runs nothing.'}


# Fixture ground kept outside a test's plot (F-22c151): each test's reach past its plot, west, east, north and south, in
# FIXTURE_REACH, which the gametest placement reserves round the plot and FixtureBounds enforces (ground kept past it
# fails the test). Measured from CI's "Fixture placement: <test>: plot A to B; kept C to D" lines, one file per run (a
# run's shards' logs together). A test whose reach differed between the runs read gets REACH_VARIES more each way, its
# range kept beside it: chunk-aligned faction ground trades west for east as the plot falls in its chunk, and a few
# tests keep ground where an event happens. A box DETACHED or more from its plot is at a fixed place (the faction world's
# spawn): its test is listed as detached, not reserved.
FIXTURE_REACH = 'companion-server-adapter/src/gametest/resources/kindred_gametest/fixture-reach.json'
REACH_VARIES = 16
DETACHED = 10_000
# Ground a test keeps in the Nether near its plot (F-22c151a): measured against the plot's image there, floored by eight, as
# a span each axis, the most a box was wide outside the image west and east together, north and south together. The hall
# slides with its chunk or its portal's landing from run to run while its size holds, so the span, reserved each way round
# the image, holds it wherever it falls. Ground in the End, or in the Nether NETHER_DETACHED or more from the image, is at
# a fixed place: its test is detached.
NETHER_SCALE = 8
NETHER_DETACHED = DETACHED // NETHER_SCALE
_ELSEWHERE = re.compile(r'Fixture placement elsewhere: (\S+): (\S+): plot (-?\d+), (-?\d+), (-?\d+) to (-?\d+), (-?\d+), (-?\d+); kept (.*)$')
_PLACEMENT = re.compile(r'Fixture placement: (\S+): plot (-?\d+), (-?\d+), (-?\d+) to (-?\d+), (-?\d+), (-?\d+); kept (.*)$')
_BOX = re.compile(r'(-?\d+), (-?\d+), (-?\d+) to (-?\d+), (-?\d+), (-?\d+)')


def _open_text(path: Path):
    data = read_bytes(path)
    if path.suffix == '.gz':
        import gzip
        data = gzip.decompress(data)
    return data.decode('utf-8', errors='replace').splitlines()


def placements(path: Path) -> tuple[dict, set]:
    """One run's reach by test, [west, east, north, south], from its placement lines; and the tests with a detached box."""
    reach, detached = {}, set()
    for line in _open_text(path):
        m = _PLACEMENT.search(line.strip())
        if not m:
            continue
        test = m.group(1)
        px0, _, pz0, px1, _, pz1 = map(int, m.groups()[1:7])
        r = reach.get(test, [0, 0, 0, 0])
        for box in _BOX.findall(m.group(8)):
            x0, _, z0, x1, _, z1 = map(int, box)
            side = [max(0, px0 - x0), max(0, x1 - px1), max(0, pz0 - z0), max(0, z1 - pz1)]
            if max(side) >= DETACHED:
                detached.add(test)
                continue
            r = [max(a, b) for a, b in zip(r, side)]
        reach[test] = r
    return reach, detached


def elsewhere_placements(path: Path) -> tuple[dict, dict, set]:
    """One run's Nether ground by test: its span [x, z] and its most each side past the image [west, east, north, south];
    and the tests with ground at a fixed place (the End, or the Nether far off)."""
    spans, sides, detached = {}, {}, set()
    for line in _open_text(path):
        m = _ELSEWHERE.search(line.strip())
        if not m:
            continue
        test, dimension = m.group(1), m.group(2)
        px0, _, pz0, px1, _, pz1 = map(int, m.groups()[2:8])
        ix0, ix1, iz0, iz1 = px0 // NETHER_SCALE, px1 // NETHER_SCALE, pz0 // NETHER_SCALE, pz1 // NETHER_SCALE
        for box in _BOX.findall(m.group(9)):
            x0, _, z0, x1, _, z1 = map(int, box)
            side = [max(0, ix0 - x0), max(0, x1 - ix1), max(0, iz0 - z0), max(0, z1 - iz1)]
            if dimension != 'minecraft:the_nether' or max(side) >= NETHER_DETACHED:
                detached.add(test)
                continue
            sides[test] = [max(a, b) for a, b in zip(sides.get(test, [0, 0, 0, 0]), side)]
            span = [side[0] + side[1], side[2] + side[3]]
            spans[test] = [max(a, b) for a, b in zip(spans.get(test, [0, 0]), span)]
    return spans, sides, detached


def _named(pairs: list[str] | None, flag: str) -> dict:
    """TEST:REASON pairs, by test."""
    named = {}
    for pair in pairs or []:
        test, sep, reason = pair.partition(':')
        if not sep or not test.strip() or not reason.strip():
            raise ValueError(f'{flag} takes TEST:REASON, with a reason: {pair!r}')
        named[test.strip()] = reason.strip()
    return named


def fixture_reach(root: Path, runs: list[Path], write: bool = True, replace: bool = False,
                  reasons_for: list[str] | None = None, raise_for: list[str] | None = None) -> dict:
    """The reach table from one or more runs' logs: the most each test reached each way, more for one that varied.

    By default the runs are merged into the table there is, and nothing recorded changes by itself: a test the table
    lacks is added only with its reason (--reason TEST:REASON); an entry the runs exceed is reported, and the command
    fails, unless it is named to be raised with its reason (--raise TEST:REASON), for a raise is how a real overreach
    would otherwise be recorded away. Nothing is lowered or dropped: a run of a few classes must not wipe the rest. With
    replace, the table is rebuilt from the runs alone, as it was first built.
    """
    if not runs:
        raise ValueError('reach needs at least one run log')
    read = [placements(p) for p in runs]
    if not any(r for r, _ in read):
        raise ValueError('no "Fixture placement" lines in the logs given')
    tests = sorted(set().union(*(r.keys() for r, _ in read)))
    table, varies = {}, {}
    for test in tests:
        seen = [r[test] for r, _ in read if test in r]
        most = [max(v[i] for v in seen) for i in range(4)]
        if len({tuple(v) for v in seen}) > 1:
            least = [min(v[i] for v in seen) for i in range(4)]
            varies[test] = {'least': least, 'most': most}
            most = [m + REACH_VARIES for m in most]
        if any(most):
            table[test] = most
    detached = sorted(set().union(*(d for _, d in read)))
    away = [elsewhere_placements(p) for p in runs]
    spans, sides = {}, {}
    for s_, d_, far in away:
        for test, v in s_.items():
            spans[test] = [max(a, b) for a, b in zip(spans.get(test, [0, 0]), v)]
        for test, v in d_.items():
            sides[test] = [max(a, b) for a, b in zip(sides.get(test, [0, 0, 0, 0]), v)]
        detached = sorted(set(detached) | far)
    nether = dict(spans)
    old = json.loads(read_bytes(root / FIXTURE_REACH)) if (root / FIXTURE_REACH).exists() else {}
    reasons = dict(old.get('reasons', {}))
    given, raising = _named(reasons_for, '--reason'), _named(raise_for, '--raise')
    added, raised, problems = [], [], []
    if not replace and old:
        merged = {t: list(v) for t, v in old.get('reach', {}).items()}
        for test, most in table.items():
            if test not in merged:
                if test in given:
                    merged[test] = most
                    reasons[test] = given[test]
                    added.append(test)
                else:
                    problems.append(f'{test} reaches {most} with no entry: add it with --reason {test}:<why it reaches>')
            elif any(m > r for m, r in zip(most, merged[test])):
                if test in raising:
                    merged[test] = [max(m, r) for m, r in zip(most, merged[test])]
                    reasons[test] = raising[test]
                    raised.append(test)
                else:
                    problems.append(f'{test} reaches {most} past its recorded {merged[test]}: left as it is; '
                                    f'raise it only with --raise {test}:<why>, or find the overreach')
        table = merged
        varies = {**old.get('varies', {}), **{t: v for t, v in varies.items() if t in added or t in raised}}
        detached = sorted(set(old.get('detached', [])) | set(detached))
        # The Nether spans the same way: a new one only with its reason; one a box passes, on either side, only raised.
        held = {t: list(v) for t, v in old.get('nether', {}).items()}
        for test, span in spans.items():
            if test not in held:
                if test in given:
                    held[test] = span
                    reasons[test] = given[test]
                    if test not in added: added.append(test)
                else:
                    problems.append(f'{test} keeps Nether ground spanning {span} with no entry: add it with --reason {test}:<why>')
            elif any(sides[test][i] > held[test][i // 2] for i in range(4)):
                if test in raising:
                    held[test] = [max(held[test][0], span[0], sides[test][0], sides[test][1]),
                                  max(held[test][1], span[1], sides[test][2], sides[test][3])]
                    reasons[test] = raising[test]
                    if test not in raised: raised.append(test)
                else:
                    problems.append(f'{test} keeps Nether ground {sides[test]} past its image, beyond its span {held[test]}: '
                                    f'left as it is; raise it only with --raise {test}:<why>, or find the overreach')
        for test in sorted(set(given) - set(added)):
            problems.append(f'--reason {test}: no new entry for it in these runs')
        for test in sorted(set(raising) - set(raised)):
            problems.append(f'--raise {test}: the runs do not exceed its entry')
        nether = held
    reasons = {t: r for t, r in reasons.items() if t in table or t in nether}
    out = {'reach': table, 'nether': nether, 'elsewhere_enforced': bool(old.get('elsewhere_enforced', False)),
           'unanchored': sorted(t for t in old.get('unanchored', []) if t in nether),
           'varies': varies, 'detached': detached, 'reasons': reasons, 'runs': len(runs),
           'note': 'F-22c151: support.py reach <run logs> [--reason TEST:WHY] [--raise TEST:WHY] [--replace]; west, east, '
                   'north, south in blocks past the plot; varies: +' + str(REACH_VARIES) + ' each way over the most seen. '
                   'Never widen an entry without saying why in the change. nether (F-22c151a): span x, z in Nether '
                   'blocks round the plot\'s image (floored by 8), reserved each way scaled; elsewhere_enforced: refuse, not '
                   'only log, Nether and End ground past it.'}
    if write and not problems:
        (root / FIXTURE_REACH).parent.mkdir(parents=True, exist_ok=True)
        (root / FIXTURE_REACH).write_text(json.dumps(out, indent=1, sort_keys=True) + '\n')
    return {'tests': len(tests), 'reaching': len(table), 'nether': len(nether), 'varies': len(varies), 'detached': detached, 'runs': len(runs),
            'added': sorted(added), 'raised': sorted(raised), 'replaced': replace, 'problems': problems,
            'table': FIXTURE_REACH if write and not problems else None}


def _gametest_batches(root: Path) -> dict:
    """Each GameTest's template path and its batch: its batchId, or fabric's default batch for one with none."""
    batches = {}
    for path in sorted((root / GAMETEST_SOURCES).rglob('*.java')):
        text = read_bytes(path).decode()
        for m in re.finditer(r'@(?:net\.minecraft\.test\.)?GameTest\b([^\n]*)\n(?:\s*@[^\n]*\n)*\s*public\s+void\s+(\w+)\s*\(', text):
            batch = re.search(r'batchId\s*=\s*"([^"]*)"', m.group(1))
            batches[f'{path.stem}.{m.group(2)}'.lower()] = batch.group(1) if batch else 'defaultBatch'
    return batches


def _gametest_names(root: Path) -> set:
    return set(_gametest_batches(root))


CROSSING_REACH = 32   # NativeFortressWalkGameTests.PORTAL_SEARCH (24), and the most its stand lies off the image (8)


def _crossing_classes(root: Path) -> set[str]:
    """The GameTest classes, lower case, that stage a Nether crossing by NativeFortressWalkGameTests.portal."""
    found = set()
    for path in (root / GAMETEST_SOURCES).rglob('*GameTests.java'):
        text = path.read_text(encoding='utf-8')
        if 'NativeFortressWalkGameTests.portal(' in text or 'FixtureGround.otherPortalsCleared(' in text:
            found.add(path.stem.lower())
    return found


def reach_check(root: Path) -> dict:
    """The reach table is well formed and names only tests that exist: a renamed or removed test leaves no stale room."""
    path = root / FIXTURE_REACH
    data = json.loads(read_bytes(path))
    batches = _gametest_batches(root)
    names = set(batches)
    problems = []
    reach = data.get('reach')
    if not isinstance(reach, dict):
        raise ValueError(f'{FIXTURE_REACH}: "reach" must be an object')
    for test, value in sorted(reach.items()):
        if not (isinstance(value, list) and len(value) == 4 and all(isinstance(v, int) and v >= 0 for v in value)):
            problems.append(f'{test}: reach must be four whole blocks, west, east, north, south')
        if test not in names:
            problems.append(f'{test} has a recorded reach but no such GameTest')
    nether = data.get('nether', {})
    if not isinstance(nether, dict):
        raise ValueError(f'{FIXTURE_REACH}: "nether" must be an object')
    for test, value in sorted(nether.items()):
        if not (isinstance(value, list) and len(value) == 2 and all(isinstance(v, int) and v >= 0 for v in value)):
            problems.append(f'{test}: a Nether span must be two whole Nether blocks, x and z')
        if test not in names:
            problems.append(f'{test} has a recorded Nether span but no such GameTest')
    # An unanchored hall (F-22c151b) stands where its player or portal came out, not round its plot's image: its span is
    # noted past, not refused, until its fixture anchors it. Each must have a span, so it is reserved.
    for test in data.get('unanchored', []):
        if test not in nether:
            problems.append(f'{test} is listed as unanchored but has no Nether span')
    # A staged crossing (NativeFortressWalkGameTests.portal) keeps every other portal it takes away, up to 24 from a stand
    # up to 8 from the image: a span under 32 is refused only in the runs where such a portal was left (F-22c151c).
    callers = _crossing_classes(root)
    for test, value in sorted(nether.items()):
        if test.split('.')[0] in callers and test not in data.get('unanchored', []) and test in names and min(value) < CROSSING_REACH:
            problems.append(f'{test} stages a crossing by NativeFortressWalkGameTests.portal, which keeps portals up to {CROSSING_REACH} '
                            f'from the image, but its Nether span is {value}: at least {CROSSING_REACH} each way (F-22c151c)')
    if not isinstance(data.get('elsewhere_enforced', False), bool):
        problems.append('elsewhere_enforced must be true or false')
    # A detached test keeps ground at a fixed place (the faction world's spawn), where every detached test keeps it: the
    # five overlap one another. Batches run one after another and each puts its ground back as it ends, so a detached
    # test is safe only alone in its batch, never beside another test (F-22c151).
    for test in data.get('detached', []):
        if test not in names:
            problems.append(f'{test} is listed as detached but no such GameTest')
            continue
        beside = sorted(t for t, b in batches.items() if b == batches[test] and t != test)
        if beside:
            problems.append(f'{test} keeps ground at a fixed place but shares batch {batches[test]} with {beside[:3]}')
    return {'recorded': len(reach), 'nether': len(nether), 'unanchored': len(data.get('unanchored', [])), 'elsewhere_enforced': data.get('elsewhere_enforced', False), 'detached': len(data.get('detached', [])), 'gametests': len(names), 'problems': problems,
            'scope': 'Static: the fixture reach table against the GameTest sources; the reach itself is enforced as tests keep ground.'}


# The native suite split across parallel CI jobs (F-22c69): each shard runs a share of the registered GameTest classes,
# chosen here, and CI's `build` job checks that every class ran in exactly one shard. Each class's seconds come from a
# few green runs' results (GAMETEST_TIMES, refreshed with `support.py shard-times <run> <run> <run>`, F-22c69b); a class not
# yet timed counts as the median, and `shard` says how many those are. Longest first, each to the shard with the least time so far: the same list on any machine.
GAMETEST_TIMES = 'tools/support-batch-01/gametest-times.json'


def registered(root: Path) -> list[str]:
    listed = json.loads(read_bytes(root / GAMETEST_MOD)).get('entrypoints', {}).get('fabric-gametest', [])
    if not isinstance(listed, list) or not all(isinstance(name, str) for name in listed):
        raise ValueError('fabric-gametest entrypoints must be a list of class names')
    return listed


def shard_plan(root: Path, count: int) -> list[list[str]]:
    if count < 1:
        raise ValueError('The shard count must be at least 1')
    listed = registered(root)
    path = root / GAMETEST_TIMES
    times = json.loads(read_bytes(path)) if path.is_file() else {}
    known = sorted(float(times[name]) for name in listed if name in times)
    median = known[len(known) // 2] if known else 1.0
    weight = {name: float(times.get(name, median)) for name in listed}
    shards = [[] for _ in range(count)]
    load = [0.0] * count
    for name in sorted(dict.fromkeys(listed), key=lambda name: (-weight[name], name)):
        index = min(range(count), key=lambda i: (load[i], i))
        shards[index].append(name)
        load[index] += weight[name]
    return shards


def shard(root: Path, index: int, count: int, output: Path) -> dict:
    """Narrows this checkout's GameTest list to shard `index` of `count` (1-based), for one CI job's throwaway checkout,
    and writes the classes it kept to `output` for the aggregate check. Never run it in a checkout you will commit."""
    if not 1 <= index <= count:
        raise ValueError('The shard index must be between 1 and the shard count')
    listed, path = registered(root), root / GAMETEST_TIMES
    timed = json.loads(read_bytes(path)) if path.is_file() else {}
    classes = shard_plan(root, count)[index - 1]
    mod = root / GAMETEST_MOD
    data = json.loads(read_bytes(mod))
    data['entrypoints']['fabric-gametest'] = classes
    mod.write_text(json.dumps(data, indent=2) + '\n', encoding='utf-8')
    output.parent.mkdir(parents=True, exist_ok=True)
    output.write_text(json.dumps({'index': index, 'count': count, 'classes': classes}, indent=2) + '\n', encoding='utf-8')
    return {'index': index, 'count': count, 'classes': len(classes),
            'untimed_in_all': sum(name not in timed for name in listed), 'problems': [] if classes else ['This shard has no classes'],
            'scope': 'Narrows the GameTest entrypoints of this checkout to one shard; runs nothing.'}


def simple_name(name: str) -> str:
    return name.rsplit('.', 1)[-1].lower()


def shards_check(root: Path, count: int, shard_dir: Path) -> dict:
    """Every registered GameTest class ran in exactly one shard: each shard's list is the plan's, the lists' union is the
    entrypoint list, and each shard's results hold tests of its own classes only, and of each of them."""
    listed = registered(root)
    plan = shard_plan(root, count)
    problems = []
    seen = {}
    for index in range(1, count + 1):
        folder = shard_dir / str(index)
        record = folder / 'classes.json'
        results = folder / 'gametest-results.xml'
        if not record.is_file():
            problems.append(f'Shard {index} left no class list'); continue
        classes = json.loads(read_bytes(record)).get('classes', [])
        if classes != plan[index - 1]:
            problems.append(f'Shard {index} ran a list other than the plan\'s')
        for name in classes:
            seen.setdefault(name, []).append(index)
        if not results.is_file():
            problems.append(f'Shard {index} left no gametest-results.xml'); continue
        ran = {case.get('name', '').split('.', 1)[0] for case in ET.fromstring(read_bytes(results)).iter('testcase')}
        own = {simple_name(name) for name in classes}
        problems += [f'Shard {index} ran tests of {name}, not one of its classes' for name in sorted(ran - own)]
        problems += [f'Shard {index} ran no test of {name}' for name in classes if simple_name(name) not in ran]
    problems += [f'{name} ran in no shard' for name in listed if name not in seen]
    problems += [f'{name} ran in shards {seen[name]}' for name in sorted(seen) if len(seen[name]) > 1]
    problems += [f'{name} ran but is not registered' for name in sorted(seen) if name not in listed]
    return {'registered': len(listed), 'shards': count, 'ran': len(seen), 'problems': problems,
            'scope': 'The shards\' class lists and results against the entrypoint list; runs nothing.'}


def latest_attempts(downloads: Path, prefix: str, run_id: str, dest: Path, by_shard: bool) -> dict:
    """Of a run's artifacts downloaded each into its own folder (`<prefix>-<run>-<attempt>`, or with `by_shard`
    `<prefix>-<shard>-<run>-<attempt>`), the latest attempt of each is copied into `dest` (with `by_shard`, into
    `dest/<shard>`). After a re-run of failed jobs only those jobs upload under the new attempt; the jobs that passed
    keep their first attempt's artifact, and a shard that failed and then passed is read from its re-run, never from
    the attempt it failed in (F-22c140). A shard with no artifact in any attempt is left missing, for the checks after."""
    pattern = re.compile(rf'^{re.escape(prefix)}-' + (r'(\d+)-' if by_shard else r'()') + rf'{re.escape(run_id)}-(\d+)$')
    latest: dict[str, tuple[int, Path]] = {}
    other = []
    for folder in sorted(downloads.iterdir()) if downloads.is_dir() else []:
        match = pattern.match(folder.name)
        if not folder.is_dir() or not match:
            other.append(folder.name); continue
        key, attempt = match.group(1), int(match.group(2))
        if key not in latest or attempt > latest[key][0]:
            latest[key] = (attempt, folder)
    for key, (_, folder) in sorted(latest.items()):
        target = dest / key if by_shard else dest
        target.mkdir(parents=True, exist_ok=True)
        shutil.copytree(folder, target, dirs_exist_ok=True)
    chosen = {(key or prefix): attempt for key, (attempt, _) in sorted(latest.items(), key=lambda item: int(item[0] or 0))}
    return {'prefix': prefix, 'run': run_id, 'chosen_attempts': chosen, 'not_matched': other,
            'scope': 'Copies the latest attempt of each artifact; judges nothing (the checks after do).'}


def shard_times(root: Path, *runs: Path) -> dict:
    """Per-class seconds for GAMETEST_TIMES from whole runs, each a gametest-results.xml or a folder with its shards'
    (searched through): a class counts with the median of the runs that have it, so one slow machine moves nothing."""
    by_simple = {simple_name(name): name for name in registered(root)}
    seen = {}
    for run in runs:
        times = {}
        for report in sorted(run.rglob('gametest-results.xml')) if run.is_dir() else [run]:
            for case in ET.fromstring(read_bytes(report)).iter('testcase'):
                name = by_simple.get(case.get('name', '').split('.', 1)[0])
                if name:
                    times[name] = times.get(name, 0.0) + float(case.get('time', '0'))
        if not times:
            raise ValueError(f'{run} holds no result of a registered GameTest class')
        for name, seconds in times.items():
            seen.setdefault(name, []).append(seconds)
    times = {name: round(statistics.median(each), 1) for name, each in seen.items()}
    (root / GAMETEST_TIMES).write_text(json.dumps(dict(sorted(times.items())), indent=1) + '\n', encoding='utf-8')
    return {'classes': len(times), 'seconds': round(sum(times.values()), 1), 'unmatched': sorted(set(by_simple.values()) - set(times))}


def manifest(root: Path) -> dict:
    data = json.loads(read_bytes(root / 'release-manifest.json'))
    props = dict(re.findall(r'^([\w.]+)=(.+)$', read_bytes(root / 'gradle.properties').decode(), re.M))
    problems = []
    for key, prop in {'minecraft': 'minecraft_version', 'fabricLoader': 'loader_version', 'fabricApi': 'fabric_version', 'version': 'mod_version'}.items():
        if data.get(key) != props.get(prop):
            problems.append(f'{key} disagrees with {prop}')
    wrapper = read_bytes(root / 'gradle/wrapper/gradle-wrapper.properties').decode()
    if f'gradle-{data.get("gradle")}-bin.zip' not in wrapper:
        problems.append('Gradle wrapper version mismatch')
    if not re.search(r'^distributionSha256Sum=[0-9a-f]{64}$', wrapper, re.M):
        problems.append('Wrapper checksum missing or malformed')
    if data.get('javaMajor') != 21:
        problems.append('Java major must remain 21')
    if not isinstance(data.get('liveAcceptanceGatesPassed'), list):
        problems.append('Live gate list missing')
    return {'problems': problems, 'versions': {k: data.get(k) for k in ('minecraft', 'javaMajor', 'gradle', 'version')},
            'scope': 'Version/configuration consistency only; not a build or release qualification.'}


def jar(path: Path) -> dict:
    problems = []
    with zipfile.ZipFile(path) as archive:
        infos = archive.infolist()
        names = [i.filename for i in infos]
        if len(names) != len(set(names)):
            problems.append('Duplicate ZIP entries')
        for info in infos:
            key = PurePosixPath(info.filename)
            if key.is_absolute() or '..' in key.parts or '\\' in info.filename or ':' in info.filename:
                problems.append('Unsafe ZIP entry name')
            if stat.S_ISLNK(info.external_attr >> 16):
                problems.append('Symlink ZIP entry')
            if info.file_size > MAX_BUNDLE:
                problems.append('Oversized ZIP member')
        if sum(i.file_size for i in infos) > 256 * 1024 * 1024:
            problems.append('Oversized expanded JAR')
        if 'fabric.mod.json' not in names:
            problems.append('fabric.mod.json missing')
        elif not problems:
            mod = json.loads(archive.read('fabric.mod.json'))
            if not isinstance(mod, dict) or not isinstance(mod.get('jars', []), list):
                raise ValueError('Fabric metadata must be an object with a nested-JAR list')
            if mod.get('id') != 'kindred':
                problems.append('Unexpected Fabric mod ID')
            for entry in mod.get('jars', []):
                if not isinstance(entry, dict) or not isinstance(entry.get('file'), str) or entry['file'] not in names:
                    problems.append('Declared nested JAR missing')
    return {'problems': problems, 'scope': 'Archive metadata only; no Minecraft execution or runtime linkage proof.'}


def preflight(root: Path) -> dict:
    required = ['AGENTS.md', 'gradlew', 'gradle/wrapper/gradle-wrapper.jar', 'docs/feature-spec.md', 'docs/validation.md', 'release-manifest.json']
    return {'missing': [name for name in required if not (root / name).is_file()],
            'live_edit_markers': [str(p.relative_to(root)) for p in sorted((root / 'docs').rglob('*.md')) if read_bytes(p).decode().startswith('<!-- LIVE EDIT:')],
            'manifest': manifest(root), 'scope': 'Read-only static preflight; commands/tests are never executed.'}


def main(argv=None) -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--root', type=Path, default=Path(__file__).resolve().parents[2])
    sub = parser.add_subparsers(dest='command', required=True)
    for command in ('summary', 'repeat'):
        p = sub.add_parser(command); p.add_argument('reports', type=Path, nargs='+')
    p = sub.add_parser('compare'); p.add_argument('before', type=Path); p.add_argument('after', type=Path)
    p = sub.add_parser('bundle'); p.add_argument('output', type=Path); p.add_argument('inputs', nargs='+')
    p = sub.add_parser('links'); p.add_argument('inputs', nargs='+')
    for command in ('tracker', 'manifest', 'preflight', 'entrypoints'):
        sub.add_parser(command)
    p = sub.add_parser('jar'); p.add_argument('file', type=Path)
    p = sub.add_parser('shard'); p.add_argument('index', type=int); p.add_argument('count', type=int); p.add_argument('output', type=Path)
    p = sub.add_parser('shards-check'); p.add_argument('count', type=int); p.add_argument('shard_dir', type=Path)
    p = sub.add_parser('shard-times'); p.add_argument('runs', type=Path, nargs='+')
    p = sub.add_parser('reach'); p.add_argument('runs', type=Path, nargs='+'); p.add_argument('--replace', action='store_true')
    p.add_argument('--reason', action='append', metavar='TEST:WHY'); p.add_argument('--raise', dest='raise_', action='append', metavar='TEST:WHY')
    sub.add_parser('reach-check')
    p = sub.add_parser('latest-attempts'); p.add_argument('downloads', type=Path); p.add_argument('prefix'); p.add_argument('run_id'); p.add_argument('dest', type=Path); p.add_argument('--by-shard', action='store_true')
    args = parser.parse_args(argv); root = args.root.resolve()
    try:
        if args.command == 'summary': result = reports(args.reports)
        elif args.command == 'compare': result = regression(reports([args.before]), reports([args.after]))
        elif args.command == 'repeat': result = repeated([reports([p]) for p in args.reports])
        elif args.command == 'bundle': result = bundle(root, args.inputs, args.output)
        elif args.command == 'links': result = links(root, args.inputs)
        elif args.command == 'tracker': result = tracker(root)
        elif args.command == 'manifest': result = manifest(root)
        elif args.command == 'entrypoints': result = entrypoints(root)
        elif args.command == 'jar': result = jar(args.file)
        elif args.command == 'shard': result = shard(root, args.index, args.count, args.output)
        elif args.command == 'shards-check': result = shards_check(root, args.count, args.shard_dir)
        elif args.command == 'shard-times': result = shard_times(root, *args.runs)
        elif args.command == 'reach': result = fixture_reach(root, args.runs, replace=args.replace, reasons_for=args.reason, raise_for=args.raise_)
        elif args.command == 'reach-check': result = reach_check(root)
        elif args.command == 'latest-attempts': result = latest_attempts(args.downloads, args.prefix, args.run_id, args.dest, args.by_shard)
        else: result = preflight(root)
        print(json.dumps(result, indent=2, sort_keys=True))
        failed = any(result.get(key) for key in ('problems', 'regressed', 'missing', 'newly_skipped', 'flaky', 'incomplete', 'always_failed', 'duplicate_ids', 'missing_dated_evidence', 'live_edit_markers', 'out_of_order'))
        if args.command == 'summary': failed |= bool(result['totals']['failure'] + result['totals']['error'])
        if args.command == 'preflight': failed |= bool(result['manifest']['problems'])
        return 1 if failed else 0
    except (ValueError, OSError, ET.ParseError, zipfile.BadZipFile) as error:
        print(f'Check failed: {error}', file=sys.stderr)
        return 2


if __name__ == '__main__':
    sys.exit(main())
