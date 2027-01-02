import unittest

from cohort_score import balanced, interval, rows_of, score, verdict


def scene(game, passed, kind="death", verdict="ALIVE"):
    return {"game": game, "survivalPass": passed, "kind": kind, "verdict": verdict}


class CohortScoreTest(unittest.TestCase):
    def test_only_scenes_with_one_native_answer_count_and_their_seed_is_read(self):
        rows = rows_of({"b-abc-77-echo-10": scene("pass", True), "b-abc-78-sol-10": scene("intermittent", True), "b-abc-78-sol-11": scene("unknown", False)})
        self.assertEqual([("77", "pass", True)], [(r["seed"], r["game"], r["sim_pass"]) for r in rows])

    def test_balanced_accuracy_needs_both(self):
        self.assertEqual(.75, balanced([4, 2, 10, 10]))
        self.assertIsNone(balanced([0, 0, 10, 10]))

    def test_the_interval_draws_whole_seeds(self):
        one = rows_of({f"b-abc-{s}-echo-{t}": scene("fail" if t % 2 else "pass", s % 2 == 0) for s in range(10) for t in range(20)})
        low, high = interval(one, 2000)
        self.assertLessEqual(low, .5)
        self.assertGreaterEqual(high, .5)
        self.assertEqual(interval(one, 500), interval(one, 500))

    def test_always_pass_is_not_useful(self):
        rows = rows_of({f"b-abc-{t % 20}-echo-{t}": scene("fail" if t % 4 == 0 else "pass", True) for t in range(200)})
        got = score(rows, 1000)
        self.assertEqual((50, 0, 150, .5, "not useful"), (got["failures"], got["failures_caught"], got["agree"], got["balanced_accuracy"], got["result"]))

    def test_the_bars(self):
        self.assertEqual("useful", verdict(20, .82, .71, .9, .7))
        self.assertEqual("undecided", verdict(20, .82, .71, .9, .65))
        self.assertEqual("undecided", verdict(20, .75, .65, .85, .9))
        self.assertEqual("not useful", verdict(20, .62, .55, .69, .5))
        self.assertEqual("undecided, balanced accuracy below 0.60", verdict(20, .59, .48, .71, .5))
        self.assertTrue(verdict(19, .95, .9, 1, .95).startswith("undecided: fewer"))


if __name__ == "__main__":
    unittest.main()
