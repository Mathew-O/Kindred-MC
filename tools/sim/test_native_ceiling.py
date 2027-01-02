import unittest

from native_ceiling import label, rows
from spell_verdict import told


class NativeCeilingTest(unittest.TestCase):
    def test_a_label_needs_all_six(self):
        self.assertEqual(["pass", "fail", "intermittent"], [label("111111"), label("000000"), label("101111")])

    def test_scenes_the_labels_are_unsure_of_are_left_out(self):
        sim = {"a-7-sol-1": {"kind": "death"}, "b-7-sol-2": {"kind": "death"}, "c-8-sol-3": {"kind": "death"}, "d-8-sol-4": {"kind": "spell"}}
        labels = {"a-7-sol-1": "111111", "b-7-sol-2": "000000", "c-8-sol-3": "110000", "d-8-sol-4": "000000"}
        play = {"a-7-sol-1": "111111", "b-7-sol-2": "100000"}
        scored = rows(sim, "death", labels, lambda i, s: play[i][0] == "1")
        self.assertEqual(["a-7-sol-1", "b-7-sol-2"], [r["scene"] for r in scored])
        t = told(scored, 50)
        self.assertEqual(("0 of 1", "1 of 1"), (t["failures_caught"], t["passes_called_pass"]))


if __name__ == "__main__":
    unittest.main()
