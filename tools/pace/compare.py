"""Disposable CI checkout only. Two fresh worlds per runner, no retries."""
from collections import Counter
import json
import os
from pathlib import Path
import subprocess
import sys
import time
import xml.etree.ElementTree as ET

sys.path.insert(0, 'tools/support-batch-01')
import support

ROOT = Path('companion-server-adapter')
MOD = Path(support.GAMETEST_MOD)
PACE = ROOT / 'src/gametest/java/dev/kindred/fabric/GameTestPacing.java'
STORE = Path('companion-persistence/src/main/java/dev/kindred/persistence/SqliteCompanionStore.java')
REPORT = ROOT / 'build/gametest-results.xml'


def read_report(path):
    suite, = ET.parse(path).getroot().findall('testsuite')
    cases = list(suite.iter('testcase'))
    names = Counter(case.attrib['name'] for case in cases)
    if not names or max(names.values()) != 1 or any(len(c) for c in cases):
        raise ValueError('Missing, repeated, skipped or failed tests')
    return names, float(suite.attrib['time'])


def replace(source, old, new):
    if source.count(old) != 1:
        raise ValueError('Source changed, review experiment')
    return source.replace(old, new)


def run():
    if os.getenv('GITHUB_ACTIONS') != 'true' or (ROOT / 'build/gametest').exists() or REPORT.exists():
        raise SystemExit('Requires a fresh CI checkout')
    shard = int(sys.argv[1])
    assert 0 <= shard <= 6
    originals = {p: p.read_bytes() for p in (MOD, PACE, STORE)}
    out = Path('pace-results')
    out.mkdir()
    results = []
    try:
        if shard:
            support.shard(Path.cwd(), shard, 6, out / 'classes.json')
        else:
            data = json.loads(MOD.read_text())
            classes = ['dev.kindred.fabric.Native' + name + 'GameTests' for name in ('Fall', 'EdgeFight', 'Stair')]
            assert set(classes) <= set(data['entrypoints']['fabric-gametest'])
            data['entrypoints']['fabric-gametest'] = classes
            MOD.write_text(json.dumps(data))
            STORE.write_text(replace(STORE.read_text(), 'try { future.complete(work.run()); }',
                                     'try { Thread.sleep(25L); future.complete(work.run()); }'))
        source = replace(PACE.read_text(), '        ItemLeaves.register();',
                         '        ServerLifecycleEvents.SERVER_STOPPING.register(s -> System.out.println("PACE total ticks=" + s.getTicks()));\n        ItemLeaves.register();')
        for ms in ((2, 5) if shard % 2 else (5, 2)):
            PACE.write_text(replace(source, 'MIN_TICK_NANOS = 5_000_000L;', f'MIN_TICK_NANOS = {ms}_000_000L;'))
            label = f'{ms}ms'
            start = time.monotonic()
            with (out / (label + '.log')).open('wb') as log:
                proc = subprocess.run(['bash', './gradlew', '--no-daemon', ':companion-server-adapter:runGametest'],
                                      stdout=log, stderr=subprocess.STDOUT)
            seconds = time.monotonic() - start
            report = out / (label + '.xml')
            if REPORT.exists():
                REPORT.rename(report)
            print(label, 'Gradle elapsed', seconds, 'exit', proc.returncode, flush=True)
            results.append((report, proc.returncode))
            (ROOT / 'build/gametest').rename(ROOT / 'build' / ('pace-' + label))
    finally:
        for path, content in originals.items():
            path.write_bytes(content)
    if any(code for _, code in results):
        raise ValueError('Native run failed, see both logs')
    reports = {p.stem: read_report(p) for p, _ in results}
    if reports['5ms'][0] != reports['2ms'][0]:
        raise ValueError('Test inventory changed')
    for arm, (names, elapsed) in reports.items():
        print(arm, len(names), 'cases, suite elapsed seconds', elapsed)


if __name__ == '__main__':
    run()
