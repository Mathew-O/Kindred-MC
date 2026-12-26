import importlib.util
from pathlib import Path
import unittest

spec = importlib.util.spec_from_file_location('unclocked_stays', Path(__file__).resolve().parent / 'unclocked_stays.py')
U = importlib.util.module_from_spec(spec)
spec.loader.exec_module(U)
WET, WAIT, HAND, DIG = ('End: Prepare: Get out of the water: to dry ground', 'Iron: its shelter sealed for the night - Wait for daylight',
                        'Wood: Climb toward the surface for logs: clear 1, 2, 3 by hand', 'Wood: shelter for the night - Dig in for the night: step down')
HERE, AWAY = (0, 60, 0), (50, 60, 0)


def minutes(goals, deaths=(), total=100_000, counted=()):
    return [round(s[1], 2) for s in U.fourth(goals, list(deaths), total, list(counted))]


class UnclockedStaysTest(unittest.TestCase):
    def test_the_steps_the_clock_does_not_count(self):
        self.assertEqual([U.step(g) for g in (WET, WAIT, HAND, DIG, 'Wood: Walk to logs at 1, 2, 3')],
                         ['Get out of the water', 'Wait for daylight', 'by hand', 'Dig in', None])

    def test_a_step_kept_in_one_place_to_the_end_of_the_run_counts(self):
        self.assertEqual(minutes([(0, AWAY, 'Wood: Walk'), (4_000, HERE, WET)], total=16_000), [10.0])

    def test_under_three_minutes_does_not(self):
        self.assertEqual(minutes([(0, HERE, WET), (3_500, AWAY, 'Wood: Walk')]), [])

    def test_waiting_for_daylight_is_left_out_and_digging_in_is_not(self):
        self.assertEqual(minutes([(0, HERE, WAIT), (11_000, AWAY, 'Wood: Walk')]), [])
        self.assertEqual(minutes([(0, HERE, WAIT), (6_000, HERE, DIG), (12_000, AWAY, 'Wood: Walk')]), [5.0])

    def test_only_what_is_past_six_minutes_by_hand_counts(self):
        self.assertEqual(minutes([(0, HERE, HAND), (10_000, AWAY, 'Wood: Walk')]), [])
        self.assertEqual(minutes([(0, HERE, HAND), (12_000, AWAY, 'Wood: Walk')]), [4.0])

    def test_a_minute_another_column_has_is_not_counted_again(self):
        goals = [(0, HERE, WET), (12_000, AWAY, 'Wood: Walk')]
        self.assertEqual(minutes(goals, counted=[(6_000, 12_000, 1)]), [5.0])
        self.assertEqual(minutes(goals, counted=[(0, 12_000, 1), (0, 12_000, 1)]), [])

    def test_a_death_ends_a_stay_and_so_does_leaving_the_place(self):
        self.assertEqual(minutes([(0, HERE, WET), (6_000, AWAY, 'Wood: Walk')], deaths=[3_000]), [])
        self.assertEqual(minutes([(0, HERE, WET), (3_000, AWAY, WET), (6_000, HERE, 'Wood: Walk')]), [])


if __name__ == '__main__':
    unittest.main()
