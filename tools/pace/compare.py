"""Run only in a temporary CI checkout. Compare native GameTest results and report time."""
from collections import Counter
import json
from pathlib import Path
import subprocess
import sys
import xml.etree.ElementTree as ET

ROOT = Path('companion-server-adapter')
MOD = ROOT / 'src/gametest/resources/fabric.mod.json'
PACE = ROOT / 'src/gametest/java/dev/kindred/fabric/GameTestPacing.java'
REPORT = ROOT / 'build/gametest-results.xml'
CLASSES = ('NativeFallGameTests', 'NativeEdgeFightGameTests', 'NativeStairGameTests',
           'NativeBranchMineGameTests', 'NativeCompoundGameTests')


def read_report(path):
    cases = list(ET.parse(path).iter('testcase'))
    names = Counter(case.attrib['name'] for case in cases)
    if not names or any(not any(n.lower().startswith(c.lower() + '.') for n in names) for c in CLASSES):
        raise ValueError('Missing native test classes')
    if any(any(case.find(tag) is not None for tag in ('failure', 'error', 'skipped')) for case in cases):
        raise ValueError('Failed or skipped case')
    return names, sum(float(c.attrib['time']) for c in cases)


def run():
    if sys.argv[1:] != ['--disposable-checkout'] or (ROOT / 'build/gametest').exists() or REPORT.exists():
        raise SystemExit('Requires --disposable-checkout in a fresh checkout')
    original = PACE.read_bytes()
    manifest = MOD.read_bytes()
    data = json.loads(manifest)
    target = ['dev.kindred.fabric.' + c for c in CLASSES]
    if not set(target).issubset(data['entrypoints']['fabric-gametest']):
        raise ValueError('Missing registrations')
    data['entrypoints']['fabric-gametest'] = target
    needle = b'MIN_TICK_NANOS = 5_000_000L;'
    if original.count(needle) != 1:
        raise ValueError('Review pacing implementation before running')
    out = Path('pace-results')
    out.mkdir()
    results = []
    try:
        MOD.write_text(json.dumps(data))
        for i, ms in enumerate((5, 2, 2, 5)):
            PACE.write_bytes(original.replace(needle, f'MIN_TICK_NANOS = {ms}_000_000L;'.encode()))
            label = f'{i}-{ms}ms'
            print('Starting', label, flush=True)
            proc = subprocess.run(['bash', './gradlew', '--no-daemon', ':companion-server-adapter:runGametest'])
            report = out / (label + '.xml')
            if REPORT.exists():
                REPORT.rename(report)
            proc.check_returncode()
            names, seconds = read_report(report)
            if results and names != results[0][0]:
                raise ValueError('Test inventory changed')
            results.append((names, seconds))
            print(label, names.total(), 'cases, summed test seconds', seconds, flush=True)
            # Each arm starts without the preceding world, logs or player records.
            (ROOT / 'build/gametest').rename(ROOT / 'build' / ('pace-' + label))
    finally:
        MOD.write_bytes(manifest)
        PACE.write_bytes(original)
    a, b, c, d = (s for _, s in results)
    print('Paired ratios for summed test seconds:', a / b, d / c)
    print('Screening only. Passing assertions do not establish gameplay equivalence.')


if __name__ == '__main__':
    run()
