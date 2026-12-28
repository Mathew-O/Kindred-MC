import contextlib
import importlib.util
import io
import json
from pathlib import Path
import tempfile
import unittest
import zipfile

spec = importlib.util.spec_from_file_location('support', Path(__file__).with_name('support.py'))
support = importlib.util.module_from_spec(spec)
spec.loader.exec_module(support)


class SupportToolsTest(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.root = Path(self.temp.name)

    def put(self, name, content):
        p = self.root / name
        p.parent.mkdir(parents=True, exist_ok=True)
        p.write_text(content)
        return p

    def report(self, name='run.xml', cases='<testcase classname="C" name="a" time="0.25"/>'):
        return self.put(name, '<testsuite>' + cases + '</testsuite>')

    def test_01_counts_nested_suites_once(self):
        p = self.put('run.xml', '<testsuites tests="2"><testsuite tests="2"><testcase name="a"/><testcase name="b"><failure/></testcase></testsuite></testsuites>')
        totals = support.reports([p])['totals']
        self.assertEqual((2, 1, 1), (totals['tests'], totals['passed'], totals['failure']))

    def test_02_distinguishes_error_skip_and_failure(self):
        p = self.report(cases='<testcase name="a"><skipped/></testcase><testcase name="b"><error/></testcase><testcase name="c"><failure/></testcase>')
        self.assertEqual({'tests': 3, 'passed': 0, 'failure': 1, 'error': 1, 'skipped': 1, 'seconds': 0}, support.reports([p])['totals'])

    def test_03_rejects_empty_directory(self):
        with self.assertRaises(ValueError): support.reports([self.root])

    def test_04_rejects_empty_report(self):
        with self.assertRaises(ValueError): support.reports([self.report(cases='')])

    def test_05_rejects_malformed_xml(self):
        with self.assertRaises(support.ET.ParseError): support.reports([self.put('bad.xml', '<testsuite>')])

    def test_06_rejects_duplicate_test_identities(self):
        p = self.report(cases='<testcase name="a"/><testcase name="a"/>')
        with self.assertRaises(ValueError): support.reports([p])

    def test_07_rejects_entity_declarations(self):
        p = self.put('entity.xml', '<!DOCTYPE x [<!ENTITY y "x">]><testsuite><testcase name="a"/></testsuite>')
        with self.assertRaises(ValueError): support.reports([p])

    def test_08_rejects_nonfinite_or_negative_duration(self):
        for value in ('NaN', 'Infinity', '-1'):
            with self.subTest(value=value), self.assertRaises(ValueError):
                support.reports([self.report(cases=f'<testcase name="a" time="{value}"/>')])

    def test_09_audits_declared_test_count(self):
        p = self.put('count.xml', '<testsuite tests="2"><testcase name="a"/></testsuite>')
        with self.assertRaises(ValueError): support.reports([p])
        p = self.put('count.xml', '<testsuite tests="1" failures="0"><testcase name="a"><failure/></testcase></testsuite>')
        with self.assertRaises(ValueError): support.reports([p])
        p = self.put('count.xml', '<testsuites><testsuite errors="1"/><testsuite><testcase name="a"/></testsuite></testsuites>')
        with self.assertRaises(ValueError): support.reports([p])

    def test_10_regression_reports_missing_added_fixed_and_skipped(self):
        a = {'cases': {'C::a': {'status': 'passed'}, 'C::b': {'status': 'failure'}, 'C::c': {'status': 'passed'}, 'C::d': {'status': 'passed'}}}
        b = {'cases': {'C::a': {'status': 'error'}, 'C::b': {'status': 'passed'}, 'C::d': {'status': 'skipped'}, 'C::e': {'status': 'passed'}}}
        r = support.regression(a, b)
        self.assertEqual(['C::a'], r['regressed']); self.assertEqual(['C::b'], r['fixed'])
        self.assertEqual(['C::c'], r['missing']); self.assertEqual(['C::d'], r['newly_skipped']); self.assertEqual(['C::e'], r['added'])

    def test_11_repeated_runs_distinguish_flakes_and_missing(self):
        runs = [{'cases': {'a': {'status': 'passed'}, 'b': {'status': 'failure'}}}, {'cases': {'a': {'status': 'failure'}, 'c': {'status': 'passed'}}}]
        r = support.repeated(runs)
        self.assertEqual(['a'], list(r['flaky'])); self.assertEqual(['b', 'c'], list(r['incomplete']))

    def test_12_repeated_requires_two_runs(self):
        with self.assertRaises(ValueError): support.repeated([{'cases': {}}])

    def test_13_bundle_is_deterministic_and_hashes_members(self):
        self.put('evidence/a.md', '# Evidence\n')
        a, b = self.root / 'a.zip', self.root / 'b.zip'
        support.bundle(self.root, ['evidence/a.md'], a); support.bundle(self.root, ['evidence/a.md'], b)
        self.assertEqual(a.read_bytes(), b.read_bytes())
        with zipfile.ZipFile(a) as z:
            self.assertEqual(json.loads(z.read('SHA256SUMS.json'))['evidence/a.md'], support.hashlib.sha256(z.read('evidence/a.md')).hexdigest())

    def test_14_bundle_rejects_traversal(self):
        with self.assertRaises(ValueError): support.bundle(self.root, ['../outside.md'], self.root / 'out.zip')

    def test_15_bundle_rejects_absolute_paths(self):
        with self.assertRaises(ValueError): support.bundle(self.root, ['/tmp/data.md'], self.root / 'out.zip')

    def test_16_bundle_rejects_backslashes_and_drive_names(self):
        for name in ('..\\data.md', 'C:/data.md'):
            with self.subTest(name=name), self.assertRaises(ValueError): support.bundle(self.root, [name], self.root / 'out.zip')

    def test_17_bundle_rejects_real_symlink_file(self):
        actual = self.put('actual.md', 'evidence')
        (self.root / 'link.md').symlink_to(actual)
        with self.assertRaises(ValueError): support.bundle(self.root, ['link.md'], self.root / 'out.zip')

    def test_18_bundle_rejects_real_symlink_directory(self):
        self.put('actual/a.md', 'evidence'); (self.root / 'linked').symlink_to(self.root / 'actual', target_is_directory=True)
        with self.assertRaises(ValueError): support.bundle(self.root, ['linked/a.md'], self.root / 'out.zip')

    def test_19_bundle_rejects_secret_names_and_database_types(self):
        for name in ('.env', 'secret.json', 'state.sqlite', 'events.log', 'auth/token.txt'):
            self.put(name, 'x')
            with self.subTest(name=name), self.assertRaises(ValueError): support.bundle(self.root, [name], self.root / 'out.zip')

    def test_20_bundle_rejects_credentials_in_text(self):
        self.put('notes.md', 'api_key=sk-' + 'a' * 24)
        with self.assertRaises(ValueError): support.bundle(self.root, ['notes.md'], self.root / 'out.zip')

    def test_21_bundle_strips_xml_logs_properties_and_failure_details(self):
        self.put('test.xml', '<testsuite><properties><property name="password" value="private"/></properties><testcase name="a"><failure message="private">private</failure></testcase><system-out>private</system-out></testsuite>')
        out = self.root / 'out.zip'; support.bundle(self.root, ['test.xml'], out)
        with zipfile.ZipFile(out) as z:
            data = z.read('test.xml'); self.assertNotIn(b'private', data); self.assertIn(b'<failure', data)

    def test_22_bundle_rejects_duplicate_and_reserved_names(self):
        self.put('a.md', 'x'); self.put('SHA256SUMS.json', '{}')
        for names in (['a.md', 'a.md'], ['SHA256SUMS.json']):
            with self.subTest(names=names), self.assertRaises(ValueError): support.bundle(self.root, names, self.root / 'out.zip')

    def test_23_bundle_refuses_empty_selection(self):
        with self.assertRaises(ValueError): support.bundle(self.root, [], self.root / 'out.zip')

    def test_24_read_enforces_size_limit(self):
        p = self.put('big.md', 'x' * 11)
        with self.assertRaises(ValueError): support.read_bytes(p, 10)

    def test_25_markdown_checks_relative_target_and_anchor(self):
        self.put('docs/a.md', '[ok](../target.md#hello-world)\n[missing](gone.md)\n[remote](https://example.invalid)')
        self.put('target.md', '# Hello World\n')
        r = support.links(self.root, ['docs/a.md']); self.assertEqual(2, r['checked']); self.assertEqual(1, len(r['problems']))

    def test_26_markdown_reports_missing_anchor_and_ignores_code_fences(self):
        self.put('a.md', '# Present\n[bad](#absent)\n```md\n[example](no.md)\n```')
        r = support.links(self.root, ['a.md']); self.assertEqual(1, r['checked']); self.assertEqual(1, len(r['problems']))

    def test_27_duplicate_heading_anchors_are_numbered(self):
        self.assertEqual({'same', 'same-1', 'same-2'}, support.anchors('# Same\n## Same\n### Same\n'))

    def test_28_tracker_requires_date_and_evidence_for_completed_ids(self):
        self.put('docs/feature-spec.md', '- [x] F-01 — Complete without evidence\n- [x] F-02 — Complete 2026-10-24 [evidence](a.md)\n- [ ] F-02 — Duplicate\n')
        r = support.tracker(self.root); self.assertEqual(['F-01'], r['missing_dated_evidence']); self.assertEqual(['F-02'], r['duplicate_ids'])

    def test_28b_tracker_rows_and_items_keep_their_id_order(self):
        self.put('docs/feature-spec.md', '| ID | x |\n| --- | --- |\n| F-22c4 | a |\n| F-22c40 | b |\n| F-22c5 | c |\n\n'
                 '- [ ] F-25 — Parent\n  - [ ] F-25b — Child\n  - [ ] F-25a — Child before its sibling\n- [ ] F-26 — Next\n')
        r = support.tracker(self.root)
        self.assertEqual(['5: F-22c40 > F-22c5', '9: F-25b > F-25a'], r['out_of_order'])
        self.put('docs/feature-spec.md', '| F-22c4 | a |\n| F-22c5 | b |\n| F-22c40 | c |\n- [ ] F-25 — P\n  - [ ] F-25a — C\n  - [ ] F-25b — C\n- [ ] F-26 — N\n')
        r = support.tracker(self.root)
        self.assertEqual([], r['out_of_order'])

    def manifest_fixture(self):
        self.put('release-manifest.json', json.dumps({'minecraft': '1.21.1', 'fabricLoader': '0.19.5', 'fabricApi': '0.116.17+1.21.1', 'version': '0.1.0', 'gradle': '8.14.3', 'javaMajor': 21, 'liveAcceptanceGatesPassed': []}))
        self.put('gradle.properties', 'minecraft_version=1.21.1\nloader_version=0.19.5\nfabric_version=0.116.17+1.21.1\nmod_version=0.1.0\n')
        self.put('gradle/wrapper/gradle-wrapper.properties', 'distributionUrl=https://example.invalid/gradle-8.14.3-bin.zip\ndistributionSha256Sum=' + 'a' * 64 + '\n')

    def gametest_fixture(self, listed):
        self.put(support.GAMETEST_MOD, json.dumps({'entrypoints': {'fabric-gametest': listed}}))
        self.put(support.GAMETEST_SOURCES + '/dev/kindred/fabric/AGameTests.java', 'package dev.kindred.fabric;\nclass AGameTests { @GameTest public void a() {} }\n')
        self.put(support.GAMETEST_SOURCES + '/dev/kindred/fabric/Helper.java', 'package dev.kindred.fabric;\nclass Helper {}\n')
        self.put(support.GAMETEST_SOURCES + '/dev/kindred/fabric/NativeDuelBenchmarkGameTests.java', 'package dev.kindred.fabric;\nclass NativeDuelBenchmarkGameTests { @GameTest public void d() {} }\n')

    def test_28c_every_gametest_class_is_registered_and_nothing_registered_is_missing(self):
        self.gametest_fixture(['dev.kindred.fabric.AGameTests']); self.assertEqual([], support.entrypoints(self.root)['problems'])
        # A narrowed list, left from a local run: the class not registered fails it.
        self.gametest_fixture(['dev.kindred.fabric.ZzRepro'])
        problems = support.entrypoints(self.root)['problems']
        self.assertIn('dev.kindred.fabric.AGameTests has GameTests but is not registered', problems)
        self.assertIn('dev.kindred.fabric.ZzRepro is registered but has no GameTest source', problems)
        self.gametest_fixture(['dev.kindred.fabric.AGameTests', 'dev.kindred.fabric.AGameTests', 'dev.kindred.fabric.NativeDuelBenchmarkGameTests'])
        problems = support.entrypoints(self.root)['problems']
        self.assertIn('dev.kindred.fabric.AGameTests is registered twice', problems)
        self.assertIn('dev.kindred.fabric.NativeDuelBenchmarkGameTests runs apart from the suite but is registered', problems)
        with contextlib.redirect_stdout(io.StringIO()):
            self.assertEqual(1, support.main(['--root', str(self.root), 'entrypoints']))

    def test_28d_no_gametest_source_waits_out_real_time_on_the_server_thread(self):
        # F-22c101: a fixture's real-time park stalled every test running beside it (6.2 s ticks on CI).
        self.gametest_fixture(['dev.kindred.fabric.AGameTests'])
        self.put(support.GAMETEST_SOURCES + '/dev/kindred/fabric/Waits.java',
                 'package dev.kindred.fabric;\nclass Waits {\n  // LockSupport.parkNanos(1) in a comment\n  void w() { java.util.concurrent.locks.LockSupport.parkNanos(5); }\n'
                 '  void s() throws Exception { Thread.sleep(3100); }\n}\n')
        problems = support.entrypoints(self.root)['problems']
        self.assertEqual(2, len([p for p in problems if 'sleeps or parks a thread' in p]), problems)
        self.assertTrue(any('Waits.java:4' in p for p in problems) and any('Waits.java:5' in p for p in problems), problems)
        # A tick's own pace, at most a live tick, is allowed where it is named.
        (self.root / support.GAMETEST_SOURCES / 'dev/kindred/fabric/Waits.java').unlink()
        self.put(support.GAMETEST_SOURCES + '/dev/kindred/fabric/GameTestPacing.java',
                 'package dev.kindred.fabric;\nclass GameTestPacing { void t() { java.util.concurrent.locks.LockSupport.parkNanos(5); } }\n')
        self.assertEqual([], support.entrypoints(self.root)['problems'])

    def test_28e_gametest_shards_cover_every_class_once_and_the_check_catches_a_lost_one(self):
        # F-22c69: the native suite split across CI jobs; each class runs in exactly one shard.
        names = [f'dev.kindred.fabric.C{i}GameTests' for i in range(7)]
        self.put(support.GAMETEST_MOD, json.dumps({'entrypoints': {'main': ['x'], 'fabric-gametest': names}}))
        self.put(support.GAMETEST_TIMES, json.dumps({names[0]: 50, names[1]: 30, names[2]: 20, names[3]: 5}))
        plan = support.shard_plan(self.root, 3)
        self.assertEqual(sorted(names), sorted(n for s in plan for n in s))
        self.assertEqual(plan, support.shard_plan(self.root, 3))
        self.assertEqual(names[0], plan[0][0])
        out = self.root / 'shards'
        mod = (self.root / support.GAMETEST_MOD).read_text()
        for index in (1, 2, 3):
            self.put(support.GAMETEST_MOD, mod)
            self.assertEqual(3, support.shard(self.root, index, 3, out / str(index) / 'classes.json')['untimed_in_all'])
            narrowed = json.loads((self.root / support.GAMETEST_MOD).read_text())
            self.assertEqual(plan[index - 1], narrowed['entrypoints']['fabric-gametest'])
            self.assertEqual(['x'], narrowed['entrypoints']['main'])
            cases = ''.join(f'<testcase classname="m:e" name="{n.rsplit(".", 1)[1].lower()}.t"/>' for n in plan[index - 1])
            self.put(f'shards/{index}/gametest-results.xml', '<testsuite>' + cases + '</testsuite>')
        self.put(support.GAMETEST_MOD, mod)
        self.assertEqual([], support.shards_check(self.root, 3, out)['problems'])
        # A shard whose results lack one of its classes, or that never reported, fails the check.
        lost = plan[2][0].rsplit('.', 1)[1].lower()
        report = out / '3' / 'gametest-results.xml'
        report.write_text(report.read_text().replace(f'name="{lost}.t"', 'name="other.t"'))
        problems = support.shards_check(self.root, 3, out)['problems']
        self.assertTrue(any('ran no test of' in p for p in problems) and any('not one of its classes' in p for p in problems), problems)
        report.unlink()
        self.assertIn('Shard 3 left no gametest-results.xml', support.shards_check(self.root, 3, out)['problems'])
        (out / '2' / 'classes.json').unlink()
        problems = support.shards_check(self.root, 3, out)['problems']
        self.assertIn('Shard 2 left no class list', problems)
        self.assertTrue(any(p.endswith('ran in no shard') for p in problems), problems)
        with self.assertRaises(ValueError):
            support.shard(self.root, 4, 3, out / 'x.json')

    def test_28f_shard_times_take_each_class_from_the_median_of_whole_runs(self):
        # F-22c69b: three runs, each a folder of its shards' results; a slow machine in one of them moves no class, and a
        # class only one run has is timed all the same. One report alone still does.
        names = [f'dev.kindred.fabric.C{i}GameTests' for i in range(3)]
        self.put(support.GAMETEST_MOD, json.dumps({'entrypoints': {'fabric-gametest': names}}))
        self.put(support.GAMETEST_TIMES, '{}')
        case = '<testcase classname="m:e" name="c{}gametests.t{}" time="{}"/>'
        for run, (first, second) in {'a': (10, 7), 'b': (40, 28), 'c': (12, 6)}.items():
            self.put(f'{run}/shard-1/gametest-results.xml', '<testsuite>' + case.format(0, 1, first) + case.format(0, 2, 1) + '</testsuite>')
            self.put(f'{run}/shard-2/gametest-results.xml', '<testsuite>' + case.format(1, 1, second) + (case.format(2, 1, 3) if run == 'c' else '') + '</testsuite>')
        support.shard_times(self.root, *(self.root / run for run in 'abc'))
        self.assertEqual({names[0]: 13.0, names[1]: 7.0, names[2]: 3.0}, json.loads((self.root / support.GAMETEST_TIMES).read_text()))
        support.shard_times(self.root, self.root / 'b/shard-1/gametest-results.xml')
        self.assertEqual({names[0]: 41.0}, json.loads((self.root / support.GAMETEST_TIMES).read_text()))
        (self.root / 'empty').mkdir()
        with self.assertRaises(ValueError):
            support.shard_times(self.root, self.root / 'empty')

    def test_29_manifest_matches_pinned_properties_and_checksum(self):
        self.manifest_fixture(); self.assertEqual([], support.manifest(self.root)['problems'])

    def test_30_manifest_reports_drift_without_changing_files(self):
        self.manifest_fixture(); p = self.root / 'gradle.properties'; p.write_text(p.read_text().replace('1.21.1', '1.22'))
        before = p.read_bytes(); self.assertTrue(support.manifest(self.root)['problems']); self.assertEqual(before, p.read_bytes())

    def test_31_jar_checks_nested_entries(self):
        p = self.root / 'test.jar'
        with zipfile.ZipFile(p, 'w') as z: z.writestr('fabric.mod.json', json.dumps({'id': 'kindred', 'jars': [{'file': 'META-INF/jars/missing.jar'}]}))
        self.assertIn('Declared nested JAR missing', support.jar(p)['problems'])

    def test_32_jar_rejects_traversal_and_symlinks(self):
        p = self.root / 'test.jar'
        with zipfile.ZipFile(p, 'w') as z:
            z.writestr('../escape', 'x'); info = zipfile.ZipInfo('link'); info.external_attr = (0o120777 << 16); z.writestr(info, '/private')
        r = support.jar(p); self.assertIn('Unsafe ZIP entry name', r['problems']); self.assertIn('Symlink ZIP entry', r['problems'])

    def test_33_preflight_is_static_and_reports_missing_wrapper(self):
        self.manifest_fixture(); self.put('docs/validation.md', 'evidence')
        self.put('docs/feature-spec.md', '<!-- LIVE EDIT: active -->\n')
        r = support.preflight(self.root); self.assertIn('gradlew', r['missing']); self.assertEqual(['docs/feature-spec.md'], r['live_edit_markers'])

    def test_34_cli_exit_codes_signal_test_failure_and_bad_input(self):
        p = self.report(cases='<testcase name="a"><failure/></testcase>')
        with contextlib.redirect_stdout(io.StringIO()), contextlib.redirect_stderr(io.StringIO()):
            self.assertEqual(1, support.main(['summary', str(p)])); self.assertEqual(2, support.main(['summary', str(self.root / 'missing.xml')]))


    def test_35_latest_attempts_reads_each_shard_from_its_latest_attempt(self):
        # F-22c140: after a re-run of failed jobs, shard 3 failed in attempt 1 and passed in attempt 2; shards 1 and 2
        # passed in attempt 1 only; shard 4 left nothing in any attempt; another run's artifact is not read.
        downloads, dest = self.root / 'downloads', self.root / 'shards'
        def artifact(name, text):
            folder = downloads / name; folder.mkdir(parents=True); (folder / 'gametest-results.xml').write_text(text)
        artifact('gametest-shard-1-77-1', 'one, attempt 1')
        artifact('gametest-shard-2-77-1', 'two, attempt 1')
        artifact('gametest-shard-3-77-1', 'three, attempt 1, failed')
        artifact('gametest-shard-3-77-2', 'three, attempt 2, passed')
        artifact('gametest-shard-5-78-2', 'another run')
        result = support.latest_attempts(downloads, 'gametest-shard', '77', dest, True)
        self.assertEqual({'1': 1, '2': 1, '3': 2}, result['chosen_attempts'])
        self.assertEqual('three, attempt 2, passed', (dest / '3' / 'gametest-results.xml').read_text())
        self.assertEqual('one, attempt 1', (dest / '1' / 'gametest-results.xml').read_text())
        self.assertFalse((dest / '4').exists()); self.assertFalse((dest / '5').exists())
        self.assertEqual(['gametest-shard-5-78-2'], result['not_matched'])

    def test_36_latest_attempts_keeps_a_failing_latest_attempt_and_takes_an_unsharded_artifact(self):
        # A shard that failed again in its re-run is read from the re-run (still failing); the JUnit reports, kept by a
        # job that was not re-run, come from attempt 1 into the destination itself.
        downloads = self.root / 'downloads'
        for name, text in (('gametest-shard-2-9-1', 'failed'), ('gametest-shard-2-9-3', 'failed again'),
                           ('junit-reports-9-1', 'junit')):
            folder = downloads / name / 'ci-steps'; folder.mkdir(parents=True); (folder / 'junit.json').write_text(text)
        shards = support.latest_attempts(downloads, 'gametest-shard', '9', self.root / 'shards', True)
        self.assertEqual({'2': 3}, shards['chosen_attempts'])
        self.assertEqual('failed again', (self.root / 'shards' / '2' / 'ci-steps' / 'junit.json').read_text())
        junit = support.latest_attempts(downloads, 'junit-reports', '9', self.root / 'top', False)
        self.assertEqual({'junit-reports': 1}, junit['chosen_attempts'])
        self.assertEqual('junit', (self.root / 'top' / 'ci-steps' / 'junit.json').read_text())
        self.assertEqual(0, support.main(['latest-attempts', str(downloads), 'junit-reports', '9', str(self.root / 'cli')]))
        self.assertEqual({}, support.latest_attempts(self.root / 'none', 'junit-reports', '9', self.root / 'x', False)['chosen_attempts'])
    def test_37_reach_is_the_most_each_way_over_the_runs_and_more_where_it_varied(self):
        line = 'x [Server thread/INFO] (Kindred) Fixture placement: {t}: plot 100, -59, 200 to 179, -28, 279; kept {k}\n'
        one = self.put('run1.log', line.format(t='a.steady', k='90, -60, 195 to 120, -50, 210')
                       + line.format(t='a.varies', k='70, -60, 200 to 150, -50, 290')
                       + line.format(t='a.inside', k='100, -59, 200 to 179, -50, 279')
                       + line.format(t='a.far', k='100, -59, 200 to 110, -50, 210; 9000000, -60, 200 to 9000010, -50, 210')
                       + line.format(t='a.none', k='none'))
        two = self.put('run2.log', line.format(t='a.steady', k='90, -60, 195 to 120, -50, 210')
                       + line.format(t='a.varies', k='80, -60, 200 to 160, -50, 290'))
        result = support.fixture_reach(self.root, [one, two], replace=True)
        table = json.loads((self.root / support.FIXTURE_REACH).read_text())
        self.assertEqual(table['reach']['a.steady'], [10, 0, 5, 0])
        self.assertEqual(table['varies']['a.varies'], {'least': [20, 0, 0, 11], 'most': [30, 0, 0, 11]})
        self.assertEqual(table['reach']['a.varies'], [30 + support.REACH_VARIES, support.REACH_VARIES, support.REACH_VARIES, 11 + support.REACH_VARIES])
        self.assertNotIn('a.inside', table['reach'])
        self.assertNotIn('a.far', table['reach'])
        self.assertEqual(table['detached'], ['a.far'])
        self.assertEqual((result['reaching'], result['varies']), (2, 1))
        table['reasons'] = {'a.steady': 'why it reaches', 'a.none': 'gone'}
        (self.root / support.FIXTURE_REACH).write_text(json.dumps(table))
        support.fixture_reach(self.root, [one, two], replace=True)
        self.assertEqual(json.loads((self.root / support.FIXTURE_REACH).read_text())['reasons'], {'a.steady': 'why it reaches'},
                         'a reason kept for a test still in the table, dropped for one that is not')
        # By default a run is merged in and nothing recorded changes by itself.
        base = {'reach': {'a.other': [9, 9, 9, 9], 'a.steady': [12, 0, 1, 0]}, 'reasons': {'a.other': 'kept'}}
        (self.root / support.FIXTURE_REACH).write_text(json.dumps(base))
        refused = support.fixture_reach(self.root, [one])
        self.assertEqual(json.loads((self.root / support.FIXTURE_REACH).read_text()), base, 'with problems the table is left as it is')
        self.assertTrue(any('a.steady' in p and 'past its recorded' in p for p in refused['problems']), refused['problems'])
        self.assertTrue(any('a.varies' in p and 'no entry' in p for p in refused['problems']), refused['problems'])
        with contextlib.redirect_stdout(io.StringIO()):
            self.assertEqual(support.main(['--root', str(self.root), 'reach', str(one)]), 1, 'an exceeded entry fails the command')
        # Named: the new test added with its reason, the exceeded entry raised with its reason; nothing else changes.
        merged = support.fixture_reach(self.root, [one], reasons_for=['a.varies:kept past its plot on purpose'],
                                       raise_for=['a.steady:its pen grew by four'])
        after = json.loads((self.root / support.FIXTURE_REACH).read_text())
        self.assertEqual(merged['problems'], [])
        self.assertEqual(after['reach']['a.other'], [9, 9, 9, 9], 'an entry the run does not show is kept')
        self.assertEqual(after['reach']['a.steady'], [12, 0, 5, 0], 'raised where the run shows more, never lowered')
        self.assertEqual(after['reach']['a.varies'], [30, 0, 0, 11])
        self.assertEqual(after['reasons'], {'a.other': 'kept', 'a.steady': 'its pen grew by four', 'a.varies': 'kept past its plot on purpose'})
        self.assertEqual((merged['added'], merged['raised']), (['a.varies'], ['a.steady']))
        with self.assertRaises(ValueError):
            support.fixture_reach(self.root, [one], raise_for=['a.steady'])
        with self.assertRaises(ValueError):
            support.fixture_reach(self.root, [self.put('empty.log', 'nothing here\n')])

    def test_38_reach_check_names_only_gametests_that_exist(self):
        self.put(support.GAMETEST_SOURCES + '/dev/kindred/fabric/AGameTests.java',
                 'package dev.kindred.fabric;\nclass AGameTests {\n    @GameTest(templateName = "x")\n    public void keepsWest(TestContext c) {}\n}\n')
        self.put(support.FIXTURE_REACH, json.dumps({'reach': {'agametests.keepswest': [3, 0, 0, 0]}, 'detached': []}))
        self.assertEqual(support.reach_check(self.root)['problems'], [])
        self.put(support.FIXTURE_REACH, json.dumps({'reach': {'agametests.keepswest': [3, 0, 0], 'agametests.gone': [1, 0, 0, 0]},
                                                    'detached': ['agametests.alsogone']}))
        problems = support.reach_check(self.root)['problems']
        self.assertEqual(len(problems), 3, problems)


    def test_39_reach_check_keeps_a_detached_test_alone_in_its_batch(self):
        self.put(support.GAMETEST_SOURCES + '/dev/kindred/fabric/FarGameTests.java',
                 'package dev.kindred.fabric;\nclass FarGameTests {\n    @GameTest(templateName = "x", batchId = "far")\n    public void atSpawn(TestContext c) {}\n'
                 '    @GameTest(templateName = "x", batchId = "near")\n    public void beside(TestContext c) {}\n}\n')
        self.put(support.FIXTURE_REACH, json.dumps({'reach': {}, 'detached': ['fargametests.atspawn']}))
        self.assertEqual(support.reach_check(self.root)['problems'], [])
        self.put(support.GAMETEST_SOURCES + '/dev/kindred/fabric/FarGameTests.java',
                 'package dev.kindred.fabric;\nclass FarGameTests {\n    @GameTest(templateName = "x", batchId = "far")\n    public void atSpawn(TestContext c) {}\n'
                 '    @GameTest(templateName = "x", batchId = "far")\n    public void beside(TestContext c) {}\n}\n')
        problems = support.reach_check(self.root)['problems']
        self.assertEqual(len(problems), 1, problems)
        self.assertIn('shares batch far', problems[0])

    def test_40_nether_spans_are_measured_round_the_plots_floored_image_and_merged_only_with_a_reason(self):
        line = 'x [Server thread/INFO] (Kindred) Fixture placement: {t}: plot -100, -59, 200 to -21, -28, 279; kept none\n'
        away = 'x [Server thread/INFO] (Kindred) Fixture placement elsewhere: {t}: {d}: plot -100, -59, 200 to -21, -28, 279; kept {k}\n'
        # The plot's image: x -13 to -3 (floored: -100 // 8 is -13, -21 // 8 is -3), z 25 to 34.
        one = self.put('run1.log', line.format(t='a.hall') + away.format(t='a.hall', d='minecraft:the_nether', k='-20, 100, 25 to -1, 108, 36')
                       + line.format(t='a.end') + away.format(t='a.end', d='minecraft:the_end', k='0, 60, 0 to 5, 65, 5')
                       + line.format(t='a.farnether') + away.format(t='a.farnether', d='minecraft:the_nether', k='5000, 60, 25 to 5005, 65, 30'))
        spans, sides, far = support.elsewhere_placements(one)
        self.assertEqual(spans, {'a.hall': [9, 2]})
        self.assertEqual(sides, {'a.hall': [7, 2, 0, 2]})
        self.assertEqual(far, {'a.end', 'a.farnether'})
        support.fixture_reach(self.root, [one], replace=True)
        table = json.loads((self.root / support.FIXTURE_REACH).read_text())
        self.assertEqual(table['nether'], {'a.hall': [9, 2]})
        self.assertEqual(table['detached'], ['a.end', 'a.farnether'])
        self.assertFalse(table['elsewhere_enforced'])
        # The hall slid west in a second run, its size the same: inside its span, so nothing to record.
        two = self.put('run2.log', line.format(t='a.hall') + away.format(t='a.hall', d='minecraft:the_nether', k='-22, 100, 25 to -3, 108, 36'))
        self.assertEqual(support.fixture_reach(self.root, [two])['problems'], [])
        # A box past its span on one side is refused unless raised with its reason; a new test only with its reason.
        three = self.put('run3.log', line.format(t='a.hall') + away.format(t='a.hall', d='minecraft:the_nether', k='-24, 100, 25 to -3, 108, 36')
                         + line.format(t='a.new') + away.format(t='a.new', d='minecraft:the_nether', k='-14, 100, 25 to -3, 108, 34'))
        refused = support.fixture_reach(self.root, [three])
        self.assertTrue(any('a.hall' in p and 'beyond its span' in p for p in refused['problems']), refused['problems'])
        self.assertTrue(any('a.new' in p and 'no entry' in p for p in refused['problems']), refused['problems'])
        self.assertEqual(json.loads((self.root / support.FIXTURE_REACH).read_text())['nether'], {'a.hall': [9, 2]})
        merged = support.fixture_reach(self.root, [three], reasons_for=['a.new:its pen'], raise_for=['a.hall:its hall grew west'])
        self.assertEqual(merged['problems'], [])
        after = json.loads((self.root / support.FIXTURE_REACH).read_text())
        self.assertEqual(after['nether'], {'a.hall': [11, 2], 'a.new': [1, 0]})
        self.assertEqual(after['reasons'], {'a.hall': 'its hall grew west', 'a.new': 'its pen'})
        # An unanchored hall (F-22c151b) is kept as listed through a merge, and only with a span.
        after['unanchored'] = ['a.hall', 'a.gone']
        (self.root / support.FIXTURE_REACH).write_text(json.dumps(after))
        support.fixture_reach(self.root, [two])
        self.assertEqual(json.loads((self.root / support.FIXTURE_REACH).read_text())['unanchored'], ['a.hall'])
        self.put(support.FIXTURE_REACH, json.dumps({'reach': {}, 'nether': {}, 'unanchored': ['a.hall']}))
        self.assertTrue(any('no Nether span' in p for p in support.reach_check(self.root)['problems']))

    def test_41_a_staged_crossings_span_has_room_for_the_portals_it_takes_away(self):
        self.put(support.GAMETEST_SOURCES + '/dev/kindred/fabric/HallGameTests.java',
                 'package dev.kindred.fabric;\nclass HallGameTests {\n    @GameTest(templateName = "x")\n    public void crosses(TestContext c) {\n'
                 '        NativeFortressWalkGameTests.portal(c, nether, p);\n    }\n}\n')
        table = {'reach': {}, 'nether': {'hallgametests.crosses': [49, 21]}}
        self.put(support.FIXTURE_REACH, json.dumps(table))
        problems = support.reach_check(self.root)['problems']
        self.assertEqual(len(problems), 1, problems)
        self.assertIn('at least 32', problems[0])
        self.put(support.FIXTURE_REACH, json.dumps({**table, 'unanchored': ['hallgametests.crosses']}))
        self.assertEqual(support.reach_check(self.root)['problems'], [])
        self.put(support.FIXTURE_REACH, json.dumps({'reach': {}, 'nether': {'hallgametests.crosses': [49, 32]}}))
        self.assertEqual(support.reach_check(self.root)['problems'], [])


if __name__ == '__main__':
    unittest.main()
