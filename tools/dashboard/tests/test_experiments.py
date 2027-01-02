import json
import sys
import unittest
from pathlib import Path
from unittest.mock import patch

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
import experiments
from collect import redact


class Experiments(unittest.TestCase):
    def batch(self, run_id=52330729566, sha="d51be9591", attempt=1, incomplete=False):
        b = dict(
            name="e40c21",
            id=str(run_id),
            date="2026",
            scenario="goal=dragon",
            kind="earned",
            worlds=[],
            incomplete=incomplete,
            experiment={"purpose": "stale"},
        )
        with patch.object(experiments, "commits", return_value=[]):
            experiments.enrich(
                [b], {run_id: dict(buildSha=sha + "0" * 31, attempt=attempt)}, redact
            )
        return b

    def test_report(self):
        record = self.batch()["experiment"]
        self.assertEqual(record["verdict"], "Mixed")
        self.assertTrue(record["card"].endswith("/card.md"))
        self.assertIn(
            [
                "F-25c4ia",
                "none",
                "1 hazard spell over 600 ticks, 8,423: 707 Echo, below",
                "to be read",
            ],
            record["marks"],
        )

    def test_no_stale_findings(self):
        for b in [
            self.batch(sha="0" * 9),
            self.batch(attempt=2),
            self.batch(incomplete=True),
        ]:
            self.assertNotIn("experiment", b)

    def test_only_kit_arm_staged(self):
        self.assertEqual(self.batch(52014733478, "fa1eb961b")["kind"], "staged")
        self.assertEqual(self.batch(52014239859, "4e1099641")["kind"], "earned")

    def test_links_and_redaction(self):
        for study in json.loads((experiments.HERE / "studies.json").read_text()):
            for key in ["report", "card", "checker"]:
                if key in study and not (key == "card" and "cardRef" in study):
                    self.assertTrue(
                        (experiments.DOCS / study[key]).is_file(), study[key]
                    )
        self.assertEqual(experiments.read_doc("../../AGENTS.md"), "")
        self.assertEqual(experiments.plain("token=example", redact), "[redacted]")
