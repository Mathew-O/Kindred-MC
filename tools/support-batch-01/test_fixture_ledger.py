import io
import unittest
import zipfile

import fixture_ledger as fl


def xml(stamp, cases):
    body = ''.join(
        f'<testcase classname="c" name="{name}" time="1.5">'
        + (f'<failure message="{message}"/>' if message else '') + '</testcase>'
        for name, message in cases)
    return f'<testsuites><testsuite time="10" timestamp="{stamp}">{body}</testsuite></testsuites>'.encode()


def artifact(run, attempt, shards, **meta):
    return {'run': run, 'attempt': attempt, 'shards': {n: fl.parse_shard(x) for n, x in shards.items()},
            'sha': meta.get('sha', 'a' * 40), 'event': meta.get('event', 'push'), 'branch': meta.get('branch', 'main'),
            'created': '2027-01-01T00:00:00Z'}


class FixtureLedgerTest(unittest.TestCase):
    def test_a_report_is_read_with_its_failure_message(self):
        shard = fl.parse_shard(xml('t1', [('a.one', None), ('a.two', 'Seer: STAGING: opened at 5')]))
        self.assertEqual('t1', shard['timestamp'])
        self.assertEqual([None, 'Seer: STAGING: opened at 5'], [c['failure'] for c in shard['cases']])

    def test_only_shard_reports_are_read_from_an_artifact(self):
        data = io.BytesIO()
        with zipfile.ZipFile(data, 'w') as z:
            z.writestr('build/gametest-shards/2/gametest-results.xml', xml('t', [('a.one', None)]))
            z.writestr('companion-core/build/test-results/test/TEST-x.xml', b'<testsuite/>')
            z.writestr('build/gametest-shards/2/outside-plot.txt', 'x')
        self.assertEqual([2], list(fl.read_artifact(data.getvalue())))

    def test_a_shard_copied_into_a_rerun_is_counted_once(self):
        same = xml('t1', [('a.one', None)])
        arts = [artifact(7, 1, {1: same, 2: xml('t2', [('b.one', 'died')])}),
                artifact(7, 2, {1: same, 2: xml('t3', [('b.one', None)])})]
        runs = fl.executions(arts)
        self.assertEqual([(1, 1), (1, 2), (2, 2)], sorted((e['attempt'], e['shard']) for e in runs))

    def test_pass_and_fail_inside_one_run_is_proven_nondeterministic(self):
        arts = [artifact(7, 1, {1: xml('t1', [('b.one', 'died')])}),
                artifact(7, 2, {1: xml('t2', [('b.one', None)])}),
                artifact(8, 1, {1: xml('t3', [('b.two', 'died')])}, sha='b' * 40)]
        result = fl.ledger(fl.executions(arts), shards=1)
        self.assertEqual(['b.one'], result['provenNondeterministic'])
        rows = {r['fixture']: r for r in result['failing']}
        self.assertEqual((1, 2), (rows['b.one']['failures'], rows['b.one']['executions']))
        self.assertEqual([], rows['b.two']['provenNondeterministicInRuns'])

    def test_a_staging_miss_is_counted_apart_from_an_outcome(self):
        arts = [artifact(1, 1, {1: xml('t1', [('a', 'X: STAGING: never shut in'), ('b', 'NOT TESTED: no flame'), ('c', 'died at 40')])})]
        rows = {r['fixture']: r for r in fl.ledger(fl.executions(arts), shards=1)['failing']}
        self.assertEqual([1, 1, 0], [rows[n]['stagingFailures'] for n in 'abc'])

    def test_the_green_rate_counts_complete_first_attempts_only(self):
        arts = [artifact(1, 1, {1: xml('t1', [('a', None)]), 2: xml('t2', [('b', None)])}),
                artifact(2, 1, {1: xml('t3', [('a', 'died')]), 2: xml('t4', [('b', None)])}),
                artifact(2, 2, {1: xml('t5', [('a', None)]), 2: xml('t4', [('b', None)])}),
                artifact(3, 1, {1: xml('t6', [('a', None)])}, event='pull_request', branch='x')]  # a shard missing
        result = fl.ledger(fl.executions(arts), shards=2)
        self.assertEqual((2, 1), (result['completeFirstAttempts'], result['greenFirstAttempts']))
        self.assertEqual((2, 1), (result['mainPushFirstAttempts'], result['mainPushGreen']))
        self.assertIn('| `a` | 1 / 4 |', fl.markdown(result))

    def test_wilson_interval_bounds(self):
        low, high = fl.wilson(0, 10)
        self.assertEqual(0.0, low)
        self.assertTrue(0.25 < high < 0.31)
        self.assertEqual((0.0, 1.0), fl.wilson(0, 0))


if __name__ == '__main__':
    unittest.main()
