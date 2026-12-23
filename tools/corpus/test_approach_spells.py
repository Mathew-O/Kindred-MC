"""approach_spells.py: what is a spell and what is not."""
import unittest

import approach_spells


def console(*said):
    return [f"[02:00:{i:02d}] [Server thread/INFO]: {s}" for i, s in enumerate(said)]


APPROACH = "Sol native_goto COMPLETED [Approach rabbit]"


class ApproachSpells(unittest.TestCase):
    def test_four_on_one_block(self):
        self.assertEqual([(4, 3, "Sol", "Approach rabbit", "1 64 2")],
                         list(approach_spells.spells(console("Sol goal at 1 64 2: Food - Approach rabbit", *[APPROACH] * 4))))

    def test_three_are_not_one(self):
        self.assertEqual([], list(approach_spells.spells(console(*[APPROACH] * 3))))

    def test_a_move_or_another_task_ends_it(self):
        for between in ("Sol goal at 3 64 2: Food - Approach rabbit", "Sol native_attack COMPLETED [Hunt rabbit]"):
            self.assertEqual([], list(approach_spells.spells(console("Sol goal at 1 64 2: x", *[APPROACH] * 3, between, *[APPROACH] * 3))))

    def test_another_player_does_not(self):
        lines = console(*[APPROACH, "Echo native_attack COMPLETED [Hunt cow]"] * 4)
        self.assertEqual([4], [s[0] for s in approach_spells.spells(lines)])


if __name__ == "__main__":
    unittest.main()
