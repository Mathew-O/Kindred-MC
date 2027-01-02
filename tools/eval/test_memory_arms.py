import json
from pathlib import Path
import tempfile
import unittest

import memory_arms as M

SOL, ECHO = "00000000-0000-4000-8000-000000000001", "00000000-0000-4000-8000-000000000002"


class MemoryArmTests(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.root = Path(self.temp.name)
        self.world = self.folder("world", {"memory/%s.atlas.json" % SOL: '{"chunks":[7]}', "memory/%s.json" % SOL: '{"portal":1}'})

    def folder(self, name, files):
        for path, text in files.items():
            (self.root / name / path).parent.mkdir(parents=True, exist_ok=True)
            (self.root / name / path).write_text(text)
        return self.root / name

    def held(self):
        return {p.relative_to(self.world).as_posix(): p.read_text() for p in self.world.rglob("*.json")}

    def test_own_puts_back_the_same_bytes_and_empty_only_empties_the_atlas(self):
        before = self.held()
        sets = M.plan("101", M.parse(["kept=own:atlas", "cleared=empty:atlas"]), self.world)
        self.assertEqual(self.held(), before, "a plan only reads")
        M.put(sets["kept"], self.world)
        self.assertEqual(self.held(), before)
        M.put(sets["cleared"], self.world)
        atlas = "memory/%s.atlas.json" % SOL
        self.assertEqual(json.loads(self.held()[atlas]), {"chunks": [], "danger": [], "shelters": [], "herds": []})
        self.assertEqual({**self.held(), atlas: before[atlas]}, before)

    def test_named_sets(self):
        name = "memory/%s.trip.json" % SOL
        sheep, trees = self.folder("sheep", {name: '{"to":"sheep"}'}), self.folder("trees", {name: '{"to":"trees"}'})
        sets = M.plan("101", {"a": str(sheep), "b": str(trees)}, self.world)
        M.put(sets["b"], self.world)
        self.assertEqual(self.held()[name], '{"to":"trees"}')

    def test_what_would_be_a_second_difference_is_refused(self):
        name = "memory/%s.trip.json" % SOL
        trip = str(self.folder("trip", {name: "{}"}))
        for arms, why in (({"a": trip, "b": "own:atlas"}, "same files"),
                          ({"a": str(self.folder("other", {"memory/%s.json" % ECHO: "{}"}))}, "does not have"),
                          ({"a": str(self.folder("wide", {"mode.properties": "x"}))}, "not a player's memory"),
                          ({"a": str(self.folder("deep", {"memory/x/%s.json" % SOL: "{}"}))}, "not a player's memory"),
                          ({"a": str(self.root / "none")}, "no files")):
            with self.assertRaisesRegex(ValueError, why):
                M.plan("101", arms, self.world)
        (self.root / "link" / "memory").mkdir(parents=True)
        (self.root / "link" / name).symlink_to("/etc/hostname")
        with self.assertRaisesRegex(ValueError, "not a player's memory"):
            M.plan("101", {"a": str(self.root / "link")}, self.world)
        with self.assertRaisesRegex(ValueError, "no atlas"):
            M.plan("101", {"a": "own:atlas"}, self.folder("bare", {"memory/%s.json" % SOL: "{}"}))

    def test_reserved_and_held_out_seeds_are_refused(self):
        self.assertEqual((len(M.RESERVED), len(M.HELD_OUT)), (3, 5))
        for seed in M.RESERVED | M.HELD_OUT:
            with self.assertRaisesRegex(ValueError, "reserved or held out"):
                M.plan(seed, {"a": "own:atlas"}, self.world)

    def test_arms_are_named_once_and_take_turns(self):
        for wrong in ("kept", "kept=", "Kept=own:atlas", "r1=own:atlas", "a=own:peers"):
            with self.assertRaises(ValueError, msg=wrong):
                M.parse([wrong])
        with self.assertRaises(ValueError):
            M.parse(["a=own:atlas", "a=empty:atlas"])
        self.assertEqual(list(M.runs("5", 2, {"a": "", "b": ""}).items()), [("5-a-r1", "a"), ("5-b-r1", "b"), ("5-b-r2", "b"), ("5-a-r2", "a")])
        self.assertEqual(list(M.runs("5", 2, {})), ["5-r1", "5-r2"])

    def test_the_consoles_own_word_says_whether_it_recalled(self):
        line = "[10:00:00] [Server thread/INFO]: Sol recalls 12 sighting(s) its atlas kept from before this start (F-30d)"
        self.assertEqual((M.recalled(line), M.recalled("nothing")), (12, 0))


if __name__ == "__main__":
    unittest.main()
