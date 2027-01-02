"""instant_repeats.py, the game time lost to a step that ends as it begins (E-74).

testdata/instant-repeats.json holds what the consoles of two runs said, second by second: how often each player's busiest steps ended, where
it was four times or more. The four eight-player games of 2027-01-02 (runs 53258313310 and 53258319742) and e40c22's ten (run 52355177573)."""
import json
import tempfile
import unittest
from collections import Counter
from pathlib import Path

import instant_repeats
import score

KEPT = json.loads((Path(__file__).parent / 'testdata' / 'instant-repeats.json').read_text(encoding='utf-8'))
WALK = 'native_goto COMPLETED [To where it saw food fall]'


def said(t, text):
    return '[%02d:%02d:%02d] [Server thread/INFO]: %s' % (t // 3600 % 24, t // 60 % 60, t % 60, text)


def rows_of(run):
    ended = {(p, step): Counter({start + i: n for start, *counts in runs for i, n in enumerate(counts)}) for p, step, runs in run['ends']}
    if not run['sprint']:
        return instant_repeats.lost(ended)
    marks = dict(run['marks'])
    first, last = min(marks), max(marks)

    def tick(t):
        t = min(max(t, first), last)
        a = first + (t - first) // 30 * 30
        return marks[a] + (marks.get(a + 30, marks[a]) - marks[a]) * (t - a) / 30
    return instant_repeats.lost(ended, instant_repeats.pace_of(tick))


class KeptRunsTest(unittest.TestCase):
    def test_01_the_eight_player_games_lost_14706_of_134400(self):
        games = {name: run for name, run in KEPT.items() if not name.startswith('e40c22')}
        self.assertEqual(4, len(games))
        self.assertEqual(134400, sum(run['ticksRun'] * len(run['players']) // 20 for run in games.values()))
        rows = {name: rows_of(run) for name, run in games.items()}
        self.assertEqual({'over-101': 7556, 'off-101': 2063, 'over-20261030': 876, 'off-20261030': 4211},
                         {name: sum(r['seconds'] for r in found) for name, found in rows.items()})
        self.assertEqual(14706, sum(r['seconds'] for found in rows.values() for r in found))
        self.assertEqual(8837, sum(r['seconds'] for found in rows.values() for r in found if r['step'] == WALK))
        self.assertEqual([('Sol', 3918), ('Echo', 1951), ('Eli', 1687)], [(r['player'], r['seconds']) for r in rows['over-101']])

    def test_02_e40c22_lost_none_in_any_of_its_ten(self):
        games = [run for name, run in KEPT.items() if name.startswith('e40c22')]
        self.assertEqual(10, len(games))
        self.assertTrue(all(run['sprint'] for run in games))
        self.assertEqual([[]] * 10, [rows_of(run) for run in games])


class RuleTest(unittest.TestCase):
    def read(self, lines, sprint='off', ticks=84000, players=('Sol', 'Echo'), name='latest.log'):
        with tempfile.TemporaryDirectory() as root:
            (Path(root) / name).write_text('\n'.join(lines) + '\n', encoding='utf-8')
            return instant_repeats.repeats_of(root, {'scenario': 'goal=none; sprint=%s; edits=on' % sprint, 'ticksRun': ticks,
                                                     'players': {p: {} for p in players}})

    def test_01_eight_a_second_for_thirty_seconds_counts_and_less_of_either_does_not(self):
        again = lambda seconds, times: [said(t, 'Sol ' + WALK) for t in range(100, 100 + seconds) for _ in range(times)]
        self.assertEqual([{'player': 'Sol', 'step': WALK, 'seconds': 30, 'times': 240}], self.read(again(30, 8)))
        self.assertEqual([], self.read(again(29, 8)))
        self.assertEqual([], self.read(again(300, 7)))

    def test_02_two_players_or_two_places_are_not_one_step(self):
        self.assertEqual([], self.read([said(t, who + ' ' + WALK) for t in range(100, 200) for who in ('Sol', 'Echo') for _ in range(4)]))
        self.assertEqual([], self.read([said(t, 'Sol native_goto BLOCKED: No walkable route toward %d, 64, 0 [Walk to iron]' % x)
                                        for t in range(100, 200) for x in (1, 2) for _ in range(4)]))

    def test_03_a_sprinting_game_is_read_in_game_time(self):
        # 100 ticks a second of the clock: a step has to end forty times in it, and each such second is five of game time.
        def game(times):
            return [line for t in range(1000, 1100) for line in
                    [said(t, 'F-25c6j8: Sol asked again at tick %d, the answer kept' % ((t - 1000) * 100))]
                    + ([said(t, 'Sol ' + WALK)] * times if 1040 <= t < 1050 else [])]
        self.assertEqual([50], [r['seconds'] for r in self.read(game(40), sprint='on', ticks=10000)])
        self.assertEqual([], self.read(game(39), sprint='on', ticks=10000))

    def test_04_past_midnight_a_second_is_not_the_days_before(self):
        self.assertEqual([40], [r['seconds'] for r in self.read([said(t, 'Sol ' + WALK) for t in range(86380, 86420) for _ in range(9)])])

    def test_05_others_than_the_runs_players_are_left_out_and_no_console_is_none(self):
        self.assertEqual([], self.read([said(t, 'Zoe ' + WALK) for t in range(100, 200) for _ in range(9)]))
        with tempfile.TemporaryDirectory() as root:
            self.assertIsNone(instant_repeats.repeats_of(root, {'scenario': '', 'ticksRun': 1, 'players': {}}))


class ReportTest(unittest.TestCase):
    def test_01_the_batch_report_has_it_beside_the_stuck_minutes_and_not_in_them(self):
        with tempfile.TemporaryDirectory() as root:
            player = {'stages': {}, 'deaths': [], 'stuck': [], 'stuckNotListed': 2}
            for seed in ('1', '2', '3'):
                (Path(root) / seed).mkdir()
                (Path(root) / seed / 'eval-result.json').write_text(json.dumps({
                    'scenario': 'sprint=off', 'kind': 'earned', 'complete': True, 'ticksRun': 2000, 'players': {'Sol': player, 'Echo': player}}))
            (Path(root) / '1' / 'latest.log').write_text('\n'.join(said(t, 'Sol ' + WALK) for t in range(100, 140) for _ in range(10)))
            (Path(root) / '2' / 'latest.log').write_text('')
            summary = score.score(Path(root), False)
            players = summary['perSeed']['1']['players']
            self.assertEqual((40, [{'step': WALK, 'seconds': 40, 'times': 400}]), (players['Sol']['instantRepeatSeconds'], players['Sol']['instantRepeats']))
            self.assertEqual((0, []), (players['Echo']['instantRepeatSeconds'], players['Echo']['instantRepeats']))
            self.assertIsNone(summary['perSeed']['3']['players']['Sol']['instantRepeatSeconds'], 'no console: not read, which is not none lost')
            self.assertEqual([40, 0, None], [summary['perSeed'][seed]['teamInstantRepeatSeconds'] for seed in ('1', '2', '3')])
            self.assertEqual({'endsPerGameSecond': 8, 'leastSeconds': 30}, summary['instantRepeatLimits'])
            self.assertEqual((2, 40), (summary['team']['instantRepeatSeconds']['n'], summary['team']['instantRepeatSeconds']['max']))
            self.assertEqual({6}, {p['stuckMinutes'] for s in summary['perSeed'].values() for p in s['players'].values()})
            page = score.markdown(summary)
            self.assertIn('**40 of 400 player-seconds.**', page)
            self.assertIn('No console, so not read: 3.', page)
            self.assertIn('| 1 | Sol | 40 | 400 | %s |' % WALK, page)


if __name__ == '__main__':
    unittest.main()
