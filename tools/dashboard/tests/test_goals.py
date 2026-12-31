"""Tests for automated Goals snapshot generation from tracker, manifest and evaluation data."""

import json
import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
import goals


def write_fixture(root: Path, tracker: str, manifest: dict | None = None, data: dict | None = None):
    (root / "docs/evidence").mkdir(parents=True, exist_ok=True)
    (root / "dashboard/public").mkdir(parents=True, exist_ok=True)
    (root / "docs/evidence/E-01.md").write_text("# Evidence\n", encoding="utf-8")
    (root / "docs/feature-spec.md").write_text(tracker, encoding="utf-8")
    (root / "release-manifest.json").write_text(
        json.dumps(manifest or {"stage": "Dev", "liveAcceptanceGatesPassed": []}),
        encoding="utf-8",
    )
    if data is not None:
        (root / "dashboard/public/data.json").write_text(json.dumps(data), encoding="utf-8")


class GoalsTests(unittest.TestCase):
    def test_real_repository_snapshot_validates_and_separates_domains(self):
        result = goals.build_goals()
        self.assertEqual(result["version"], 1)
        self.assertEqual(len(result["categories"]), 9)
        self.assertEqual(
            result["summary"]["totalObjectives"],
            result["behavioral"]["totalObjectives"] + result["engineering"]["totalObjectives"],
        )
        cat_ids = [c["code"] for c in result["categories"]]
        self.assertEqual(cat_ids, ["01", "02", "03", "04", "05", "06", "07", "08", "09"])
        # Category 09 is engineering; 01-08 are behavioral
        for c in result["categories"][:8]:
            self.assertEqual(c["domain"], "behavioral")
        self.assertEqual(result["categories"][8]["domain"], "engineering")
        # Rust PR #1272 is unmerged on main and must stay planned
        tec01 = next(o for o in result["categories"][8]["objectives"] if o["id"] == "TEC-01")
        self.assertEqual(tec01["status"], "planned")
        self.assertEqual(tec01["evidenceLevel"], "planned")
        self.assertIsNone(tec01["completionPct"])
        # Category 08 stays explicitly subordinate
        self.assertTrue(result["categories"][7]["subordinateNote"])
        # No secret-like tokens leak
        self.assertNotIn("sk-", json.dumps(result))

    def test_progress_math_and_evidence_resolution(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            tracker = "\n".join(
                [
                    "## Active work",
                    "| ID | State | Owner | Files |",
                    "| F-02 | Reopened 2026-10-20 | test | file |",
                    "## Canonical checklist",
                    "- [x] F-01 — Done fixture. Completed 2026-10-15; [evidence](evidence/E-01.md).",
                    "- [ ] F-02 — Reopened task. [missing](evidence/NOPE.md).",
                    "- [ ] F-03 — Planned only.",
                ]
            )
            write_fixture(root, tracker)
            mapping = {
                "categories": [
                    {
                        "id": "cat",
                        "code": "01",
                        "title": "Test",
                        "icon": "compass",
                        "domain": "behavioral",
                        "summary": "Summary",
                        "objectives": [
                            {
                                "id": "OBJ-1",
                                "title": "Verified",
                                "description": "All checked with real evidence.",
                                "featureIds": ["F-01"],
                            },
                            {
                                "id": "OBJ-2",
                                "title": "Blocked",
                                "description": "Reopened item.",
                                "featureIds": ["F-01", "F-02"],
                            },
                            {
                                "id": "OBJ-3",
                                "title": "Planned",
                                "description": "Not started.",
                                "featureIds": ["F-03"],
                            },
                            {
                                "id": "OBJ-4",
                                "title": "No mapping",
                                "description": "Missing data.",
                                "featureIds": ["F-99"],
                            },
                        ],
                    }
                ]
            }
            map_path = root / "map.json"
            map_path.write_text(json.dumps(mapping), encoding="utf-8")
            result = goals.build_goals(root=root, map_path=map_path)
            objs = {o["id"]: o for o in result["categories"][0]["objectives"]}
            self.assertEqual(objs["OBJ-1"]["status"], "verified")
            self.assertEqual(objs["OBJ-1"]["completionPct"], 100)
            self.assertEqual(objs["OBJ-2"]["status"], "blocked")
            self.assertEqual(objs["OBJ-2"]["completionPct"], 50)
            # Missing evidence file must be excluded
            paths = [e["path"] for e in objs["OBJ-2"]["evidence"]]
            self.assertTrue(any("E-01.md" in p for p in paths))
            self.assertFalse(any("NOPE.md" in p for p in paths))
            self.assertEqual(objs["OBJ-3"]["status"], "planned")
            self.assertEqual(objs["OBJ-3"]["completionPct"], 0)
            self.assertEqual(objs["OBJ-4"]["status"], "insufficient_evidence")
            self.assertIsNone(objs["OBJ-4"]["completionPct"])
            # Summary counts unique tracker items (F-01, F-02, F-03 = 3, 1 checked = 33%)
            self.assertEqual(result["summary"]["trackedFeatures"], 3)
            self.assertEqual(result["summary"]["checkedFeatures"], 1)
            self.assertEqual(result["summary"]["milestoneCompletionPct"], 33)

    def test_earned_stage_metrics_exclude_staged_and_partial(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            write_fixture(
                root,
                "## Canonical checklist\n- [ ] E-39 — End fight.\n",
                data={
                    "batches": [
                        {
                            "id": "1",
                            "name": "staged-run",
                            "kind": "staged",
                            "date": "2026-12-20",
                            "source": "actions/runs/1",
                            "incomplete": False,
                            "worlds": [
                                {"complete": True, "ticksRun": 1000, "players": {"Kindred": {"minutesTo": {"dragon": 1}}}}
                            ],
                        },
                        {
                            "id": "2",
                            "name": "earned-a",
                            "kind": "earned",
                            "date": "2026-12-10",
                            "source": "actions/runs/2",
                            "incomplete": False,
                            "worlds": [
                                {"complete": True, "ticksRun": 72000, "players": {"Kindred": {"minutesTo": {"nether_entered": 12}}}},
                                {"complete": True, "ticksRun": 72000, "players": {"Kindred": {"minutesTo": {}}}},
                            ],
                        },
                    ]
                },
            )
            map_path = root / "map.json"
            map_path.write_text(
                json.dumps(
                    {
                        "categories": [
                            {
                                "id": "prog",
                                "code": "08",
                                "title": "Progression",
                                "icon": "flame",
                                "domain": "behavioral",
                                "summary": "Benchmarks",
                                "objectives": [
                                    {
                                        "id": "PRG-03",
                                        "title": "Nether",
                                        "description": "Enter Nether.",
                                        "featureIds": ["E-39"],
                                        "dataStage": "nether_entered",
                                    },
                                    {
                                        "id": "PRG-06",
                                        "title": "Dragon",
                                        "description": "Defeat Dragon.",
                                        "featureIds": ["E-39"],
                                        "dataStage": "dragon",
                                    },
                                ],
                            }
                        ]
                    }
                ),
                encoding="utf-8",
            )
            result = goals.build_goals(root=root, map_path=map_path)
            self.assertEqual(result["earnedBatch"]["name"], "earned-a")
            objs = {o["id"]: o for o in result["categories"][0]["objectives"]}
            self.assertEqual(objs["PRG-03"]["dataMetric"]["hits"], 1)
            self.assertEqual(objs["PRG-03"]["dataMetric"]["rate"], 50.0)
            self.assertEqual(objs["PRG-03"]["evidenceLevel"], "live_minecraft_verified")
            self.assertEqual(objs["PRG-06"]["dataMetric"]["hits"], 0)
            self.assertEqual(objs["PRG-06"]["evidenceLevel"], "insufficient_evidence")


if __name__ == "__main__":
    unittest.main()
