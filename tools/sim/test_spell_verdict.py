import json
import unittest
from pathlib import Path

from corpus_scenes import baseline_rule_version, load_baseline
from spell_verdict import PASSES, read, told

ROOT = Path(__file__).resolve().parents[2]


def spell(verdict, lives=True, kind="spell"):
    return {"kind": kind, "verdict": verdict, "survivalPass": lives}


class SpellVerdictTest(unittest.TestCase):
    def test_only_spells_with_one_native_answer_are_read(self):
        scenes = {"a-b-1-sol-1": spell("GAINED"), "a-b-1-sol-2": spell("FAILED"), "a-b-2-sol-3": spell("OUT"), "a-b-2-sol-4": spell("ALIVE", kind="death")}
        labels = {"a-b-1-sol-1": "pass", "a-b-1-sol-2": "fail", "a-b-2-sol-3": "intermittent", "a-b-2-sol-4": "pass"}
        rows = read(scenes, labels, lambda s: s["verdict"] in PASSES)
        self.assertEqual([("1", "pass", True), ("1", "fail", False)], [(r["seed"], r["game"], r["sim_pass"]) for r in rows])
        self.assertEqual("1 of 1", told(rows, 50)["failures_caught"])

    def test_an_open_answer_is_no_pass(self):
        rows = read({"a-b-1-sol-1": spell("UNAVAILABLE")}, {"a-b-1-sol-1": "pass"}, lambda s: s["verdict"] in PASSES)
        self.assertEqual("0 of 1", told(rows, 50)["passes_called_pass"])
        self.assertIsNone(told(rows, 50)["balanced_accuracy"])

    def test_the_second_label_set_stands_beside_the_first(self):
        old, new = (load_baseline(ROOT / "tools/corpus" / name) for name in ("baseline.json", "labels-main-a7ef2cc3d.json"))
        self.assertEqual(("9dfe82cf", 472), (old["sha"], len(old["scenes"])))
        self.assertEqual(("pre_f27a21_f27a22", "f27a21_f27a22"), (baseline_rule_version(old["sha"]), baseline_rule_version(new["sha"])))
        self.assertTrue(set(old["scenes"]) <= set(new["scenes"]))


if __name__ == "__main__":
    unittest.main()
