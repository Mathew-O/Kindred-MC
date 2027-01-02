import json
from pathlib import Path
import tempfile
import unittest

import scoreboard as S


class ScoreboardTests(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        self.root = Path(self.tmp.name)

    def seed(self, name, build=None, **changes):
        folder = self.root / name
        folder.mkdir(parents=True)
        result = {"seed": 5, "kind": "earned", "complete": True, "ticksRun": 72000, "policy": {}, "players": {}, **changes}
        (folder / "eval-result.json").write_text(json.dumps(result))
        if build:
            (folder.parent / "build.json").write_text(json.dumps(build))

    def test_the_page_is_what_the_kept_numbers_give(self):
        self.assertEqual(S.PAGE.read_text(encoding="utf-8"), S.page(json.loads(S.DATA.read_text(encoding="utf-8"))))

    def test_what_is_not_measured_is_never_a_number(self):
        rows = [l for l in S.PAGE.read_text(encoding="utf-8").splitlines() if "not measurable yet: needs" in l]
        self.assertEqual(len(rows), 7)
        self.assertFalse(any(c.isdigit() for l in rows for c in l))

    def test_intervals(self):
        low, high, coverage = S.median_interval([5, 1, 4, 2, 3])
        self.assertEqual((low, high, coverage), (1, 5, 0.9375))
        self.assertEqual(S.median_interval(range(10))[:2], (1, 8))
        self.assertIsNone(S.median_interval([1, 2, 3]))
        self.assertEqual([round(x, 3) for x in S.share_interval(0, 10)], [0, 0.278])
        self.assertEqual([round(x, 3) for x in S.share_interval(10, 10)], [0.722, 1])

    def test_a_world_that_never_got_there_is_said(self):
        row = S.measured("First iron pickaxe", [10, 20, None, None, None], " min", "", 240.0)
        self.assertIn("not given: 3 never did | never | 10 min to never", row)

    def test_only_finished_earned_worlds_outside_the_gate(self):
        for changes in ({"complete": False}, {"kind": "staged"}, {"policy": {"freeItems": True}}, {"seed": 174715391}):
            with self.subTest(changes), self.assertRaises(SystemExit):
                self.seed("x%d/5" % len(list(self.root.iterdir())), **changes)
                S.seed_folders(sorted(self.root.iterdir())[-1], 1)
        self.seed("staged/5", build={"stageBatch": {"worlds": {}}})
        with self.assertRaisesRegex(SystemExit, "stage batch"):
            S.seed_folders(self.root / "staged", 1)
        self.seed("good/5", build={"build": "one"})
        self.assertEqual(list(S.seed_folders(self.root / "good", 1)), ["5"])
        (self.root / "good" / "6").mkdir()
        with self.assertRaisesRegex(SystemExit, "2 worlds started, 1 with a result"):
            S.seed_folders(self.root / "good", 2)
        self.seed("good/again")
        with self.assertRaisesRegex(SystemExit, "twice"):
            S.seed_folders(self.root / "good", 2)


if __name__ == "__main__":
    unittest.main()
