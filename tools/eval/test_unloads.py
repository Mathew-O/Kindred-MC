"""F-22c158a's per-tick reader: the counts, and what the pack adds to a run."""
import contextlib, hashlib, importlib.util, io, json, tempfile, unittest
from pathlib import Path
from unittest import mock

spec = importlib.util.spec_from_file_location("eval_unloads", Path(__file__).with_name("unloads.py"))
unloads = importlib.util.module_from_spec(spec)
spec.loader.exec_module(unloads)


def totals(kind="stop", **changed):
    return {"kind": kind, "ticks": 1000, "late": 40, "no_time": 50, "hang": 0, "hang_no_time": 0, "hang_late": 0, "hang_accessible_only": 0,
            "save_only": 3, "episodes": 0, "held_episodes": 0, "open": 0, "made": 700, "put_back": 0, "pending_most": 9, "players": 8, "sprinting": False, **changed}


def episode(held, **changed):
    return {"kind": "episode", "dimension": "minecraft:overworld", "x": 1, "z": 2, "from": 5, "ticks": max(held, 1), "held": held, **changed}


class UnloadsTest(unittest.TestCase):
    def setUp(self):
        kept = tempfile.TemporaryDirectory()
        self.addCleanup(kept.cleanup)
        self.build = Path(kept.name)

    def seed(self, name, *lines, run="{}"):
        (self.build / name).mkdir()
        (self.build / name / "run.json").write_text(run)
        if lines:
            (self.build / name / unloads.KEPT).write_text("".join(json.dumps(line) + "\n" for line in lines))

    def report(self):
        said = io.StringIO()
        with contextlib.redirect_stdout(said):
            code = unloads.report([self.build])
        return code, said.getvalue()

    def test_the_last_totals_count_and_only_held_episodes(self):
        self.seed("1", totals("minute", ticks=500, hang=1), episode(4), episode(0), episode(30), totals(hang=34, hang_no_time=20))
        self.seed("2", totals())
        code, said = self.report()
        self.assertEqual(0, code)
        self.assertIn("34 (1.700%) of 2,000 ticks", said)
        self.assertIn("in 2 episodes over 2 seeds", said)
        self.assertIn("1: 0; 2-20: 1; 21-200: 1; 201-1,200: 0; over 1,200: 0", said)
        self.assertIn("0.000% to 3.400%", said)

    def test_a_missing_or_cut_seed_fails(self):
        self.seed("1", totals())
        self.assertEqual(0, self.report()[0])
        self.seed("2", totals("minute"))
        code, said = self.report()
        self.assertEqual(1, code)
        self.assertIn("CUT SHORT", said)
        self.seed("3")
        self.assertIn("| 3 | MISSING", self.report()[1])
        self.assertEqual(1, self.report()[0])

    def test_a_flushs_own_condition(self):
        self.seed("1", totals(hang=9, flush_hang=2))
        self.seed("2", totals())
        self.assertIn("2 (0.100%) ticks end where a flush", self.report()[1])
        self.seed("3", totals(hang=4))
        said = self.report()[1]
        self.assertIn("not read", said)
        self.assertNotIn("ticks end where a flush", said)

    def test_a_seed_that_unloaded_nothing_fails(self):
        self.seed("1", totals(made=0))
        code, said = self.report()
        self.assertEqual(1, code)
        self.assertIn("says nothing", said)

    def test_a_sprinting_server_is_said(self):
        self.seed("1", totals("minute", sprinting=True), totals())
        self.assertIn("sprinted", self.report()[1])

    def test_the_packs_load_and_its_checked_mods(self):
        self.assertIn("view-distance=10", unloads.pack_load())
        self.assertIn("simulation-distance=8", unloads.pack_load())
        self.assertFalse([line for line in unloads.pack_load() if line.startswith(("online-mode", "white-list"))])
        with self.assertRaises(SystemExit):
            unloads.pack_mods(self.build, lambda url, target: target.write_bytes(b"another file"))
        self.assertFalse(list((self.build / "pack").iterdir()))
        wanted = {f["hashes"]["sha512"] for f in json.loads((unloads.PACK / "modrinth.index.json").read_text())["files"]}
        with mock.patch.object(hashlib, "sha512") as made:
            made.return_value.hexdigest.side_effect = [f["hashes"]["sha512"] for f in json.loads((unloads.PACK / "modrinth.index.json").read_text())["files"][1:]]
            mods = unloads.pack_mods(self.build, lambda url, target: target.write_bytes(b""))
        self.assertEqual(len(wanted) - 1, len(mods))


if __name__ == "__main__":
    unittest.main()
