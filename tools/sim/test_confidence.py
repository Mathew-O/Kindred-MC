import json
import pathlib
import unittest

import confidence


class ConfidenceToolTest(unittest.TestCase):
    def test_low_hp_clamp_is_unsupported_or_ood(self):
        feat = confidence.prediction_time_features({"health": 0.5, "air": 300, "timeOfDay": 18000, "kind": "death"})
        tier, reasons = confidence.classify_tier(feat)
        self.assertEqual(tier, "unsupported_or_ood")
        self.assertIn("start_hp_below_native_clamp_1.0", reasons)

    def test_night_healthy_death_is_high_confidence(self):
        feat = confidence.prediction_time_features({"health": 16.0, "air": 300, "timeOfDay": 18000, "kind": "death"})
        tier, _ = confidence.classify_tier(feat)
        self.assertEqual(tier, "high_confidence")

    def test_daylight_or_low_air_is_uncertain(self):
        feat = confidence.prediction_time_features({"health": 16.0, "air": 100, "timeOfDay": 6000, "kind": "death"})
        tier, reasons = confidence.classify_tier(feat)
        self.assertEqual(tier, "uncertain")
        self.assertIn("submerged_low_air", reasons)
        self.assertIn("daylight_undead_burn_gap", reasons)

    def test_binary_metrics_and_wilson_bounds(self):
        rows = [
            {"game": "pass", "sim_pass": True},
            {"game": "fail", "sim_pass": False},
            {"game": "fail", "sim_pass": True},
            {"game": "pass", "sim_pass": False},
        ]
        m = confidence.binary_metrics(rows)
        self.assertEqual(m["agree"], 2)
        self.assertEqual(m["balanced_accuracy"], 0.5)
        lo, hi = m["agreement_wilson_95"]
        self.assertTrue(0.0 <= lo <= 0.5 <= hi <= 1.0)


if __name__ == "__main__":
    unittest.main()
