"""missed_stuck.py, the stuck minutes the official figure misses (E-40): one step repeated for hours, by one rule."""
import json
import tempfile
import unittest
from pathlib import Path

import missed_stuck

WATER, IRON = 'Iron: Get out of the water: to dry ground', 'Iron: Mine iron ore (%d/7) - Walk to iron ore at 5, 6, 7'


def goal(tick, text, x=0, y=10, z=0, player='Sol'):
    """A goal line, dated: a clock of 20 ticks a second."""
    s = tick // 20
    stamp = '[%02d:%02d:%02d] [Server thread/INFO]: ' % (s // 3600, s // 60 % 60, s % 60)
    return [stamp + 'F-25c6j8: %s asked again at tick %d, the answer kept' % (player, tick), stamp + '%s goal at %d %d %d: %s' % (player, x, y, z, text)]


class MissedStuckTest(unittest.TestCase):
    def read(self, *steps, ticks=60000, stuck=(), latched=0, deaths=(), stages=None):
        with tempfile.TemporaryDirectory() as root:
            player = {'stuck': list(stuck), 'legLatchedTicks': latched, 'deaths': [{'tick': t} for t in deaths], 'stages': stages or {}}
            (Path(root) / 'eval-result.json').write_text(json.dumps({'ticksRun': ticks, 'players': {'Sol': player}}), encoding='utf-8')
            (Path(root) / 'console.txt').write_text('\n'.join(sum(steps, [])) + '\n', encoding='utf-8')
            return missed_stuck.read(root)

    def test_01_one_step_for_the_rest_of_the_game_with_nothing_counted_is_missed(self):
        official, stays = self.read(goal(10000, WATER), goal(60000, WATER))
        self.assertEqual(0, official)
        self.assertEqual([('Sol', WATER, True)], [(s['player'], s['step'], s['missed']) for s in stays])
        self.assertAlmostEqual(50000 / 1200, stays[0]['minutes'], delta=0.1)

    def test_02_the_same_stay_counted_officially_is_not_missed_and_the_official_figure_is_as_it_was(self):
        spells = [{'tick': t, 'x': 0, 'z': 0} for t in (20000, 24000)]
        official, stays = self.read(goal(10000, WATER), goal(60000, WATER), stuck=spells)
        self.assertEqual(6, official)
        self.assertAlmostEqual(6, stays[0]['counted'])
        self.assertFalse(stays[0]['missed'], 'over a tenth of it is counted')

    def test_03_work_in_one_place_of_more_than_one_step_is_not_missed(self):
        _, stays = self.read(goal(10000, WATER), goal(40000, IRON % 1), goal(60000, IRON % 2))
        self.assertEqual([False], [s['missed'] for s in stays])

    def test_04_a_steps_numbers_do_not_make_it_another_step(self):
        _, stays = self.read(goal(10000, IRON % 1), goal(30000, IRON % 2), goal(60000, IRON % 3))
        self.assertEqual([(True, 1.0)], [(s['missed'], round(s['share'], 3)) for s in stays])

    def test_05_under_twenty_minutes_is_no_stay_and_a_death_or_a_walk_away_ends_one(self):
        self.assertEqual([], self.read(goal(10000, WATER), goal(33000, WATER), ticks=33000)[1])
        self.assertEqual([], self.read(goal(1000, WATER), goal(22000, WATER), goal(22100, WATER), goal(43000, WATER), ticks=43000, deaths=[22000])[1])
        self.assertEqual([], self.read(goal(1000, WATER), goal(20000, WATER), goal(20100, WATER, x=200), goal(40000, WATER, x=200), ticks=40000)[1])

    def test_06_one_shaft_is_one_place_however_deep(self):
        _, stays = self.read(goal(10000, WATER, y=60), goal(30000, WATER, y=-50), goal(60000, WATER, y=20))
        self.assertEqual([True], [s['missed'] for s in stays])


if __name__ == '__main__':
    unittest.main()
