"""approach_spells.py and refused_strikes.py: what is counted and what is not."""
import unittest

import approach_spells
import refused_strikes


def console(*said):
    return [f"[02:00:{i:02d}] [Server thread/INFO]: {s}" for i, s in enumerate(said)]


APPROACH = "Sol native_goto COMPLETED [Approach rabbit]"


class ApproachSpells(unittest.TestCase):
    def test_four_on_one_block(self):
        self.assertEqual([(4, 3, "Sol", "Approach rabbit", "1 64 2")],
                         list(approach_spells.spells(console("Sol goal at 1 64 2: Food - Approach rabbit", *[APPROACH] * 4))))

    def test_a_gametests_log_too(self):
        said = ["R1_1 goal at 1 64 2: Food - Approach rabbit", *["R1_1 native_goto COMPLETED [Approach rabbit]"] * 4]
        lines = [f"[02:00:{i:02d}] [Server thread/INFO] (Kindred) {s}" for i, s in enumerate(said)]
        self.assertEqual([(4, 3, "R1_1", "Approach rabbit", "1 64 2")], list(approach_spells.spells(lines)))

    def test_three_are_not_one(self):
        self.assertEqual([], list(approach_spells.spells(console(*[APPROACH] * 3))))

    def test_a_move_or_another_task_ends_it(self):
        for between in ("Sol goal at 3 64 2: Food - Approach rabbit", "Sol native_attack COMPLETED [Hunt rabbit]"):
            self.assertEqual([], list(approach_spells.spells(console("Sol goal at 1 64 2: x", *[APPROACH] * 3, between, *[APPROACH] * 3))))

    def test_another_player_does_not(self):
        lines = console(*[APPROACH, "Echo native_attack COMPLETED [Hunt cow]"] * 4)
        self.assertEqual([4], [s[0] for s in approach_spells.spells(lines)])


class RefusedStrikes(unittest.TestCase):
    def test_rows_end_at_a_landed_strike(self):
        no = "[x] (Kindred) Sol native_attack BLOCKED: Target entity out of reach (more) [Hunt cow]"
        yes = "[x] (Kindred) Sol native_attack COMPLETED [Hunt cow]"
        self.assertEqual((1, 5, {2: 1, 3: 1}), refused_strikes.refused([no, no, yes, no, no, no]))
        self.assertEqual((0, 0, {}), refused_strikes.refused([no.replace("Hunt cow", "Fight zombie")]))


if __name__ == "__main__":
    unittest.main()
