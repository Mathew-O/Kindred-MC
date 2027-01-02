import unittest

import ended

ASK, END = "[x]: Evaluation run: starters=Sol; goal=dragon; ticks=288000; sprint=on (earned)", "[x]: Evaluation run: %d ticks run, result written to y"


class EndedTest(unittest.TestCase):
    def test_a_game_ends_with_its_closing_line_and_all_its_ticks(self):
        self.assertIsNone(ended.why_not([ASK, "Sol died", END % 288000]))
        self.assertEqual(ended.why_not([ASK, "Sol died"]), "no closing line")
        self.assertEqual(ended.why_not([]), "no closing line")
        self.assertEqual(ended.why_not([ASK, END % 1200]), "1200 of 288000 ticks")

    def test_what_is_said(self):
        self.assertEqual(ended.started(["a", "--started", "3", "b"]), (["a", "b"], 3))
        self.assertIn("2 started, 1 read", ended.told({"a": None}, 2)[0])
        self.assertIn("NOT GIVEN", ended.told({"a": None}, None)[0])
        self.assertEqual(ended.told({"a": None, "b": "no closing line"}, 2), ["Games started: 2, all read.", "  FAILED, no closing line: b"])


if __name__ == "__main__":
    unittest.main()
