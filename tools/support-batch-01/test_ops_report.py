import json
from pathlib import Path
import tempfile
import unittest

import ops_report as ops


def at(hour, minute=0, day=1):
    return f'2027-01-{day:02d}T{hour:02d}:{minute:02d}:00Z'


SINCE, UNTIL = ops.when(at(0)), ops.when(at(0, day=11))


def pr(number, branch, sha, created=at(0), merged=None, closed=None):
    return {'number': number, 'created_at': created, 'merged_at': merged, 'closed_at': closed or merged,
            'updated_at': closed or merged or created,
            'head': {'ref': branch, 'sha': sha, 'repo': {'full_name': ops.REPO}}}


def run(number, branch, sha, conclusion='success', event='pull_request', created=at(1), attempt=1,
        path=ops.BUILD_WORKFLOW, status='completed', name='Build and test'):
    return {'id': number, 'head_branch': branch, 'head_sha': sha, 'conclusion': conclusion, 'event': event,
            'created_at': created, 'run_started_at': created, 'updated_at': created, 'run_attempt': attempt,
            'path': path, 'status': status, 'name': name, 'head_repository': {'full_name': ops.REPO}}


def job(name, start, end, conclusion='success', attempt=1, steps=()):
    return {'name': name, 'started_at': start, 'completed_at': end, 'conclusion': conclusion,
            'run_attempt': attempt, 'steps': list(steps)}


def step(name, start, end):
    return {'name': name, 'started_at': start, 'completed_at': end, 'conclusion': 'success'}


class OpsReportTest(unittest.TestCase):
    def test_median_and_p90_interpolate(self):
        self.assertEqual({'n': 5, 'median': 3, 'p90': 4.6, 'max': 5}, ops.spread([5, 1, 3, 2, 4]))
        self.assertEqual({'n': 0, 'median': None, 'p90': None, 'max': None}, ops.spread([]))

    def test_pull_requests_are_counted_by_what_happened_inside_the_window(self):
        pulls = [pr(1, 'a', 's', merged=at(2)), pr(2, 'b', 's', merged=at(6)),
                 pr(3, 'c', 's', closed=at(3)), pr(4, 'd', 's'),
                 pr(5, 'e', 's', created='2026-12-01T00:00:00Z', merged=at(1))]
        found = ops.pr_metrics(pulls, SINCE, UNTIL)
        self.assertEqual((4, 3, 1), (found['opened'], found['merged'], found['closedUnmerged']))
        self.assertEqual(6, found['hoursToMerge']['median'])
        self.assertEqual(0.3, found['mergedPerDay'])

    def test_a_run_finds_its_pull_request_by_head_or_by_branch_and_time(self):
        old = pr(1, 'a', 'old', closed=at(2))
        new = pr(2, 'a', 'final', created=at(3), merged=at(9))
        self.assertEqual(2, ops.pr_for_run(run(1, 'a', 'final'), [old, new])['number'])
        self.assertEqual(1, ops.pr_for_run(run(2, 'a', 'x', created=at(1)), [old, new])['number'])
        self.assertEqual(2, ops.pr_for_run(run(3, 'a', 'y', created=at(4)), [old, new])['number'])
        self.assertIsNone(ops.pr_for_run(run(4, 'a', 'final', event='push'), [old, new]))

    def test_cancelled_and_superseded_minutes_are_wasted_once_each(self):
        pulls = [pr(1, 'a', 'final', merged=at(9)), pr(2, 'b', 'open')]
        runs = [run(1, 'a', 'early', 'cancelled'), run(2, 'a', 'early'), run(3, 'a', 'final'),
                run(4, 'b', 'stale'), run(5, 'main', 'm', event='push'),
                run(6, 'main', 'm', path='x.yml', name='Other')]
        jobs = {n: [job('junit', at(1), at(1, 10 * n))] for n in range(1, 6)}
        found = ops.minute_metrics(runs, jobs, pulls)
        waste = found['wasted']
        self.assertEqual((1, 10, 1, 20), (waste['cancelledRuns'], waste['cancelledMinutes'],
                                          waste['supersededRuns'], waste['supersededMinutes']))
        self.assertEqual((30, 150, 0.2), (waste['wastedMinutes'], waste['buildAndTestMinutes'], waste['wastedShare']))
        self.assertEqual(1, found['byWorkflow']['x.yml']['runsElapsedOnly'])
        self.assertEqual(150, found['byWorkflow']['build.yml']['jobMinutes'])

    def test_a_job_copied_into_a_rerun_is_paid_for_once_and_a_skipped_job_not_at_all(self):
        jobs = [job('junit', at(1), at(1, 10)), job('junit', at(1), at(1, 10), attempt=2),
                job('gametests (1)', at(1), at(1, 20), 'failure'),
                job('gametests (1)', at(2), at(2, 20), attempt=2),
                job('dashboard', at(1), at(1, 30), 'skipped')]
        self.assertEqual(50, ops.run_minutes(jobs))

    def test_build_runs_count_reruns_cancellations_and_suite_runs_per_merged_pr(self):
        pulls = [pr(1, 'a', 'final', merged=at(9))]
        runs = [run(1, 'a', 'early', 'cancelled'), run(2, 'a', 'final', attempt=2), run(3, 'a', 'final', 'failure'),
                run(4, 'main', 'm', None, event='push', status='in_progress')]
        shard = job('gametests (1)', at(1, 2), at(1, 32))
        jobs = {1: [job('changes', at(1, 1), at(1, 2), 'cancelled')], 2: [shard], 3: [shard]}
        found = ops.build_metrics(runs, jobs, pulls, SINCE, UNTIL)
        self.assertEqual({'cancelled': 1, 'failure': 1, 'success': 1}, found['byEventAndConclusion']['pull_request'])
        self.assertEqual({'unfinished': 1}, found['byEventAndConclusion']['push'])
        self.assertEqual({'runs': 1, 'of': 3, 'share': 0.3333}, found['cancelled'])
        self.assertEqual(2, found['nativeSuiteRunsPerMergedPr']['total'])
        self.assertEqual(3, found['runsPerMergedPr']['max'])
        self.assertEqual(2, found['runsPerPrHeadSha']['max'])
        self.assertEqual((1, 1), (found['reruns']['runs'], found['reruns']['extraAttempts']))
        self.assertEqual((2, 1), (found['nativeVerdicts']['runs'], found['nativeVerdicts']['failed']))

    def test_shards_are_compared_and_missing_steps_are_not_guessed(self):
        checkout = step('Run actions/checkout@v4', at(1), at(1, 1))
        jobs = {1: [job('gametests (1)', at(1), at(1, 20), steps=[checkout]), job('gametests (2)', at(1), at(1, 30)),
                    job('gametests (3)', at(1), at(1, 2), 'cancelled')]}
        found = ops.shard_metrics(jobs)
        self.assertEqual(1.5, found['slowestOverFastest'])
        self.assertEqual({'n': 1, 'medianSeconds': 60}, found['setupSteps']['checkout'])
        self.assertEqual('not available', found['setupSteps']['jdk'])

    def test_documents_only_means_every_path_including_a_renames_source(self):
        self.assertTrue(ops.docs_only([{'filename': 'docs/a.json'}, {'filename': 'README.md'}]))
        self.assertFalse(ops.docs_only([{'filename': 'docs/a.md'}, {'filename': 'tools/x.py'}]))
        self.assertFalse(ops.docs_only([{'filename': 'docs/x.java', 'previous_filename': 'src/x.java'}]))
        self.assertFalse(ops.docs_only([]))

    def test_documents_only_suite_runs_and_their_minutes(self):
        pulls = [pr(1, 'a', 's'), pr(2, 'b', 't')]
        runs = [run(1, 'a', 's'), run(2, 'b', 't')]
        jobs = {1: [job('junit', at(1), at(1, 10)), job('gametests (1)', at(1), at(1, 30))],
                2: [job('gametests (1)', at(1), at(1, 30))]}
        files = {1: [{'filename': 'docs/a.md'}], 2: [{'filename': 'a.java'}]}
        found = ops.docs_metrics(runs, jobs, pulls, files)
        self.assertEqual((2, 1, 1), (found['prsClassified'], found['docsOnlyPrs'], found['docsOnlyNativeSuiteRuns']))
        self.assertEqual((40, 30), (found['docsOnlyRunnerMinutes'], found['docsOnlyShardMinutes']))

    def test_an_empty_window_reports_nothing_rather_than_failing(self):
        found = ops.report([], [], {}, {}, SINCE, UNTIL)
        self.assertEqual(0, found['pullRequests']['merged'])
        self.assertIsNone(found['runnerMinutes']['wasted']['wastedShare'])
        self.assertIsNone(found['shards']['slowestOverFastest'])
        self.assertIn('0 opened', ops.markdown(found))

    def test_a_second_read_makes_no_call_and_keeps_the_windows_end(self):
        asked = []

        def call(endpoint):
            asked.append(endpoint)
            page = int(endpoint.rsplit('page=', 1)[1])
            return json.dumps([{'n': n} for n in range(100 if page == 1 else 3)]).encode()

        with tempfile.TemporaryDirectory() as directory:
            first = ops.Cache(Path(directory), call)
            self.assertEqual([100, 3], [len(b) for b in first.pages('repos/x')])
            end = first.until(None)
            second = ops.Cache(Path(directory), call)
            list(second.pages('repos/x'))
            self.assertEqual((2, 0, end), (len(asked), second.calls, second.until(None)))


if __name__ == '__main__':
    unittest.main()
