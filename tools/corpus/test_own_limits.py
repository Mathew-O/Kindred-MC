import collections
import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import own_limits  # noqa: E402


def runs(**kinds):
    return [collections.Counter({k: v[i] for k, v in kinds.items()}) for i in range(len(next(iter(kinds.values()))))]


class OwnLimits(unittest.TestCase):
    def test_a_kind_begins_one_under_mains_most_and_is_raised_only_while_too_much_is_sent(self):
        # One run of forty has the most: over nineteen in 741 of 9880 threes, under one in ten, so it stays.
        many = runs(zombie=[20] + [10] * 39, lava=[5] * 40)
        over, _, share = own_limits.limits(many, ["zombie"])
        self.assertEqual(19, over["zombie"])
        self.assertAlmostEqual(741 / 9880, share)
        # One run of twelve: in a quarter of them, so it is raised to main's most.
        self.assertEqual(20, own_limits.limits(runs(zombie=[20] + [10] * 11, lava=[5] * 12), ["zombie"])[0]["zombie"])

    def test_the_kind_that_sends_most_is_raised_first(self):
        over, _, share = own_limits.limits(runs(zombie=[20, 20, 20] + [10] * 27, spider=[4] + [1] * 29, lava=[5] * 30), ["zombie", "spider"])
        self.assertEqual({"zombie": 20, "spider": 3}, over)
        self.assertLessEqual(share, own_limits.SENT)

    def test_lava_is_judged_on_the_mean_of_the_three(self):
        share, by = own_limits.sends(runs(lava=[9, 6, 6, 6]), {}, 7.0)
        self.assertEqual((0, 0), (share, by["lava"]))
        self.assertEqual(0.75, own_limits.sends(runs(lava=[10, 6, 6, 6]), {}, 7.0)[0])


if __name__ == "__main__":
    unittest.main()
