"""Synthetic records here are for tests only. Integration tests use repository evidence."""

import io, json, statistics, sys, tempfile, unittest, zipfile
from pathlib import Path
from unittest.mock import patch
import jsonschema

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
import collect, normalize, aggregate


def archive(files):
    out = io.BytesIO()
    with zipfile.ZipFile(out, "w") as z:
        for name, data in files.items():
            z.writestr(name, data)
    return out.getvalue()


def fixture():
    return {
        "build": "test",
        "kinds": ["earned"],
        "scenarios": ["goal=dragon; ticks=72000"],
        "perSeed": {
            "1": {
                "ticksRun": 72000,
                "teamDeathsPerHour": 1,
                "teamFurthestIndex": 7,
                "complete": True,
                "players": {
                    "Kindred": {
                        "stuckMinutes": 6,
                        "minutesTo": {"nether_entered": 20},
                        "deaths": 1,
                    }
                },
            }
        },
    }


def batch(s):
    return normalize.normalize({"summary.json": json.dumps(s)}, "test")


class Pipeline(unittest.TestCase):
    def test_archive(self):
        z = archive(
            {
                "sub/summary.json": json.dumps(fixture()),
                "misc.py": "raise Exception()",
                "a.jar": "hidden",
            }
        )
        self.assertEqual(list(normalize.readzip(z)), ["summary.json"])
        self.assertEqual(
            normalize.normalize(normalize.readzip(z), "test")["worlds"][0]["seed"], "1"
        )

    def test_unsafe(self):
        for name in ["/foo", "a/../x", "a\\x", "C:/x"]:
            with self.assertRaises(ValueError):
                normalize.readzip(archive({name: ""}))
        with self.assertRaises(ValueError):
            normalize.readzip(archive({"summary.json": "x" * 8_000_001}))
        with self.assertRaises(ValueError):
            normalize.readzip(archive({"a/summary.json": "", "b/summary.json": ""}))

    def test_repeat_trials(self):
        data = normalize.readzip(
            archive({f"1-r{i}/eval-result.json": "{}" for i in (1, 2)})
        )
        self.assertEqual(set(data["records"]), {"1-r1", "1-r2"})

    def test_untrusted(self):
        secret = "sk-ant-secretXYZ"
        s = fixture()
        s["build"] = secret
        s["scenarios"].append("notes=" + secret)
        s["perSeed"]["1"]["players"]["Kindred"].update(
            tokens=secret, causes={secret: 1}, prompt=secret, metrics={"done": secret}
        )
        self.assertNotIn(secret, json.dumps(batch(s)))
        self.assertNotIn(secret, collect.redact("Change " + secret))
        p = {"stuck": [{"tick": 1, "x": 1, "y": 2, "z": 3, "_context": [secret]}]}
        normalize.annotate(
            io.BytesIO(
                (
                    "]: Kindred dig "
                    + secret
                    + "\n]: Goal made no progress for 3600 ticks near 1, 2, 3"
                ).encode()
            ),
            {"players": {"Kindred": p}},
        )
        self.assertEqual(normalize.events(p)[0]["actions"], ["dig"])
        self.assertNotIn(secret, json.dumps(normalize.events(p)))

    def test_invalid_and_incomplete(self):
        for value in ["wrong", -1, 0, False]:
            s = fixture()
            s["perSeed"]["1"]["ticksRun"] = value
            with self.assertRaises(jsonschema.ValidationError):
                batch(s)
        s = fixture()
        s["perSeed"]["1"]["complete"] = False
        self.assertTrue(batch(s)["incomplete"])
        s["perSeed"] = {}
        with self.assertRaises(ValueError):
            batch(s)

    def test_free_items(self):
        s = fixture()
        s["freeSwitches"] = {"1": ["freeItems"]}
        self.assertEqual(batch(s)["kind"], "staged")

    def test_paired(self):
        a = fixture()
        b = fixture()
        b["perSeed"]["1"]["players"]["Kindred"]["stuckMinutes"] = 3
        x = dict(batch(a), id="1")
        y = dict(batch(b), id="2")
        r = aggregate.reports([y, x], {})["1-2"]["stuckMinutes"]
        self.assertEqual(
            (r["helped"], r["median"], r["lo"], r["hi"], r["p"]), (1, -3, -3, -3, 1)
        )
        x["scenario"] = "?"
        self.assertFalse(aggregate.reports([y, x], {}))

    def test_real_backfill(self):
        directory = normalize.ROOT / "docs/evidence/eval"
        p = next(directory.rglob("summary.json"))
        self.assertTrue(
            normalize.normalize({"summary.json": p.read_text()}, p.parent.name)[
                "worlds"
            ]
        )
        p = next(
            x
            for x in directory.rglob("summary.md")
            if not x.with_suffix(".json").exists()
        )
        self.assertEqual(
            normalize.normalize({"summary.md": p.read_text()}, p.parent.name)["format"],
            "Markdown",
        )
        f = next(
            p for p in directory.rglob("eval-result.json") if p.parent.name.isdigit()
        )
        self.assertTrue(
            normalize.normalize(
                {}, "records", {f.parent.name: json.loads(f.read_text())}
            )["worlds"]
        )

    def test_incremental_and_reruns(self):
        r = dict(
            id=1,
            name="E-40 probe test: 1",
            head_sha="a" * 40,
            head_branch="main",
            path="probe",
            run_attempt=1,
            conclusion="failure",
            run_started_at="2026-01-01T00:00:00Z",
            updated_at="2026-01-01T00:00:10Z",
        )

        def api(key, *args):
            return {
                "runs1": {"workflow_runs": [r, r]},
                "1jobs": {"jobs": []},
                "1artifacts": {"artifacts": []},
                "ci": {"workflow_runs": []},
                "prs": [],
            }[key]

        historic = dict(
            batch(fixture()), id="repo", date=r["updated_at"], digest="repo"
        )
        with tempfile.TemporaryDirectory() as tmp, patch.object(
            collect, "OUT", Path(tmp) / "data.json"
        ), patch.object(collect, "api", side_effect=api), patch.object(
            collect, "history", return_value=[historic]
        ), patch.object(
            collect, "archived", return_value=[]
        ), patch.object(
            collect, "getrun", wraps=collect.getrun
        ) as fn:
            collect.main()
            collect.main()
            self.assertEqual(fn.call_count, 1)
            r.update(run_attempt=2, conclusion="cancelled")
            collect.main()
            self.assertEqual(fn.call_count, 2)
            data = json.loads(collect.OUT.read_text())
            self.assertEqual(len(data["runs"]), 1)
            self.assertEqual(data["runs"][0]["status"], "cancelled")
            with patch.object(collect, "api", side_effect=RuntimeError):
                with self.assertRaises(RuntimeError):
                    collect.main()
            self.assertEqual(json.loads(collect.OUT.read_text()), data)

    def test_a_planned_set_is_held_until_it_is_whole(self):
        def run(i, name, end):
            return dict(
                id=i,
                name="E-40 probe " + name + ": 1",
                head_sha="a" * 40,
                head_branch="main",
                path="probe",
                run_attempt=1,
                conclusion=end,
                status="completed" if end else "in_progress",
                run_started_at="2026-01-01T00:00:0%dZ" % i,
                updated_at="2026-01-01T00:00:10Z",
            )

        rows = [run(1, "s-a", "success"), run(3, "other", "success")]
        opened = []

        def api(key, *args):
            return {
                "runs1": {"workflow_runs": rows},
                "ci": {"workflow_runs": []},
                "prs": [],
            }[key]

        def getrun(r):
            opened.append(r["id"])
            ran = dict(collect.workflow(r), name=collect.named(r), jobs=[])
            return ran, dict(
                batch(fixture()), id=str(r["id"]), date=ran["date"], source="x"
            )

        with tempfile.TemporaryDirectory() as tmp, patch.object(
            collect, "OUT", Path(tmp) / "data.json"
        ), patch.object(collect, "SETS", Path(tmp) / "sets.json"), patch.object(
            collect, "api", side_effect=api
        ), patch.object(
            collect, "history", return_value=[]
        ), patch.object(
            collect, "archived", return_value=[]
        ), patch.object(
            collect, "getrun", side_effect=getrun
        ):
            collect.SETS.write_text(
                json.dumps([{"set": "s", "batches": ["s-a", "s-b"]}])
            )

            def shown():
                collect.main()
                data = json.loads(collect.OUT.read_text())
                for r in data["runs"]:
                    self.assertFalse(r.get("held") and "buildSha" in r)
                return {b["id"] for b in data["batches"]}

            self.assertEqual(shown(), {"3"})
            self.assertEqual(opened, [3])
            rows.append(run(2, "s-b", None))
            self.assertEqual(shown(), {"3"})
            rows[-1] = run(2, "s-b", "failure")
            self.assertEqual(shown(), {"3"})
            rows.append(run(4, "s-b-again", None))
            self.assertEqual(shown(), {"3"})
            rows[-1] = run(4, "s-b-again", "success")
            self.assertEqual(shown(), {"1", "2", "3", "4"})
            self.assertEqual(sorted(opened), [1, 2, 3, 4])

    def test_the_sets_are_the_plan(self):
        sets = json.loads(collect.SETS.read_text())
        self.assertEqual([len(s["batches"]) for s in sets], [12, 6])
        self.assertEqual(len({b for s in sets for b in s["batches"]}), 18)
        for s in sets:
            self.assertEqual(
                set(collect.held([], [s])),
                {b + e for b in s["batches"] for e in ("", "-again")},
            )

    def test_reference_if_preserved(self):
        if not collect.OUT.exists():
            self.skipTest("run collector first")
        data = json.loads(collect.OUT.read_text())
        b = next((b for b in data["batches"] if b["id"] == "52355177573"), None)
        if not b:
            self.skipTest("original artifact unavailable")
        worlds = b["worlds"]
        self.assertEqual(len(worlds), 10)
        self.assertTrue(
            all(
                w["complete"] and len(w["players"]) == 3 and w["ticksRun"] == 288000
                for w in worlds
            )
        )
        self.assertEqual(sum(w["ticksRun"] for w in worlds) / 72000, 40)
        self.assertEqual(
            sum(w["ticksRun"] * len(w["players"]) for w in worlds) / 72000, 120
        )
        self.assertEqual(
            [
                sum(
                    any(k in p["minutesTo"] for p in w["players"].values())
                    for w in worlds
                )
                for k in ["nether_entered", "blaze_rods"]
            ],
            [10, 2],
        )
        self.assertEqual(
            sum(p["deaths"] for w in worlds for p in w["players"].values()), 68
        )
        self.assertAlmostEqual(
            statistics.median(
                sum(p["stuckMinutes"] for p in w["players"].values()) for w in worlds
            ),
            57.1,
        )
        run = next(r for r in data["runs"] if r["id"] == 52355177573)
        self.assertAlmostEqual(sum(j["minutes"] for j in run["jobs"]), 536, delta=2)
