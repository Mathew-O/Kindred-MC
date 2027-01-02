import hashlib
import json
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch
import zipfile
from archive import package, digest, artifact_source, remote_base, local_raw, Hub, is_candidate


class ArchiveTests(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.root = Path(self.tmp.name)
        self.raw = self.root / "source.zip"
        self.bundle = self.root / "bundle.zip"
        self.catalog = self.root / "catalog.json"
        self.source = dict(kind="github", key="gh-42", artifactId=42, sourceSha256="a"*64, expectsEpisodes=True)

    def tearDown(self):
        self.tmp.cleanup()

    def write(self, entries):
        with zipfile.ZipFile(self.raw, "w") as z:
            for name, value in entries.items():
                z.writestr(name, json.dumps(value) if isinstance(value, dict) else value)

    def pack(self):
        return package(self.raw, self.bundle, self.catalog, self.source)

    def test_staged_repeats_and_failures(self):
        self.write({
            "trial/build.json": {"build": "history", "stageBatch": {"worlds": {"-123": {
                "runs": ["-123-r1", "-123-r2"], "sha256": "world"}}}},
            "trial/-123-r1/run.json": {"exit": 0, "ticksRun": 7},
            "trial/-123-r1/eval-result.json": {"complete": True, "players": {"name": {}}},
            "trial/-123-r1/encounters.tar.gz": "example",
            "trial/-123-r1/replays/world/death/replay.json": {"state": "private"},
            "trial/-123-r1/experience/steps.jsonl": "{}\n",
            "trial/-123-r1/console.txt": "private diagnostic",
            "trial/-123-r1/usercache.json": {"private": True},
            "trial/-123-r2/run.json": {"exit": 1},
        })
        data = self.pack()
        a, b = data["episodes"]
        self.assertEqual([a["worldSeed"], b["worldSeed"]], ["-123", "-123"])
        self.assertEqual(a["sourceWorldSha256"], "world")
        self.assertEqual(a["episodeId"], "gh-42--123-r1")
        self.assertEqual([a["status"], b["status"]], ["complete", "process_error"])
        self.assertTrue(all(not r["trainingApproved"] for r in data["episodes"]))
        self.assertEqual(data["bundleSha256"], digest(self.bundle))
        with zipfile.ZipFile(self.bundle) as z:
            self.assertIsNone(z.testzip())
            self.assertFalse(any(n.endswith(("console.txt", "usercache.json")) for n in z.namelist()))
            for name, meta in data["evidenceFiles"].items():
                self.assertEqual(meta["sha256"], hashlib.sha256(z.read("evidence/" + name)).hexdigest())

    def test_current_id_and_missing_result(self):
        self.write({"build.json": {"scenario": "test"}, "101/run.json": {"exit": 0},
                    "101/episode.jsonl": {"episodeId": "native-1", "worldSeed": "101",
                                         "jarSha256": "jar", "trainingApproved": True}})
        row, = self.pack()["episodes"]
        self.assertEqual(row["episodeId"], "native-1")
        self.assertEqual(row["status"], "missing_result")
        self.assertFalse(row["trainingApproved"])

    def test_missing_metadata_and_context(self):
        self.write({"1/console.txt": "private"})
        data = self.pack()
        self.assertEqual(data["episodes"], [])
        self.assertTrue(data["issues"])
        self.source["expectsEpisodes"] = False
        self.write({"plan.json": {"expected": [1]}})
        self.assertFalse(self.pack()["issues"])

    def test_invalid_metadata(self):
        self.write({"1/run.json": "invalid"})
        self.assertTrue(self.pack()["issues"])

    def test_traversal(self):
        self.write({"../run.json": {}})
        with self.assertRaises(ValueError):
            self.pack()

    def test_duplicate_member(self):
        with zipfile.ZipFile(self.raw, "w") as z:
            z.writestr("1/run.json", "{}")
            with self.assertWarns(UserWarning):
                z.writestr("1/run.json", "{}")
        with self.assertRaises(ValueError):
            self.pack()

    def test_local_stability(self):
        build = self.root / "build"
        (build / "1").mkdir(parents=True)
        (build / "1" / "episode.jsonl").write_text('{"episodeId":"native"}')
        (build / "1" / "run.json").write_text('{"exit":0}')
        (build / "1" / "console.txt").write_text("private")
        (build / "2").mkdir()
        (build / "2" / "run.json").write_text('{"exit":0}')
        a = local_raw(build, self.raw)
        b = local_raw(build, self.bundle)
        self.assertEqual(a, b)
        with zipfile.ZipFile(self.raw) as z:
            self.assertNotIn("2/run.json", z.namelist())
            self.assertNotIn("1/console.txt", z.namelist())

    def test_source_and_path(self):
        a = {"id": 42, "name": "e40-seed-101-1", "digest": "sha256:"+"a"*64,
             "workflow_run": {"id": 7, "head_sha": "commit"}}
        s = artifact_source(a)
        self.assertEqual(remote_base(s), f"github/0/42-{'a'*64}")
        self.assertTrue(is_candidate(a))
        self.assertFalse(is_candidate({"name": "e40-world-1"}))
        with self.assertRaises(ValueError):
            artifact_source(dict(a, digest=None))

    def test_private_and_partial(self):
        # No Hub dependency in the regular support-test environment.
        hub = Hub.__new__(Hub)
        hub.repo = "test"
        hub.files = {"x.zip": 1}
        with self.assertRaises(ValueError):
            hub.present("x")
        self.assertFalse(hub.present("y"))
        hub.files["x.json"] = 2
        self.assertTrue(hub.present("x"))
        from types import SimpleNamespace
        hub.api = SimpleNamespace(repo_info=lambda *a, **k: SimpleNamespace(private=False))
        with self.assertRaises(ValueError):
            hub.refresh()

    def test_cap(self):
        hub = Hub.__new__(Hub)
        hub.files = {}
        hub.bytes = 10
        hub.cap = 11
        hub.refresh = lambda: None
        self.bundle.write_bytes(b"123")
        self.catalog.write_bytes(b"{}")
        # Import at commit time is optional in the support runner. Simulate SDK.
        import sys
        from types import SimpleNamespace
        with patch.dict(sys.modules, {"huggingface_hub": SimpleNamespace(CommitOperationAdd=lambda **k: k)}):
            with self.assertRaisesRegex(ValueError, "ceiling"):
                hub.commit([("x", self.bundle, self.catalog)])


if __name__ == "__main__":
    unittest.main()
