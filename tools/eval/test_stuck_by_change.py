import importlib.util
from pathlib import Path
from types import SimpleNamespace
import unittest

spec = importlib.util.spec_from_file_location('stuck_by_change', Path(__file__).resolve().parent / 'stuck_by_change.py')
S = importlib.util.module_from_spec(spec)
spec.loader.exec_module(S)
WET = 'End: Prepare: Get out of the water: to dry ground'


class StuckByChangeTest(unittest.TestCase):
    def test_a_bag_makes_a_stone_pickaxe_only_with_stone_and_wood_for_sticks(self):
        self.assertTrue(S.makes_pickaxe({'cobblestone': 3, 'stick': 2, 'crafting_table': 1}))
        self.assertTrue(S.makes_pickaxe({'cobbled_deepslate': 3, 'oak_log': 2}))
        self.assertFalse(S.makes_pickaxe({'cobblestone': 2, 'stick': 2, 'crafting_table': 1}))
        self.assertFalse(S.makes_pickaxe({'cobblestone': 64, 'stick': 2}), 'no table and no wood for one')
        self.assertFalse(S.makes_pickaxe({'cobblestone': 64, 'crafting_table': 1, 'stick': 1}))

    def test_turns_are_counted_between_the_two_and_not_over_a_gap(self):
        goals = [(0, None, 'a'), (100, None, 'b'), (200, None, 'c'), (500, None, 'a'), (600, None, 'c')]
        self.assertEqual(S.turns(goals, 'a', 'b'), (1, 300))

    def test_a_goal_kept_in_the_water_to_the_end_of_the_run_is_seen(self):
        p = SimpleNamespace(total=100_000, goals=[(0, (0, 64, 0), 'Walk'), (4_000, (50, 60, 0), WET)])
        self.assertEqual(S.water_unseen(p, []), [(4_000, 80.0)])

    def test_the_water_leaves_out_what_the_stuck_figure_has(self):
        p = SimpleNamespace(total=16_000, goals=[(4_000, (50, 60, 0), WET)])
        self.assertEqual(S.water_unseen(p, [dict(parts=[('deep water', 4_000, 16_000, 4.0)])]), [(4_000, 6.0)])
        self.assertEqual(S.water_unseen(p, [dict(parts=[('deep water', 4_000, 16_000, 10.0)])]), [])

    def test_a_short_swim_and_no_goals_give_nothing(self):
        self.assertEqual(S.water_unseen(SimpleNamespace(total=3_000, goals=[(0, (0, 64, 0), WET)]), []), [])
        self.assertEqual(S.water_unseen(SimpleNamespace(total=3_000, goals=[]), []), [])


if __name__ == '__main__':
    unittest.main()
