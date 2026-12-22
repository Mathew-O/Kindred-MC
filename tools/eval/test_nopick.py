"""nopick.py, the second stuck figure (E-40): below ground with no pickaxe, from the console, by one rule."""
import json
import tempfile
import unittest
from pathlib import Path

import nopick


def goal(tick, player, x, y, z, text):
    return ["[10:00:00] [Server thread/INFO]: F-25c6j8: %s asked again at tick %d, the answer kept" % (player, tick),
            "[10:00:00] [Server thread/INFO]: %s goal at %d %d %d: %s" % (player, x, y, z, text)]


def at(tick, text):
    return ["[10:00:00] [Server thread/INFO]: F-25c6j8: Sol asked again at tick %d, the answer kept" % tick, "[10:00:00] [Server thread/INFO]: Sol " + text]


class NoPickaxeTest(unittest.TestCase):
    def read(self, *lines, ticks=12000):
        with tempfile.TemporaryDirectory() as root:
            (Path(root) / 'eval-result.json').write_text(json.dumps({'ticksRun': ticks, 'players': {'Sol': {'stuck': [{}], 'legLatchedTicks': 1200}}}), encoding='utf-8')
            (Path(root) / 'console.txt').write_text('\n'.join(sum(lines, [])) + '\n', encoding='utf-8')
            total, got, stuck = nopick.read(Path(root))
        self.assertEqual((ticks, 4.0), (total, stuck), 'the official figure is read as it was')
        return got['Sol']

    def test_01_digging_up_by_hand_and_the_waits_between_count_until_it_has_a_pickaxe(self):
        spent, by_hand = self.read(at(1000, 'native_craft COMPLETED [Craft stone pickaxe]'), goal(2000, 'Sol', 0, 20, 0, 'Iron: Mine iron ore'),
                                   goal(4000, 'Sol', 0, 20, 0, 'Wood: Gather logs - Climb toward the surface for logs: clear 0, 21, 0 by hand'),
                                   goal(5000, 'Sol', 0, 21, 0, 'Wood: waiting for a feasible step'),
                                   at(9000, 'picked up 1 minecraft:stone_pickaxe'))
        self.assertEqual((5000, 1000), (spent, by_hand))

    def test_02_mining_at_depth_with_a_pickaxe_does_not_count(self):
        self.assertEqual((0, 0), self.read(at(10, 'native_craft COMPLETED [Craft wooden pickaxe]'), goal(20, 'Sol', 0, 12, 0, 'Iron: Mine iron ore'),
                                           goal(9000, 'Sol', 0, 12, 0, 'Iron: Mine iron ore')))

    def test_03_above_ground_with_none_does_not_count_and_a_climb_ends_once_it_is_away_from_the_hole(self):
        self.assertEqual((0, 0), self.read(goal(100, 'Sol', 0, 70, 0, 'Wood: Gather logs')))
        spent, _ = self.read(goal(1000, 'Sol', 0, 94, 0, 'Wood: Gather logs - Head back up toward home'),
                             goal(3000, 'Sol', 5, 94, 0, 'Wood: waiting for a feasible step'), goal(6000, 'Sol', 40, 95, 0, 'Wood: Gather logs'))
        self.assertEqual(5000, spent, 'a cave high in a hill is below ground too')

    def test_04_a_death_takes_the_pickaxe_and_the_place_and_the_nether_is_left_out(self):
        spent, _ = self.read(at(10, 'native_craft COMPLETED [Craft iron pickaxe]'), goal(20, 'Sol', 0, 12, 0, 'Iron: Mine iron ore'),
                             at(2000, 'died at 0, 12, 0: Sol was slain by Zombie (tick 2000, day, under cover, hunger 20, armour 0, holding air'),
                             goal(3000, 'Sol', 0, -22, 0, 'Wood: Gather logs'), at(4000, 'steps through the portal from overworld: food 20'),
                             goal(5000, 'Sol', 0, 30, 0, 'End: Blaze rods: look'))
        self.assertEqual(1000, spent)

    def test_05_the_lesson_says_it_broke(self):
        spent, _ = self.read(at(10, 'native_craft COMPLETED [Craft stone pickaxe]'), goal(20, 'Sol', 0, 12, 0, 'Iron: Mine iron ore'),
                             at(7000, 'lesson: learned SPARE_PICKAXE - Stranded without a pickaxe; pack a spare.'))
        self.assertEqual(5000, spent)


if __name__ == '__main__':
    unittest.main()
