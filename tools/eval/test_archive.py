import hashlib
import json
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch
import zipfile
import sealed
from archive import (package, digest, artifact_source, remote_base, local_raw, Hub, is_candidate, relabelled,
                     opened, ROW_SCHEMA, relabel, checked, built, Differs)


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

    def test_a_sealed_record_is_opened_and_kept_as_written(self):
        password = "correct-Horse7battery!staple9Zebra#quilt"
        self.write({"101/experience/a-00000.jsonl.sealed": sealed.seal(b"line\n", sealed.private(password).public_key)})
        with self.assertRaises(Exception):
            opened(self.raw, password[::-1])
        opened(self.raw, password)
        self.source["expectsEpisodes"] = False
        catalog = self.pack()
        self.assertEqual(catalog["evidenceFiles"]["101/experience/a-00000.jsonl"]["sha256"], hashlib.sha256(b"line\n").hexdigest())
        self.write({"101/experience/a-00000.jsonl": "line\n"})
        with self.assertRaises(ValueError):
            opened(self.raw, password)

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

    def test_labels_and_jar(self):
        self.write({
            "a/build.json": {"stageBatch": {"worlds": {}}},
            "a/1/run.json": {"exit": 0, "jarSha256": "jar"},
            "a/1/eval-result.json": {"kind": "earned"},
            "b/2/run.json": {"exit": 0},
            "b/2/eval-result.json": {"kind": "earned", "policy": {"freeItems": True}},
            "c/3/run.json": {"exit": 0},
            "c/3/eval-result.json": {"kind": "earned", "policy": {"teleport": False, "freeItems": False}},
            "d/4/run.json": {"exit": 0, "jarSha256": "one"},
            "d/4/episode.jsonl": {"jarSha256": "other"},
        })
        data = self.pack()
        a, b, c = data["episodes"]
        self.assertEqual([r["kind"] for r in (a, b, c)], ["stage batch, non-qualifying", "staged", "earned"])
        self.assertEqual([r["reportedKind"] for r in (a, b, c)], ["earned"] * 3)
        self.assertEqual([r["jarSha256"] for r in (a, b, c)], ["jar", None, None])
        self.assertEqual(data["issues"], [{"path": "d/4", "issue": "invalid episode metadata"}])

    def test_relabel_rebuilds_from_the_bundle(self):
        self.write({"t/build.json": {"stageBatch": {"worlds": {"-9": {"runs": ["-9-r1"], "sha256": "w"}}}},
                    "t/-9-r1/run.json": {"exit": 0, "jarSha256": "jar"},
                    "t/-9-r1/eval-result.json": {"kind": "earned", "complete": True}})
        current = self.pack()
        current["episodes"] = [{k: v for k, v in r.items() if k != "commit"} for r in current["episodes"]]  # A relabel adds none.
        self.assertIsNone(relabelled(current, self.bundle))
        row = {k: v for k, v in current["episodes"][0].items() if k not in ("reportedKind", "commit")}
        row.update(schema="kindred.archive.episode.v1", kind="earned", jarSha256=None)
        old = dict(current, episodes=[row])
        corrected = dict(current["episodes"][0], kindV1="earned", jarSha256V1=None)
        self.assertEqual(relabelled(old, self.bundle), dict(current, episodes=[corrected]))
        with self.assertRaisesRegex(ValueError, "beyond its labels"):
            relabelled(dict(old, episodes=[dict(row, worldSeed="1")]), self.bundle)
        with self.assertRaisesRegex(ValueError, "does not match"):
            relabelled(dict(old, bundleSha256="0" * 64), self.bundle)
        self.assertEqual(ROW_SCHEMA, current["episodes"][0]["schema"])

    def test_relabel_rewrites_only_old_catalogs(self):
        self.write({"1/run.json": {"exit": 0, "jarSha256": "jar"}})
        current = self.pack()
        current["episodes"] = [{k: v for k, v in r.items() if k != "commit"} for r in current["episodes"]]  # A relabel adds none.
        old = dict(current, episodes=[{**{k: v for k, v in current["episodes"][0].items() if k not in ("reportedKind", "commit")},
                                       "schema": "kindred.archive.episode.v1", "jarSha256": None}])
        remote = {"github/0/1-a.json": json.dumps(old).encode(), "github/0/1-a.zip": self.bundle.read_bytes(),
                  "github/0/2-b.json": json.dumps(current).encode(), "github/0/3-c.json": b"{}"}
        written = {}

        class Fake:
            head = "before"
            files = {path: len(data) for path, data in remote.items()}

            def fetch(self, path, folder):
                local = Path(folder) / Path(path).name
                local.write_bytes(remote[path])
                return local

            def replace(self, batch):
                written.update({path: json.loads(local.read_text()) for path, local in batch})
                self.head = "after"
                return len(batch)

        with patch("builtins.print"):
            stats = relabel(Fake(), self.root)
        self.assertEqual(stats, {"relabelled": 1, "alreadyCurrent": 1, "rows": 1, "failed": 1, "kindChanged": 0,
                                 "jarSha256Changed": 1, "revisionBefore": "before", "revisionAfter": "after"})
        self.assertEqual(written, {"github/0/1-a.json": dict(current, episodes=[dict(current["episodes"][0],
                                                                                   jarSha256V1=None)])})

    def test_hand_overs_come_from_the_console_and_no_line_is_kept(self):
        console = ("[10:00:00] [Server thread/INFO]: Kindred handed over an iron sword for Sol\n"
                   "[10:00:01] [Server thread/INFO]: Kindred picked up 1 minecraft:iron_sword\n")
        self.write({"1/run.json": {"exit": 0}, "1/console.txt": console, "2/run.json": {"exit": 0}})
        self.source["sourceSha256"] = digest(self.raw)
        data = self.pack()
        self.assertEqual(data["episodes"][0]["handOvers"],
                         [{"item": "iron_sword", "recorded": True, "said": "tossed", "verified": False, "firstHolder": "giver", "seconds": 1}])
        self.assertNotIn("handOvers", data["episodes"][1])
        self.assertNotIn("Kindred", self.catalog.read_text())
        before = dict(data, episodes=[{k: v for k, v in r.items() if k != "handOvers"} for r in data["episodes"]])
        self.assertEqual(checked(before, self.raw, None), data)
        with self.assertRaisesRegex(ValueError, "digest"):
            checked(dict(before, source=dict(self.source, sourceSha256="0" * 64)), self.raw, None)

    def test_checking_only_adds(self):
        self.write({"1/run.json": {"exit": 0}})
        self.source["sourceSha256"] = digest(self.raw)
        data = self.pack()
        with patch("archive.with_commit", lambda rows, build: [dict(r, kind="other") for r in rows]), self.assertRaises(Differs):
            checked(data, self.raw, None)

    def test_a_commit_is_told_only_for_its_own_jar(self):
        jar = hashlib.sha256(b"mod").hexdigest()
        self.write({"commit.txt": "a" * 40 + "\n", "kindred-mc-1.jar": "mod", "fabric-api-1.jar": "api"})
        build = built(self.raw)
        self.assertEqual(build, ("a" * 40, jar))
        self.write({"1/run.json": {"exit": 0, "jarSha256": jar}, "2/run.json": {"exit": 0, "jarSha256": "other"}, "3/run.json": {"exit": 0}})
        rows = package(self.raw, self.bundle, self.catalog, self.source, build)["episodes"]
        self.assertEqual([r["commit"] for r in rows], ["a" * 40, None, None])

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
